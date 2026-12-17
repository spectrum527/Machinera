package com.machinera.mhera.equipment;

import com.machinera.mhera.audio.IndustrialSounds;
import com.machinera.mhera.compat.CuriosBack;
import com.machinera.mhera.content.FluidSpreaderLogic;
import com.machinera.mhera.content.PortableSprayRegistry;
import com.machinera.mhera.content.PortableSprayRegistry.ChemicalSprayAgent;
import com.machinera.mhera.content.PortableSprayRegistry.FlammableSprayFuel;
import com.machinera.mhera.content.PortableSprayRegistry.SprayEffectMode;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Shared server-side combat, particle, fuel-validation, and tooltip logic for the High-Pressure
 * Flamethrower and Chemical Sprayer across all supported Minecraft versions.
 */
public final class PortableSprayLogic {
    /** Maximum continuous use duration passed to Minecraft's hold-to-use item lifecycle. */
    public static final int USE_DURATION_TICKS = 72_000;

    /** Internal tank capacity of portable spray weapons, in millibuckets. */
    public static final int CAPACITY_MB = PortableSprayRegistry.DEFAULT_CAPACITY_MB;

    private static final int FLAME_SOUND_INTERVAL = 4;
    private static final int FLAME_DAMAGE_INTERVAL = 4;
    private static final int CHEMICAL_SOUND_INTERVAL = 5;
    private static final int CHEMICAL_DAMAGE_INTERVAL = 5;
    private static final int CHEMICAL_CLOUD_INTERVAL = 6;

    /** Distinguishes the two portable pressurized fluid spray weapon families. */
    public enum SprayKind {
        FLAMETHROWER,
        CHEMICAL_SPRAYER
    }

    private PortableSprayLogic() {}

    /** Reports whether {@code fluidId} is accepted by a spray weapon of {@code kind}. */
    public static boolean acceptsFluid(SprayKind kind, String fluidId) {
        if (kind == null || fluidId == null || fluidId.isEmpty()) {
            return false;
        }
        return switch (kind) {
            case FLAMETHROWER ->
                    PortableSprayRegistry.isFlammableFuel(
                            fluidId, tag -> SprayPlatform.fluidTagged(fluidId, tag));
            case CHEMICAL_SPRAYER ->
                    PortableSprayRegistry.isChemicalAgent(
                            fluidId, tag -> SprayPlatform.fluidTagged(fluidId, tag));
        };
    }

    /** Reports whether {@code player} can begin holding right-click to spray with {@code stack}. */
    public static boolean canStartSpray(SprayKind kind, Player player, ItemStack stack) {
        if (kind == null || player == null || stack == null || stack.isEmpty()) {
            return false;
        }
        String fluidId = SprayPlatform.fluidId(stack);
        int amount = SprayPlatform.fluidAmount(stack);
        if (fluidId.isEmpty() || amount <= 0) {
            return false;
        }
        boolean creative = player.isCreative();
        return switch (kind) {
            case FLAMETHROWER -> {
                var fuel =
                        PortableSprayRegistry.findFlammableFuel(
                                fluidId, tag -> SprayPlatform.fluidTagged(fluidId, tag));
                yield fuel != null && (creative || amount >= fuel.mbPerTick());
            }
            case CHEMICAL_SPRAYER -> {
                var agent =
                        PortableSprayRegistry.findChemicalAgent(
                                fluidId, tag -> SprayPlatform.fluidTagged(fluidId, tag));
                yield agent != null && (creative || amount >= agent.mbPerTick());
            }
        };
    }

    /** Dispatches one server tick of continuous spraying for {@code kind}. */
    public static void tick(
            SprayKind kind,
            ServerLevel level,
            LivingEntity user,
            ItemStack stack,
            int remainingUseTicks) {
        if (kind == SprayKind.FLAMETHROWER) {
            tickFlamethrower(level, user, stack, remainingUseTicks);
        } else if (kind == SprayKind.CHEMICAL_SPRAYER) {
            tickChemicalSprayer(level, user, stack, remainingUseTicks);
        }
    }

