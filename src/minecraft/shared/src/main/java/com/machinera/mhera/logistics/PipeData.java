package com.machinera.mhera.logistics;

import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.ObjIntConsumer;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

/** Common save keys. The first stack keeps its original loader-specific key for old saves. */
final class PipeData {
    private PipeData() {}

    static void write(
            TransportNode node,
            boolean client,
            ObjIntConsumer<String> number,
            BiConsumer<String, ItemStack> stack) {
        if (node.transit == null) return;
        var settings = node.settings;
        number.accept("pipe_color", settings.color);
        if (!client) {
            number.accept("diversion", settings.modes);
            number.accept("turn", node.transit.turn);
            if (settings.samples != null) {
                number.accept("strict", settings.strict ? 1 : 0);
                for (int i = 0; i < PipeSettings.ROWS; i++) {
                    number.accept("channel_" + i, settings.channels[i]);
                    var sample = settings.samples.getItem(i);
                    if (!sample.isEmpty()) stack.accept("sample_" + i, sample);
                }
            }
        }
        number.accept("parcel_count", node.transit.items.size());
        int index = 0;
        for (var parcel : node.transit.items) {
            String prefix = "parcel_" + index + "_";
            if (index++ != 0) stack.accept(prefix + "item", parcel.stack());
            if (parcel.from() != null) number.accept(prefix + "from", 1 + parcel.from().ordinal());
            if (client) {
                if (parcel.to() != null) number.accept(prefix + "to", 1 + parcel.to().ordinal());
                long age =
                        parcel.entered() == Long.MIN_VALUE
                                ? node.spec.travelTicks()
                                : node.getLevel().getGameTime() - parcel.entered();
                number.accept(
                        prefix + "age", (int) Math.min(node.spec.travelTicks(), Math.max(0, age)));
            } else {
                number.accept(prefix + "color", parcel.color());
                var home = parcel.home();
                if (home != null) {
                    number.accept(prefix + "home", 1 + home.face().ordinal());
                    number.accept(prefix + "x", home.pos().getX());
                    number.accept(prefix + "y", home.pos().getY());
                    number.accept(prefix + "z", home.pos().getZ());
                }
            }
        }
    }

    private static Direction direction(int n) {
        return n > 0 && n <= 6 ? TransportNode.SIDES[n - 1] : null;
    }

    static void read(
            TransportNode node,
            boolean client,
            ToIntFunction<String> number,
            Function<String, ItemStack> stack) {
        if (node.transit == null) return;
        var settings = node.settings;
        settings.color = PipeSettings.checkedColor(number.applyAsInt("pipe_color"));
        if (!client) {
            settings.modes = node.spec.diversion() ? number.applyAsInt("diversion") & 4095 : 0;
            node.transit.turn = number.applyAsInt("turn");
            if (settings.samples != null) {
                settings.strict = number.applyAsInt("strict") != 0;
                for (int i = 0; i < PipeSettings.ROWS; i++) {
                    settings.channels[i] =
                            PipeSettings.checkedColor(number.applyAsInt("channel_" + i));
                    settings.samples.setItem(i, stack.apply("sample_" + i));
                }
            }
        }
        node.transit.items.clear();
        node.transit.visuals.clear();
        int count = Math.min(ItemTransit.LIMIT, number.applyAsInt("parcel_count"));
        for (int i = 0; i < count; i++) {
            String prefix = "parcel_" + i + "_";
            var item = i == 0 ? node.cargo : stack.apply(prefix + "item");
            if (item.isEmpty()) continue;
            var from = direction(number.applyAsInt(prefix + "from"));
            if (client) {
                int age = number.applyAsInt(prefix + "age");
                long now = node.getLevel() == null ? 0 : node.getLevel().getGameTime();
                node.transit.visuals.add(
                        new ItemTransit.Visual(
                                item,
                                from,
                                direction(number.applyAsInt(prefix + "to")),
                                now - age));
                if (i == 0) node.clientCargoStartTick = now - age;
            } else {
                var face = direction(number.applyAsInt(prefix + "home"));
                var home =
                        face == null
                                ? null
                                : new ItemPipeRouter.Port(
                                        new BlockPos(
                                                number.applyAsInt(prefix + "x"),
                                                number.applyAsInt(prefix + "y"),
                                                number.applyAsInt(prefix + "z")),
                                        face);
                int color = PipeSettings.checkedColor(number.applyAsInt(prefix + "color"));
                // Do not trust a saved route after a chunk reload. Revalidate before sending.
                node.transit.items.add(
                        new ItemTransit.Parcel(
                                item,
                                home,
                                color,
                                null,
                                0,
                                from,
                                Long.MIN_VALUE,
                                0,
                                ++node.cargoSeq));
            }
        }
    }
}
