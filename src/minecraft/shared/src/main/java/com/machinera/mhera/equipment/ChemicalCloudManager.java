package com.machinera.mhera.equipment;

import com.machinera.mhera.content.PortableSprayRegistry.ChemicalSprayAgent;
import com.machinera.mhera.content.PortableSprayRegistry.SprayEffectMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Lightweight server-side manager for lingering toxic gas and caustic mist clouds spawned by the
 * Chemical Sprayer.
 *
 * <p>Clouds are held per {@link ServerLevel} in a bounded {@link WeakHashMap} with spatial merging
 * to avoid entity spam or persistent save bloat.
 */
public final class ChemicalCloudManager {
    private static final int MAX_CLOUDS_PER_LEVEL = 64;
    private static final double MERGE_DISTANCE_SQ = 1.6 * 1.6;
    private static final double MERGE_RADIUS_STEP = 0.12;
    private static final double MAX_RADIUS_MULTIPLIER = 1.35;
    private static final int PULSE_INTERVAL_TICKS = 5;

    private static final Map<ServerLevel, List<Cloud>> CLOUDS = new WeakHashMap<>();

    private ChemicalCloudManager() {}

    /**
     * Spawns a lingering chemical cloud at {@code center}, or refreshes and slightly expands an
     * existing nearby cloud of the same agent and owner.
     *
     * @param level server dimension hosting the cloud
     * @param center world-space cloud center
     * @param agent resolved chemical spray profile
     * @param owner spraying entity, or {@code null} for unowned clouds
     */
    public static void spawnOrRefresh(
            ServerLevel level, Vec3 center, ChemicalSprayAgent agent, LivingEntity owner) {
        if (agent == null) {
            return;
        }
        spawnOrRefresh(
                level, center, agent, owner, agent.cloudDurationTicks(), agent.cloudRadius());
    }

    /**
     * Spawns or refreshes a lingering chemical cloud with explicit lifetime and radius overrides
     * (used by stationary machines such as the Fluid Spreader when handling custom agents).
     */
    public static void spawnOrRefresh(
            ServerLevel level,
            Vec3 center,
            ChemicalSprayAgent agent,
            LivingEntity owner,
            int durationTicks,
            double radius) {
        if (level == null
                || center == null
                || agent == null
                || durationTicks <= 0
                || !Double.isFinite(radius)
                || radius <= 0.0) {
            return;
        }
        UUID ownerId = owner != null ? owner.getUUID() : null;
        var clouds = CLOUDS.computeIfAbsent(level, ignored -> new ArrayList<>());
        for (var cloud : clouds) {
            if (cloud.agent.id().equals(agent.id())
                    && Objects.equals(cloud.ownerId, ownerId)
                    && cloud.center.distanceToSqr(center) <= MERGE_DISTANCE_SQ) {
                cloud.remainingTicks = Math.max(cloud.remainingTicks, durationTicks);
                cloud.center = cloud.center.lerp(center, 0.25);
                double maxRadius = radius * MAX_RADIUS_MULTIPLIER;
                cloud.radius = Math.min(maxRadius, cloud.radius + MERGE_RADIUS_STEP);
                return;
            }
        }
        if (clouds.size() >= MAX_CLOUDS_PER_LEVEL) {
            int evictIndex = 0;
            int minRemaining = clouds.get(0).remainingTicks;
            for (int i = 1; i < clouds.size(); i++) {
                int remaining = clouds.get(i).remainingTicks;
                if (remaining < minRemaining) {
                    minRemaining = remaining;
                    evictIndex = i;
                }
            }
            clouds.remove(evictIndex);
        }
        clouds.add(new Cloud(center, radius, durationTicks, 0, agent, ownerId));
    }

    /** Advances all active chemical clouds in {@code level} by one server tick. */
    public static void tick(ServerLevel level) {
        if (level == null) {
            return;
        }
        var clouds = CLOUDS.get(level);
        if (clouds == null || clouds.isEmpty()) {
            return;
        }
        var snapshot = new ArrayList<>(clouds);
        for (var cloud : snapshot) {
            cloud.ageTicks++;
            cloud.remainingTicks--;
            var centerBlock =
                    new BlockPos(
                            Mth.floor(cloud.center.x),
                            Mth.floor(cloud.center.y),
                            Mth.floor(cloud.center.z));
            if (!level.hasChunkAt(centerBlock)) {
                continue;
            }
            emitParticles(level, cloud);
            if (cloud.ageTicks % PULSE_INTERVAL_TICKS == 0) {
                pulseDamage(level, cloud);
            }
        }
        clouds.removeIf(cloud -> cloud.remainingTicks <= 0);
        if (clouds.isEmpty()) {
            CLOUDS.remove(level);
        }
    }

    /** Clears all lingering clouds tracked for an unloading {@link ServerLevel}. */
    public static void clear(ServerLevel level) {
        if (level != null) {
            CLOUDS.remove(level);
        }
    }