    /** Drives one server tick of High-Pressure Flamethrower spraying. */
    public static void tickFlamethrower(
            ServerLevel level, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        if (level == null || user == null || stack == null || stack.isEmpty()) {
            return;
        }
        String fluidId = SprayPlatform.fluidId(stack);
        int stored = SprayPlatform.fluidAmount(stack);
        FlammableSprayFuel fuel =
                PortableSprayRegistry.findFlammableFuel(
                        fluidId, tag -> SprayPlatform.fluidTagged(fluidId, tag));
        boolean creative = user instanceof Player player && player.isCreative();
        if (fuel == null || stored <= 0 || (!creative && stored < fuel.mbPerTick())) {
            user.stopUsingItem();
            return;
        }
        if (!creative && !SprayPlatform.drainFluid(stack, fuel.mbPerTick())) {
            user.stopUsingItem();
            return;
        }

        int usedTicks = Math.max(0, USE_DURATION_TICKS - remainingUseTicks);
        if (usedTicks % FLAME_SOUND_INTERVAL == 0) {
            IndustrialSounds.play(level, user.blockPosition(), "item.flamethrower.spray");
        }

        AimFrame aim = AimFrame.of(user, fuel.range());
        BlockHitResult blockHit =
                level.clip(
                        new ClipContext(
                                aim.eye,
                                aim.end,
                                ClipContext.Block.COLLIDER,
                                ClipContext.Fluid.NONE,
                                user));
        double effectiveRange =
                blockHit.getType() == HitResult.Type.BLOCK
                        ? aim.eye.distanceTo(blockHit.getLocation())
                        : fuel.range();

        emitFlamethrowerParticles(level, aim, fuel, effectiveRange, blockHit);

        if (usedTicks % FLAME_DAMAGE_INTERVAL == 0) {
            applyFlameConeDamage(level, user, aim, fuel);
        }
    }

    /** Drives one server tick of Chemical Sprayer spraying and lingering cloud emission. */
    public static void tickChemicalSprayer(
            ServerLevel level, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        if (level == null || user == null || stack == null || stack.isEmpty()) {
            return;
        }
        String fluidId = SprayPlatform.fluidId(stack);
        int stored = SprayPlatform.fluidAmount(stack);
        ChemicalSprayAgent agent =
                PortableSprayRegistry.findChemicalAgent(
                        fluidId, tag -> SprayPlatform.fluidTagged(fluidId, tag));
        boolean creative = user instanceof Player player && player.isCreative();
        if (agent == null || stored <= 0 || (!creative && stored < agent.mbPerTick())) {
            user.stopUsingItem();
            return;
        }
        if (!creative && !SprayPlatform.drainFluid(stack, agent.mbPerTick())) {
            user.stopUsingItem();
            return;
        }

        int usedTicks = Math.max(0, USE_DURATION_TICKS - remainingUseTicks);
        if (usedTicks % CHEMICAL_SOUND_INTERVAL == 0) {
            IndustrialSounds.play(level, user.blockPosition(), "item.chemical_sprayer.spray");
        }

        AimFrame aim = AimFrame.of(user, agent.range());
        BlockHitResult blockHit =
                level.clip(
                        new ClipContext(
                                aim.eye,
                                aim.end,
                                ClipContext.Block.COLLIDER,
                                ClipContext.Fluid.NONE,
                                user));
        double effectiveRange =
                blockHit.getType() == HitResult.Type.BLOCK
                        ? aim.eye.distanceTo(blockHit.getLocation())
                        : agent.range();

        emitChemicalParticles(level, aim, agent, effectiveRange);

        if (usedTicks % CHEMICAL_CLOUD_INTERVAL == 0
                && agent.cloudDurationTicks() > 0
                && agent.cloudRadius() > 0.0) {
            Vec3 cloudCenter =
                    blockHit.getType() == HitResult.Type.BLOCK
                            ? blockHit.getLocation().add(aim.look.scale(-0.4))
                            : aim.eye.add(aim.look.scale(agent.range() * 0.65));
            ChemicalCloudManager.spawnOrRefresh(level, cloudCenter, agent, user);
        }

        if (usedTicks % CHEMICAL_DAMAGE_INTERVAL == 0) {
            applyChemicalConeDamage(level, user, aim, agent);
        }
    }

