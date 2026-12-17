package com.machinera.mhera.logistics;

import com.machinera.mhera.content.TransportSpec;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.machinera.mhera.world.MachineAutomation;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

final class PipeSettings {
    static final String[] COLORS = {
        "",
        "white",
        "orange",
        "magenta",
        "light_blue",
        "yellow",
        "lime",
        "pink",
        "gray",
        "light_gray",
        "cyan",
        "purple",
        "blue",
        "brown",
        "green",
        "red",
        "black"
    };
    static final int[] RGB = {
        0x89949D, 0xECEFF1, 0xFF8C19, 0xCF46C5, 0x58BAEF, 0xFED43D, 0x89CF30, 0xF38BAA, 0x4A5256,
        0xA4A7A7, 0x159899, 0x8F48CA, 0x435BC9, 0x945E3D, 0x5D8E27, 0xD4413F, 0x202328
    };
    static final int ROWS = 9;
    int color;
    int modes;
    boolean powered;
    boolean strict;
    final int[] channels;
    final SimpleContainer samples;

    PipeSettings(TransportSpec spec) {
        samples = spec.sorter() ? new SimpleContainer(ROWS) : null;
        channels = spec.sorter() ? new int[ROWS] : null;
    }

    static int checkedColor(int value) {
        return value >= 0 && value < COLORS.length ? value : 0;
    }

    boolean matches(int channel) {
        return samples != null || color == 0 || channel == color;
    }

    int select(ItemStack stack) {
        if (samples == null) return color;
        for (int i = 0; i < ROWS; i++) {
            var sample = samples.getItem(i);
            if (sample.isEmpty()) continue;
            String tag = MachineAutomation.tagSpec(sample);
            if (tag == null
                    ? TransportPlatform.sameItem(sample, stack)
                    : WorkshopPlatform.tagged(stack, tag)) return channels[i];
        }
        return strict ? -1 : color;
    }

    private int mode(Direction side) {
        return (modes >>> (2 * side.ordinal())) & 3;
    }

    boolean enabled(Direction side) {
        return switch (mode(side)) {
            case 1 -> powered;
            case 2 -> !powered;
            default -> true;
        };
    }

    boolean updateSignal(ServerLevel level, TransportNode node) {
        if (modes == 0) return false;
        boolean signal = level.hasNeighborSignal(node.getBlockPos());
        if (powered == signal) return false;
        powered = signal;
        node.invalidateMachinePorts();
        return true;
    }

    boolean interact(
            TransportNode node,
            Level level,
            Player player,
            ItemStack held,
            Direction side,
            String id) {
        var pos = node.getBlockPos();
        if (!player.mayBuild()
                || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, side, held)) return false;
        if (held.isEmpty() && node.spec.sorter()) {
            if (level instanceof ServerLevel) player.openMenu(node);
            return true;
        }
        if (held.isEmpty() && node.spec.diversion()) {
            if (level instanceof ServerLevel world) {
                int shift = 2 * side.ordinal();
                int mode = (mode(side) + 1) % 3;
                modes = (modes & ~(3 << shift)) | (mode << shift);
                updateSignal(world, node);
                node.setChanged();
                node.invalidateMachinePorts();
                TransportBlock.refreshConnections(world, pos);
                player.sendSystemMessage(
                        Component.translatable(
                                "gui.mhera.diversion." + mode,
                                Component.translatable(
                                        "gui.mhera.pipe." + side.getSerializedName())));
            }
            return true;
        }
        int selected = id.equals("minecraft:wet_sponge") ? 0 : -1;
        for (int i = 1; i < COLORS.length; i++)
            if (id.equals("minecraft:" + COLORS[i] + "_dye")) selected = i;
        if (selected < 0) return false;
        if (level instanceof ServerLevel world && selected != color) {
            color = selected;
            if (color != 0 && !player.getAbilities().instabuild) held.shrink(1);
            node.setChanged();
            node.syncVisual();
            TransportBlock.refreshConnections(world, pos);
        }
        return true;
    }
}