    private static void emitParticles(ServerLevel level, Cloud cloud) {
        RandomSource random = level.getRandom();
        double fade = cloud.remainingTicks < 15 ? cloud.remainingTicks / 15.0 : 1.0;
        double r = cloud.radius;
        int dustCount = Math.max(2, (int) Math.round(7.0 * fade));
        for (int i = 0; i < dustCount; i++) {
            Vec3 pos = sampleCloudPoint(cloud.center, r, random);
            float scale = 1.45F + random.nextFloat() * 0.85F;
            SprayPlatform.sendDustParticle(
                    level, pos.x, pos.y, pos.z, cloud.agent.particleColorRgb(), scale);
        }
        SprayEffectMode mode = cloud.agent.effectMode();
        if (mode == SprayEffectMode.BLINDNESS) {
            int mistCount = Math.max(1, (int) Math.round(3.0 * fade));
            for (int i = 0; i < mistCount; i++) {
                Vec3 pos = sampleCloudPoint(cloud.center, r * 0.9, random);
                level.sendParticles(
                        ParticleTypes.CLOUD,
                        pos.x,
                        pos.y,
                        pos.z,
                        0,
                        (random.nextDouble() - 0.5) * 0.04,
                        0.015 + random.nextDouble() * 0.02,
                        (random.nextDouble() - 0.5) * 0.04,
                        1.0);
            }
        } else if (mode == SprayEffectMode.POISON_OR_WEAKNESS) {
            int gasCount = Math.max(1, (int) Math.round(2.0 * fade));
            for (int i = 0; i < gasCount; i++) {
                Vec3 pos = sampleCloudPoint(cloud.center, r * 0.95, random);
                level.sendParticles(
                        ParticleTypes.SNEEZE,
                        pos.x,
                        pos.y,
                        pos.z,
                        0,
                        (random.nextDouble() - 0.5) * 0.03,
                        (random.nextDouble() - 0.35) * 0.02,
                        (random.nextDouble() - 0.5) * 0.03,
                        1.0);
            }
            if ((cloud.ageTicks & 1) == 0) {
                Vec3 pos = sampleCloudPoint(cloud.center, r * 0.85, random);
                level.sendParticles(
                        ParticleTypes.SMOKE,
                        pos.x,
                        pos.y,
                        pos.z,
                        0,
                        (random.nextDouble() - 0.5) * 0.02,
                        0.01,
                        (random.nextDouble() - 0.5) * 0.02,
                        1.0);
            }
        } else {
            Vec3 pos = sampleCloudPoint(cloud.center, r * 0.9, random);
            level.sendParticles(
                    ParticleTypes.CLOUD,
                    pos.x,
                    pos.y,
                    pos.z,
                    0,
                    (random.nextDouble() - 0.5) * 0.03,
                    0.01,
                    (random.nextDouble() - 0.5) * 0.03,
                    1.0);
        }
    }

    private static Vec3 sampleCloudPoint(Vec3 center, double radius, RandomSource random) {
        double theta = random.nextDouble() * Math.PI * 2.0;
        double cosPhi = random.nextDouble() * 2.0 - 1.0;
        double sinPhi = Math.sqrt(Math.max(0.0, 1.0 - cosPhi * cosPhi));
        double dist = radius * Math.cbrt(random.nextDouble());
        double dx = dist * sinPhi * Math.cos(theta);
        double dy = dist * cosPhi * 0.72 + radius * 0.1;
        double dz = dist * sinPhi * Math.sin(theta);
        return new Vec3(center.x + dx, center.y + dy, center.z + dz);
    }

    private static void pulseDamage(ServerLevel level, Cloud cloud) {
        double r = cloud.radius;
        double rSq = r * r;
        var box =
                new AABB(
                        cloud.center.x - r,
                        cloud.center.y - r,
                        cloud.center.z - r,
                        cloud.center.x + r,
                        cloud.center.y + r,
                        cloud.center.z + r);
        LivingEntity attacker =
                cloud.ownerId != null && level.getEntity(cloud.ownerId) instanceof LivingEntity who
                        ? who
                        : null;
        for (var target :
                level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
            if (PortableSprayLogic.shouldSkipTarget(target, cloud.ownerId)) {
                continue;
            }
            if (distanceSqToBox(cloud.center, target.getBoundingBox()) > rSq) {
                continue;
            }
            if (!hasCloudSight(level, cloud.center, target)) {
                continue;
            }
            PortableSprayLogic.applyChemicalHit(level, target, attacker, cloud.agent);
        }
    }

    private static double distanceSqToBox(Vec3 point, AABB box) {
        double cx = Mth.clamp(point.x, box.minX, box.maxX);
        double cy = Mth.clamp(point.y, box.minY, box.maxY);
        double cz = Mth.clamp(point.z, box.minZ, box.maxZ);
        double dx = point.x - cx;
        double dy = point.y - cy;
        double dz = point.z - cz;
        return dx * dx + dy * dy + dz * dz;
    }

    private static boolean hasCloudSight(ServerLevel level, Vec3 center, LivingEntity target) {
        var eyeHit =
                level.clip(
                        new ClipContext(
                                center,
                                target.getEyePosition(),
                                ClipContext.Block.COLLIDER,
                                ClipContext.Fluid.NONE,
                                target));
        if (eyeHit.getType() != HitResult.Type.BLOCK) {
            return true;
        }
        var bodyHit =
                level.clip(
                        new ClipContext(
                                center,
                                target.getBoundingBox().getCenter(),
                                ClipContext.Block.COLLIDER,
                                ClipContext.Fluid.NONE,
                                target));
        return bodyHit.getType() != HitResult.Type.BLOCK;
    }

    private static final class Cloud {
        Vec3 center;
        double radius;
        int remainingTicks;
        int ageTicks;
        final ChemicalSprayAgent agent;
        final UUID ownerId;

        Cloud(
                Vec3 center,
                double radius,
                int remainingTicks,
                int ageTicks,
                ChemicalSprayAgent agent,
                UUID ownerId) {
            this.center = center;
            this.radius = radius;
            this.remainingTicks = remainingTicks;
            this.ageTicks = ageTicks;
            this.agent = agent;
            this.ownerId = ownerId;
        }
    }
}