    /**
     * Emits one server tick of stationary chemical dispersion from a Fluid Spreader nozzle:
     * directional gas/mist plume particles, periodic lingering cloud refresh, and soft spray audio.
     */
    public static void emitBlockChemicalDispersion(
            ServerLevel level,
            BlockPos pos,
            Direction facing,
            double clearRange,
            boolean hitWall,
            ChemicalSprayAgent agent,
            boolean atomizing,
            long gameTime) {
        if (level == null || pos == null || facing == null || agent == null) {
            return;
        }
        Vec3 forward = new Vec3(facing.getStepX(), facing.getStepY(), facing.getStepZ());
        Vec3 nozzle = Vec3.atCenterOf(pos).add(forward.scale(0.55));
        double effectiveRange =
                Math.max(0.4, Math.min(clearRange, FluidSpreaderLogic.MAX_SPREAD_RANGE));
        AimFrame aim = AimFrame.fromAxis(nozzle, forward, effectiveRange);
        emitSpreaderParticles(level, aim, agent, effectiveRange, atomizing);

        if (Math.floorMod(gameTime, FluidSpreaderLogic.SOUND_INTERVAL_TICKS) == 0) {
            IndustrialSounds.play(
                    level, pos, "item.chemical_sprayer.spray", 0.35F, atomizing ? 1.15F : 0.92F);
        }

        if (Math.floorMod(gameTime, FluidSpreaderLogic.CLOUD_REFRESH_INTERVAL_TICKS) == 0) {
            double cloudDist = FluidSpreaderLogic.cloudDistance(effectiveRange, hitWall);
            if (cloudDist > 0.0) {
                Vec3 cloudCenter = nozzle.add(forward.scale(cloudDist));
                int duration =
                        agent.cloudDurationTicks() > 0
                                ? agent.cloudDurationTicks()
                                : FluidSpreaderLogic.FALLBACK_CLOUD_DURATION_TICKS;
                double radius =
                        agent.cloudRadius() > 0.0
                                ? agent.cloudRadius()
                                : FluidSpreaderLogic.FALLBACK_CLOUD_RADIUS;
                ChemicalCloudManager.spawnOrRefresh(
                        level, cloudCenter, agent, null, duration, radius);
            }
        }
    }

    /**
     * Samples the loader's fluid contact once per living entity and pulse. This includes stationary
     * entities and accounts for the height of shallow flows without counting adjacent blocks twice.
     */
    public static void tickCausticContact(
            Level level, LivingEntity target, Supplier<? extends Fluid> solution) {
        tickCorrosiveContact(level, target, solution, "mhera:sodium_hydroxide");
    }

    /** Uses the same protective gear and damage cadence for placed acids and alkalis as sprays. */
    public static void tickCorrosiveContact(
            Level level, LivingEntity target, Supplier<? extends Fluid> solution, String id) {
        if (target.tickCount % CHEMICAL_DAMAGE_INTERVAL != 0
                || !(level instanceof ServerLevel server)
                || !target.isInFluidType(solution.get().getFluidType())
                || shouldSkipTarget(target, null)) {
            return;
        }
        var agent =
                PortableSprayRegistry.findChemicalAgent(
                        id, tag -> SprayPlatform.fluidTagged(id, tag));
        applyChemicalHit(server, target, null, agent);
    }

