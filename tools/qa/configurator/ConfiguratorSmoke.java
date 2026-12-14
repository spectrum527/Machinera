package com.machinera.qa.configurator;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.access.MachineAccess.Channel;
import com.machinera.mhera.compat.mekanism.ConfiguratorBridge;
import com.machinera.mhera.power.CableSides;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Test-only driver. Every interaction passes through Forge's regular server player path. */
@Mod("mhera_configurator_smoke")
public final class ConfiguratorSmoke {
    private static final BlockPos MACHINE = new BlockPos(4, 150, 4);
    private static final BlockPos CABLE = MACHINE.east(3);
    private static final BlockPos BOX = MACHINE.east(6);
    private ServerLevel level;
    private FakePlayer player;
    private ItemStack tool;
    private PrintWriter report;

    public ConfiguratorSmoke() {
        MinecraftForge.EVENT_BUS.addListener(this::start);
    }

    private void start(ServerStartedEvent event) {
        try (var writer = new PrintWriter(Files.newBufferedWriter(Path.of("configurator-check.log")))) {
            report = writer;
            level = event.getServer().overworld();
            try {
                run();
                report.println("RESULT PASS");
            } catch (Throwable failure) {
                failure.printStackTrace(report);
                report.println("RESULT FAIL");
            }
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    private void check(String name, boolean success) {
        if (!success) throw new AssertionError(name);
        report.println("PASS " + name);
        report.flush();
    }

    private void place(String id, BlockPos pos) {
        var block = Objects.requireNonNull(ForgeRegistries.BLOCKS.getValue(ResourceLocation.tryParse(id)));
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        check("placed " + id, level.getBlockState(pos).is(block));
    }

    private void mode(String name, ConfiguratorBridge.Mode expected) throws Exception {
        var item = tool.getItem();
        var current = (Enum<?>) item.getClass().getMethod("getMode", ItemStack.class).invoke(item, tool);
        var value = Arrays.stream(current.getDeclaringClass().getEnumConstants())
                .filter(state -> state.name().equals(name)).findFirst().orElseThrow();
        var setter = Arrays.stream(item.getClass().getMethods())
                .filter(method -> method.getName().equals("setMode") && method.getParameterCount() == 3
                        && method.getParameterTypes()[0].isInstance(tool)
                        && method.getParameterTypes()[1].isInstance(player)
                        && method.getParameterTypes()[2].isInstance(value))
                .findFirst().orElseThrow();
        setter.invoke(item, tool, player, value);
        check("Mekanism " + name + " -> " + expected, ConfiguratorBridge.mode(tool) == expected);
    }

    private void click(BlockPos pos, Direction side, boolean crouching) {
        var hand = InteractionHand.MAIN_HAND;
        player.setPos(pos.getX() + .5, pos.getY(), pos.getZ() - 1.5);
        player.setShiftKeyDown(crouching);
        player.setItemInHand(hand, tool);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(
                side.getStepX() * .5, side.getStepY() * .5, side.getStepZ() * .5), side, pos, false);
        var before = player.containerMenu;
        var result = player.gameMode.useItemOn(player, level, tool, hand, hit);
        check("handled " + ConfiguratorBridge.mode(tool) + " " + side + " crouch=" + crouching
                + " result=" + result, result.consumesAction() && player.containerMenu == before);
    }

    private void run() throws Exception {
        player = FakePlayerFactory.getMinecraft(level);
        player.setGameMode(GameType.SURVIVAL);
        level.getChunk(0, 0);
        tool = new ItemStack(Objects.requireNonNull(
                ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse("mekanism:configurator"))));
        check("real ItemConfigurator", tool.getItem().getClass().getName().equals("mekanism.common.item.ItemConfigurator"));
        for (Method method : tool.getItem().getClass().getMethods()) {
            if (method.getName().equals("setMode") || method.getName().equals("getMode")) report.println(method);
        }
        place("mhera:macerator", MACHINE);
        place("mhera:copper_cable", CABLE);
        place("mhera:batbox", BOX);
        var machine = Objects.requireNonNull(level.getBlockEntity(MACHINE));
        int[] bits = new int[3];
        for (var channel : Channel.values()) {
            var expected = switch (channel) {
                case ITEM -> ConfiguratorBridge.Mode.ITEMS;
                case FLUID -> ConfiguratorBridge.Mode.FLUIDS;
                case ENERGY -> ConfiguratorBridge.Mode.ENERGY;
            };
            mode("CONFIGURATE_" + expected.name(), expected);
            for (int permission : new int[] {3, 2, 1, 0}) {
                click(MACHINE, Direction.UP, false);
                bits[channel.ordinal()] = permission;
                for (var other : Channel.values()) {
                    int actual = MachineAccess.packed(machine, other);
                    check("single " + channel + " click observes " + other + "=" + actual,
                            actual == bits[other.ordinal()]);
                }
            }
        }
        click(CABLE, Direction.UP, false);
        check("energy disconnects one cable face", CableSides.mask(level, CABLE) == 1 << Direction.UP.get3DDataValue());
        click(CABLE, Direction.UP, false);
        check("energy restores cable", CableSides.mask(level, CABLE) == 0);
        mode("ROTATE", ConfiguratorBridge.Mode.ROTATE);
        click(MACHINE, Direction.EAST, false);
        check("horizontal rotation", MachineAccess.front(machine) == Direction.EAST);
        click(MACHINE, Direction.EAST, true);
        check("reverse rotation", MachineAccess.front(machine) == Direction.WEST);
        var box = Objects.requireNonNull(level.getBlockEntity(BOX));
        click(BOX, Direction.UP, false);
        check("six-face rotation", MachineAccess.front(box) == Direction.UP);
        mode("WRENCH", ConfiguratorBridge.Mode.WRENCH);
        click(BOX, Direction.EAST, false);
        check("wrench rotates", MachineAccess.front(box) == Direction.EAST && level.getBlockEntity(BOX) == box);
        var port = box.getCapability(ForgeCapabilities.ENERGY, Direction.WEST).orElseThrow(AssertionError::new);
        check("inject 100 FE", port.receiveEnergy(100, false) == 100 && port.getEnergyStored() == 100);
        click(BOX, Direction.SOUTH, true);
        check("wrench dismantles", level.getBlockState(BOX).isAir() && level.getBlockEntity(BOX) == null);
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(BOX).inflate(1));
        check("single retained BatBox", drops.size() == 1 && drops.get(0).getItem().getCount() == 1
                && drops.get(0).getItem().is(ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse("mhera:batbox"))));
        var drop = drops.get(0).getItem();
        check("80 FE retained", drop.hasTag() && drop.getTag().getLong("mhera_fe") == 80);
        check("configurator remains intact", player.getMainHandItem() == tool && tool.getCount() == 1);
    }
}
