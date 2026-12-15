package com.machinera.mhera.forge.qa;

import com.machinera.mhera.fluidtest.FluidWorldChecks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Runs fluid contact checks above the other GameTest structures. */
@GameTestHolder("mhera_qa")
@PrefixGameTestTemplate(false)
public final class FluidWorldGameTests {
    private FluidWorldGameTests() {}

    /** Exercises player and dispenser gas handling and corrosive liquid contact. */
    @GameTest(template = "smoke", batch = "fluid_contact", timeoutTicks = 120)
    public static void industrialFluidContact(GameTestHelper helper) {
        var level = helper.getLevel();
        var near = helper.absolutePos(BlockPos.ZERO);
        var origin = new BlockPos((near.getX() & ~15) + 2, 200, (near.getZ() & ~15) + 2);
        var checks =
                new FluidWorldChecks(
                        level,
                        origin,
                        (name, ok) -> {
                            if (!ok) helper.fail(name);
                        },
                        () -> EntityType.IRON_GOLEM.create(level));
        checks.start(
                FakePlayerFactory.getMinecraft(level),
                id -> ForgeRegistries.FLUIDS.getValue(new ResourceLocation(id)),
                path -> ForgeRegistries.ITEMS.getValue(new ResourceLocation("mhera", path)),
                stack -> FluidUtil.getFluidContained(stack).orElse(FluidStack.EMPTY).getAmount(),
                ModList.get().isLoaded("ecera"));
        helper.runAfterDelay(5, checks::firstPulse);
        helper.runAfterDelay(
                17,
                () -> {
                    checks.verify();
                    helper.succeed();
                });
    }
}