    /**
     * Resolves chemical damage and status effects against {@code target}, honoring full chemical
     * suit protection and avoiding invulnerability-frame swallowing on mixed physical + magic
     * agents.
     *
     * @param level server dimension
     * @param target affected living entity
     * @param attacker spraying entity, or {@code null} if unavailable
     * @param agent chemical agent profile
     */
    public static void applyChemicalHit(
            ServerLevel level,
            LivingEntity target,
            LivingEntity attacker,
            ChemicalSprayAgent agent) {
        if (level == null || target == null || agent == null || !target.isAlive()) {
            return;
        }
        boolean protectedBySuit = ArmorEffects.hasChemicalProtection(target);
        float mult = protectedBySuit ? agent.suitDamageMultiplier() : 1.0F;
        float phys = agent.physicalDamage() * mult;
        float mag = agent.magicDamage() * mult;
        boolean acid = "mhera:sulfuric_acid".equals(agent.fluidIdOrTag());
        if (acid && phys > 0.0F) {
            // A normal physical hit also wears every equipped armor piece, even gold at
            // one durability. Apply armor reduction first, then deliver one non-wearing
            // hit. Only the opt-in corrosion pass below may consume item durability.
            mag += SprayPlatform.afterArmor(level, target, phys);
            phys = 0.0F;
        }

        boolean physApplied = false;
        if (phys > 0.0F) {
            physApplied = SprayPlatform.dealPhysicalDamage(level, target, attacker, phys);
        }
        boolean magApplied = false;
        if (mag > 0.0F && target.isAlive()) {
            if (physApplied) {
                int savedInvulnerable = target.invulnerableTime;
                target.invulnerableTime = 0;
                magApplied = SprayPlatform.dealMagicDamage(level, target, attacker, mag);
                if (target.invulnerableTime < savedInvulnerable) {
                    target.invulnerableTime = savedInvulnerable;
                }
            } else {
                magApplied = SprayPlatform.dealMagicDamage(level, target, attacker, mag);
            }
        }

        boolean hitApplied = physApplied || magApplied || (phys <= 0.0F && mag <= 0.0F);
        if (hitApplied
                && agent.armorCorrosionDurability() > 0
                && target.isAlive()
                && !(acid && protectedBySuit)
                && !(target instanceof Player player && player.isCreative())) {
            int wear = agent.armorCorrosionDurability();
            SprayPlatform.corrodeArmorSlots(level, target, wear, acid);
            if (acid) {
                // The Aether defaults to a separate glove slot. Its Curios override uses hands.
                for (var group : List.of("aether_gloves", "hands")) {
                    for (var glove : CuriosBack.slots(target, group)) {
                        if (glove.isDamageableItem() && acidCorrodes(glove))
                            SprayPlatform.corrodeGlove(level, target, glove, wear);
                    }
                }
            }
        }

        if (!protectedBySuit && target.isAlive() && agent.effectDurationTicks() > 0) {
            switch (agent.effectMode()) {
                case POISON_OR_WEAKNESS -> {
                    var poison =
                            new MobEffectInstance(
                                    MobEffects.POISON,
                                    agent.effectDurationTicks(),
                                    agent.effectAmplifier());
                    if (target.canBeAffected(poison)) {
                        target.addEffect(poison);
                    } else {
                        target.addEffect(
                                new MobEffectInstance(
                                        MobEffects.WEAKNESS,
                                        agent.effectDurationTicks(),
                                        agent.effectAmplifier()));
                    }
                }
                case BLINDNESS ->
                        target.addEffect(
                                new MobEffectInstance(
                                        MobEffects.BLINDNESS,
                                        agent.effectDurationTicks(),
                                        agent.effectAmplifier()));
                case NONE -> {}
            }
        }
    }

    /** Reports whether the fluid durability bar should render for {@code stack}. */
    public static boolean isBarVisible(ItemStack stack) {
        return SprayPlatform.fluidAmount(stack) > 0;
    }

    /** Computes the 0..13 durability bar width representing stored fluid volume. */
    public static int barWidth(ItemStack stack) {
        int amount = SprayPlatform.fluidAmount(stack);
        return Math.max(0, Math.min(13, (int) Math.round(13.0 * amount / CAPACITY_MB)));
    }

    /** Returns the RGB durability bar tint matching the currently loaded spray fluid. */
    public static int barColor(SprayKind kind, ItemStack stack) {
        String fluidId = SprayPlatform.fluidId(stack);
        if (kind == SprayKind.FLAMETHROWER) {
            var fuel =
                    PortableSprayRegistry.findFlammableFuel(
                            fluidId, tag -> SprayPlatform.fluidTagged(fluidId, tag));
            return fuel != null ? fuel.flameColorRgb() : 0xFF7A28;
        }
        var agent =
                PortableSprayRegistry.findChemicalAgent(
                        fluidId, tag -> SprayPlatform.fluidTagged(fluidId, tag));
        return agent != null ? agent.particleColorRgb() : 0xB8E050;
    }

