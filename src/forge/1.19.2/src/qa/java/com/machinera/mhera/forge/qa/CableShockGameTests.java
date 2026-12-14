package com.machinera.mhera.forge.qa;

import com.machinera.mhera.shocktest.CableShockChecks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Runs the live-wire matrix in the Forge dedicated GameTest server. */
@GameTestHolder("mhera_qa")
@PrefixGameTestTemplate(false)
public final class CableShockGameTests {
    private CableShockGameTests() {}

    /** Checks delivered FE, damage source and collision range together. */
    @GameTest(template = "smoke", batch = "insulation", timeoutTicks = 180)
    public static void bareCableDamageUsesDeliveredEnergy(GameTestHelper helper) {
        var nearby = helper.absolutePos(BlockPos.ZERO);
        // Keep the twenty-seven independent circuits away from the other test structures.
        var origin = new BlockPos((nearby.getX() & ~15) + 71, 148, (nearby.getZ() & ~15) + 71);
        int cx = origin.getX() >> 4;
        int cz = origin.getZ() >> 4;
        helper.getLevel().setChunkForced(cx, cz, true);
        helper.getLevel().getChunk(cx, cz);
        arrange(helper, origin);
    }

    private static void arrange(GameTestHelper helper, BlockPos origin) {
        if (!helper.getLevel().isPositionEntityTicking(origin)) {
            helper.runAfterDelay(1, () -> arrange(helper, origin));
            return;
        }
        var checks =
                new CableShockChecks(
                        helper.getLevel(),
                        origin,
                        new CableShockChecks.Host(
                                PlayableGameTests::block,
                                id -> PlayableGameTests.stack(id).getItem(),
                                (pos, fe) -> {
                                    var block = PlayableGameTests.machine(helper, pos);
                                    var saved = block.saveWithoutMetadata();
                                    saved.putLong("fe", fe);
                                    block.load(saved);
                                    block.setChanged();
                                },
                                pos ->
                                        PlayableGameTests.machine(helper, pos)
                                                .saveWithoutMetadata()
                                                .getLong("fe"),
                                EntityType.IRON_GOLEM::create,
                                damage -> damage == DamageSource.MAGIC));
        checks.arrange();
        helper.runAfterDelay(
                3, () -> checks.connect((name, ok) -> PlayableGameTests.check(helper, ok, name)));
        helper.runAfterDelay(
                8,
                () -> {
                    checks.verify((name, ok) -> PlayableGameTests.check(helper, ok, name));
                    helper.getLevel().setChunkForced(origin.getX() >> 4, origin.getZ() >> 4, false);
                    helper.succeed();
                });
    }
}
