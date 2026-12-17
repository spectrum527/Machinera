package com.machinera.mhera.forge.qa;

import com.machinera.mhera.fluidtest.FluidWorldChecks;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.common.util.FakePlayer;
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
        var profile = new GameProfile(UUID.randomUUID(), "AcidArmorQA");
        var player = new ServerPlayer(level.getServer(), level, profile, null);
        player.connection = new FakePlayer(level, profile).connection;
        player.setPos(origin.getX(), origin.getY() + 10, origin.getZ());
        for (int tick = 0; tick <= 60; tick++) player.tick();
        checks.verifyGold(player);
        helper.runAfterDelay(5, checks::firstPulse);
        helper.runAfterDelay(
                17,
                () -> {
                    checks.verify();
                    helper.succeed();
                });
    }
}