    /** Appends current fluid tank state to the item tooltip. */
    public static void appendTooltip(SprayKind kind, ItemStack stack, Consumer<Component> tooltip) {
        int amount = SprayPlatform.fluidAmount(stack);
        Component fluidName = SprayPlatform.fluidDisplayName(stack);
        if (amount > 0 && fluidName != null) {
            tooltip.accept(
                    Component.translatable(
                                    "tooltip.mhera.spray.loaded", fluidName, amount, CAPACITY_MB)
                            .withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.accept(
                    Component.translatable("tooltip.mhera.spray.empty", CAPACITY_MB)
                            .withStyle(ChatFormatting.GRAY));
        }
    }

    private static boolean acidCorrodes(ItemStack stack) {
        return PortableSprayRegistry.isAcidCorrodibleArmor(
                SprayPlatform.itemId(stack), tag -> SprayPlatform.itemTagged(stack, tag));
    }

    static void corrodeSlotIfMatch(
            ServerLevel level,
            LivingEntity target,
            EquipmentSlot slot,
            int durability,
            boolean acid) {
        ItemStack stack = target.getItemBySlot(slot);
        if (stack.isEmpty() || !stack.isDamageableItem()) {
            return;
        }
        if (acid
                ? acidCorrodes(stack)
                : PortableSprayRegistry.isAlkaliCorrodibleArmor(
                        SprayPlatform.itemId(stack), tag -> SprayPlatform.itemTagged(stack, tag))) {
            SprayPlatform.corrodeArmor(level, target, slot, stack, durability);
        }
    }

    static boolean shouldSkipTarget(LivingEntity target, UUID ownerId) {
        if (target == null || !target.isAlive() || target.isSpectator()) {
            return true;
        }
        if (target instanceof Player player && player.isCreative()) {
            return true;
        }
        if (ownerId != null) {
            if (ownerId.equals(target.getUUID())) {
                return true;
            }
            if (SprayPlatform.isOwnedPet(target, ownerId)) {
                return true;
            }
        }
        return false;
    }

    private static void emitFlamethrowerParticles(
            ServerLevel level,
            AimFrame aim,
            FlammableSprayFuel fuel,
            double effectiveRange,
            BlockHitResult blockHit) {
        RandomSource random = level.getRandom();
        double tanHalf = Math.tan(Math.toRadians(fuel.coneHalfAngleDeg()));
        double clampedRange = Math.max(0.4, effectiveRange);
        double muzzleLead = Math.min(0.65, clampedRange * 0.4);
        Vec3 muzzle = aim.muzzle(muzzleLead);
        double streamLength = Math.max(0.15, clampedRange - muzzleLead);
        double jetScale = Math.min(1.0, clampedRange / Math.max(1.0, fuel.range()));

        for (int i = 0; i < 7; i++) {
            Vec3 dir = aim.coneDirection(tanHalf * 0.72, random);
            double offset = random.nextDouble() * Math.min(1.2, streamLength * 0.35);
            Vec3 origin = muzzle.add(dir.scale(offset));
            double speed = (0.42 + random.nextDouble() * 0.30) * jetScale;
            level.sendParticles(
                    ParticleTypes.FLAME,
                    origin.x,
                    origin.y,
                    origin.z,
                    0,
                    dir.x * speed,
                    dir.y * speed,
                    dir.z * speed,
                    1.0);
        }
        for (int i = 0; i < 6; i++) {
            Vec3 dir = aim.coneDirection(tanHalf, random);
            double offset = random.nextDouble() * Math.min(1.8, streamLength * 0.45);
            Vec3 origin = muzzle.add(dir.scale(offset));
            double speed = (0.34 + random.nextDouble() * 0.24) * jetScale;
            level.sendParticles(
                    ParticleTypes.SMALL_FLAME,
                    origin.x,
                    origin.y,
                    origin.z,
                    0,
                    dir.x * speed,
                    dir.y * speed,
                    dir.z * speed,
                    1.0);
        }
        for (int i = 0; i < 4; i++) {
            double dist = streamLength * (0.20 + random.nextDouble() * 0.72);
            Vec3 pos = aim.pointInCone(muzzle, dist, tanHalf * 0.78, random);
            float scale = 1.15F + random.nextFloat() * 0.55F;
            SprayPlatform.sendDustParticle(level, pos.x, pos.y, pos.z, fuel.flameColorRgb(), scale);
        }
        for (int i = 0; i < 2; i++) {
            double dist = streamLength * (0.72 + random.nextDouble() * 0.28);
            Vec3 pos = aim.pointInCone(muzzle, dist, tanHalf * 0.85, random);
            level.sendParticles(
                    ParticleTypes.SMOKE,
                    pos.x,
                    pos.y,
                    pos.z,
                    0,
                    aim.look.x * 0.08,
                    aim.look.y * 0.08 + 0.04,
                    aim.look.z * 0.08,
                    1.0);
        }
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            Vec3 splash = blockHit.getLocation().add(aim.look.scale(-0.15));
            for (int i = 0; i < 4; i++) {
                double vx = (random.nextDouble() - 0.5) * 0.22;
                double vy = random.nextDouble() * 0.18;
                double vz = (random.nextDouble() - 0.5) * 0.22;
                level.sendParticles(
                        (i & 1) == 0 ? ParticleTypes.FLAME : ParticleTypes.SMALL_FLAME,
                        splash.x,
                        splash.y,
                        splash.z,
                        0,
                        vx,
                        vy,
                        vz,
                        1.0);
            }
        }
    }

    private static void emitChemicalParticles(
            ServerLevel level, AimFrame aim, ChemicalSprayAgent agent, double effectiveRange) {
        RandomSource random = level.getRandom();
        double tanHalf = Math.tan(Math.toRadians(agent.coneHalfAngleDeg()));
        double clampedRange = Math.max(0.4, effectiveRange);
        double muzzleLead = Math.min(0.65, clampedRange * 0.4);
        Vec3 muzzle = aim.muzzle(muzzleLead);
        double streamLength = Math.max(0.15, clampedRange - muzzleLead);
        double jetScale = Math.min(1.0, clampedRange / Math.max(1.0, agent.range()));

        for (int i = 0; i < 9; i++) {
            double dist = streamLength * (0.14 + random.nextDouble() * 0.86);
            Vec3 pos = aim.pointInCone(muzzle, dist, tanHalf * 0.92, random);
            float scale = 1.40F + random.nextFloat() * 0.75F;
            SprayPlatform.sendDustParticle(
                    level, pos.x, pos.y, pos.z, agent.particleColorRgb(), scale);
        }
        SprayEffectMode mode = agent.effectMode();
        if (mode == SprayEffectMode.BLINDNESS) {
            for (int i = 0; i < 4; i++) {
                Vec3 dir = aim.coneDirection(tanHalf * 0.88, random);
                double speed = (0.34 + random.nextDouble() * 0.22) * jetScale;
                level.sendParticles(
                        ParticleTypes.CLOUD,
                        muzzle.x,
                        muzzle.y,
                        muzzle.z,
                        0,
                        dir.x * speed,
                        dir.y * speed,
                        dir.z * speed,
                        1.0);
            }
        } else if (mode == SprayEffectMode.POISON_OR_WEAKNESS) {
            for (int i = 0; i < 3; i++) {
                Vec3 dir = aim.coneDirection(tanHalf * 0.88, random);
                double speed = (0.30 + random.nextDouble() * 0.20) * jetScale;
                level.sendParticles(
                        ParticleTypes.SNEEZE,
                        muzzle.x,
                        muzzle.y,
                        muzzle.z,
                        0,
                        dir.x * speed,
                        dir.y * speed,
                        dir.z * speed,
                        1.0);
            }
            for (int i = 0; i < 2; i++) {
                Vec3 dir = aim.coneDirection(tanHalf * 0.95, random);
                double speed = (0.24 + random.nextDouble() * 0.16) * jetScale;
                level.sendParticles(
                        ParticleTypes.SMOKE,
                        muzzle.x,
                        muzzle.y,
                        muzzle.z,
                        0,
                        dir.x * speed,
                        dir.y * speed,
                        dir.z * speed,
                        1.0);
            }
        } else {
            for (int i = 0; i < 3; i++) {
                Vec3 dir = aim.coneDirection(tanHalf * 0.88, random);
                double speed = (0.30 + random.nextDouble() * 0.20) * jetScale;
                level.sendParticles(
                        ParticleTypes.CLOUD,
                        muzzle.x,
                        muzzle.y,
                        muzzle.z,
                        0,
                        dir.x * speed,
                        dir.y * speed,
                        dir.z * speed,
                        1.0);
            }
        }
    }

    private static void emitSpreaderParticles(
            ServerLevel level,
            AimFrame aim,
            ChemicalSprayAgent agent,
            double effectiveRange,
            boolean atomizing) {
        RandomSource random = level.getRandom();
        double tanHalf = Math.tan(Math.toRadians(atomizing ? 30.0 : 34.0));
        double jetScale = Math.min(1.0, effectiveRange / FluidSpreaderLogic.MAX_SPREAD_RANGE);
        for (int i = 0; i < 6; i++) {
            double dist = effectiveRange * (0.08 + random.nextDouble() * 0.82);
            Vec3 pos = aim.pointInCone(aim.eye, dist, tanHalf * 0.9, random);
            float scale = (atomizing ? 1.35F : 1.55F) + random.nextFloat() * 0.65F;
            SprayPlatform.sendDustParticle(
                    level, pos.x, pos.y, pos.z, agent.particleColorRgb(), scale);
        }
        if (atomizing) {
            for (int i = 0; i < 3; i++) {
                Vec3 dir = aim.coneDirection(tanHalf * 0.85, random);
                double speed = (0.24 + random.nextDouble() * 0.16) * jetScale;
                level.sendParticles(
                        ParticleTypes.CLOUD,
                        aim.eye.x,
                        aim.eye.y,
                        aim.eye.z,
                        0,
                        dir.x * speed,
                        dir.y * speed,
                        dir.z * speed,
                        1.0);
            }
        } else {
            for (int i = 0; i < 2; i++) {
                Vec3 dir = aim.coneDirection(tanHalf * 0.9, random);
                double speed = (0.20 + random.nextDouble() * 0.14) * jetScale;
                level.sendParticles(
                        ParticleTypes.SNEEZE,
                        aim.eye.x,
                        aim.eye.y,
                        aim.eye.z,
                        0,
                        dir.x * speed,
                        dir.y * speed,
                        dir.z * speed,
                        1.0);
            }
            if ((level.getGameTime() & 1L) == 0) {
                Vec3 dir = aim.coneDirection(tanHalf, random);
                double speed = (0.16 + random.nextDouble() * 0.12) * jetScale;
                level.sendParticles(
                        ParticleTypes.SMOKE,
                        aim.eye.x,
                        aim.eye.y,
                        aim.eye.z,
                        0,
                        dir.x * speed,
                        dir.y * speed,
                        dir.z * speed,
                        1.0);
            }
        }
    }

    private static void applyFlameConeDamage(
            ServerLevel level, LivingEntity user, AimFrame aim, FlammableSprayFuel fuel) {
        double cosHalf = Math.cos(Math.toRadians(fuel.coneHalfAngleDeg()));
        AABB searchBox = coneSearchBox(aim, fuel.range(), fuel.coneHalfAngleDeg());
        UUID ownerId = user.getUUID();
        for (var target :
                level.getEntitiesOfClass(LivingEntity.class, searchBox, LivingEntity::isAlive)) {
            if (shouldSkipTarget(target, ownerId)) {
                continue;
            }
            if (!isInSprayCone(aim.eye, aim.look, fuel.range(), cosHalf, target.getBoundingBox())) {
                continue;
            }
            if (!hasLineOfSight(level, aim.eye, target, user)) {
                continue;
            }
            SprayPlatform.dealFireDamage(level, target, user, fuel.fireDamage());
            if (fuel.igniteSeconds() > 0 && target.isAlive()) {
                SprayPlatform.ignite(target, fuel.igniteSeconds());
            }
        }
    }

    private static void applyChemicalConeDamage(
            ServerLevel level, LivingEntity user, AimFrame aim, ChemicalSprayAgent agent) {
        double cosHalf = Math.cos(Math.toRadians(agent.coneHalfAngleDeg()));
        AABB searchBox = coneSearchBox(aim, agent.range(), agent.coneHalfAngleDeg());
        UUID ownerId = user.getUUID();
        for (var target :
                level.getEntitiesOfClass(LivingEntity.class, searchBox, LivingEntity::isAlive)) {
            if (shouldSkipTarget(target, ownerId)) {
                continue;
            }
            if (!isInSprayCone(
                    aim.eye, aim.look, agent.range(), cosHalf, target.getBoundingBox())) {
                continue;
            }
            if (!hasLineOfSight(level, aim.eye, target, user)) {
                continue;
            }
            applyChemicalHit(level, target, user, agent);
        }
    }

    private static AABB coneSearchBox(AimFrame aim, double range, double coneHalfAngleDeg) {
        double lateral = range * Math.sin(Math.toRadians(coneHalfAngleDeg)) + 1.0;
        return new AABB(aim.eye, aim.end).inflate(lateral);
    }

    private static boolean isInSprayCone(
            Vec3 origin, Vec3 forward, double range, double cosHalfAngle, AABB targetBox) {
        Vec3 center = targetBox.getCenter();
        double projection = Mth.clamp(center.subtract(origin).dot(forward), 0.0, range);
        Vec3 rayPoint = origin.add(forward.scale(projection));
        Vec3 closest =
                new Vec3(
                        Mth.clamp(rayPoint.x, targetBox.minX, targetBox.maxX),
                        Mth.clamp(rayPoint.y, targetBox.minY, targetBox.maxY),
                        Mth.clamp(rayPoint.z, targetBox.minZ, targetBox.maxZ));
        Vec3 delta = closest.subtract(origin);
        double distSq = delta.lengthSqr();
        if (distSq > range * range) {
            return false;
        }
        if (distSq < 0.25) {
            return true;
        }
        return delta.dot(forward) >= Math.sqrt(distSq) * cosHalfAngle;
    }

    private static boolean hasLineOfSight(
            ServerLevel level, Vec3 origin, LivingEntity target, LivingEntity user) {
        var bodyHit =
                level.clip(
                        new ClipContext(
                                origin,
                                target.getBoundingBox().getCenter(),
                                ClipContext.Block.COLLIDER,
                                ClipContext.Fluid.NONE,
                                user));
        if (bodyHit.getType() != HitResult.Type.BLOCK) {
            return true;
        }
        var eyeHit =
                level.clip(
                        new ClipContext(
                                origin,
                                target.getEyePosition(),
                                ClipContext.Block.COLLIDER,
                                ClipContext.Fluid.NONE,
                                user));
        return eyeHit.getType() != HitResult.Type.BLOCK;
    }

    private static final class AimFrame {
        final Vec3 eye;
        final Vec3 look;
        final Vec3 right;
        final Vec3 up;
        final Vec3 end;

        private AimFrame(Vec3 eye, Vec3 look, Vec3 right, Vec3 up, Vec3 end) {
            this.eye = eye;
            this.look = look;
            this.right = right;
            this.up = up;
            this.end = end;
        }

        static AimFrame of(LivingEntity user, double range) {
            return fromAxis(user.getEyePosition(), user.getLookAngle().normalize(), range);
        }

        static AimFrame fromAxis(Vec3 origin, Vec3 direction, double range) {
            Vec3 look = direction.normalize();
            Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0));
            if (right.lengthSqr() < 1.0E-4) {
                right = new Vec3(1.0, 0.0, 0.0);
            } else {
                right = right.normalize();
            }
            Vec3 up = right.cross(look).normalize();
            Vec3 end = origin.add(look.scale(range));
            return new AimFrame(origin, look, right, up, end);
        }

        Vec3 muzzle(double forwardLead) {
            return eye.add(look.scale(forwardLead)).add(up.scale(-0.16)).add(right.scale(0.16));
        }

        Vec3 coneDirection(double maxTan, RandomSource random) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double spread = maxTan * Math.sqrt(random.nextDouble());
            double rx = Math.cos(angle) * spread;
            double ry = Math.sin(angle) * spread;
            return look.add(right.scale(rx)).add(up.scale(ry)).normalize();
        }

        Vec3 pointInCone(Vec3 muzzle, double dist, double maxTan, RandomSource random) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double radius = dist * maxTan * Math.sqrt(random.nextDouble());
            return muzzle.add(look.scale(dist))
                    .add(right.scale(Math.cos(angle) * radius))
                    .add(up.scale(Math.sin(angle) * radius));
        }
    }
}
