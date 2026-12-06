package com.machinera.mhera.world;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.content.ProcessingUpgrades;
import com.machinera.mhera.content.UpgradeIds;
import com.machinera.mhera.energy.graph.PacketBudget;
import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Selected-face machine upgrade transfers through the authoritative native inventory APIs. */
public final class MachineAutomation {
    private MachineAutomation() {}

    /**
     * Resolves the processing parameters from the actual upgrade stacks installed by the player.
     */
    public static ProcessingUpgrades installed(List<ItemStack> stacks) {
        return ProcessingUpgrades.count(
                id ->
                        stacks.stream()
                                .filter(stack -> id.equals(WorldNative.itemId(stack)))
                                .mapToInt(ItemStack::getCount)
                                .sum());
    }

    /**
     * Whether a machine with basic item processing can accept this upgrade in its own inventory.
     */
    public static boolean isProcessingUpgrade(ItemStack stack) {
        return ProcessingUpgrades.accepts(WorldNative.itemId(stack));
    }

    /** Qualified item ID of a native installed stack. */
    public static String id(ItemStack stack) {
        return WorldNative.itemId(stack);
    }

    /**
     * Nominal EU packet voltage for an energy tier (tier 1 = 32, tier 2 = 128, tier 3 = 512...).
     */
    public static int tierVoltage(int tier) {
        double packet = PacketBudget.packetSize(Math.max(1, tier));
        return packet >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) Math.round(packet);
    }

    /** Counts total items matching {@code upgradeId} across {@code installed}. */
    public static int countUpgrade(List<ItemStack> installed, String upgradeId) {
        if (installed == null || installed.isEmpty() || upgradeId == null || upgradeId.isEmpty()) {
            return 0;
        }
        String normalized = upgradeId.contains(":") ? upgradeId : "mhera:" + upgradeId;
        int sum = 0;
        for (var stack : installed) {
            if (stack != null && !stack.isEmpty() && normalized.equals(WorldNative.itemId(stack))) {
                sum += stack.getCount();
            }
        }
        return sum;
    }

    /** Whether at least one upgrade matching {@code upgradeId} is present in {@code installed}. */
    public static boolean hasUpgrade(List<ItemStack> installed, String upgradeId) {
        return countUpgrade(installed, upgradeId) > 0;
    }

    /**
     * Evaluates the effective redstone signal at {@code pos}, inverting it when {@code
     * mhera:redstone_inverter_upgrade} is present in {@code installed}.
     */
    public static boolean isRedstoneSuppressed(
            ServerLevel level, BlockPos pos, List<ItemStack> installed) {
        if (level == null || pos == null) {
            return false;
        }
        boolean signal = level.hasNeighborSignal(pos);
        return hasUpgrade(installed, UpgradeIds.REDSTONE_INVERTER) ? !signal : signal;
    }

    /** Executes the item upgrades in slot order after the hosted process has worked. */
    public static boolean transfer(
            ServerLevel level,
            BlockPos position,
            Container inventory,
            int inputSlot,
            int outputSlot,
            List<ItemStack> installed,
            Predicate<ItemStack> validInput) {
        var machine = level.getBlockEntity(position);
        if (machine == null) return false;
        boolean changed = false;
        for (var stack : installed) {
            var type = WorldNative.itemId(stack);
            boolean eject =
                    type.equals(UpgradeIds.EJECTOR) || type.equals(UpgradeIds.ADVANCED_EJECTOR);
            boolean pull =
                    type.equals(UpgradeIds.PULLING) || type.equals(UpgradeIds.ADVANCED_PULLING);
            if (!eject && !pull) continue;
            var settings = settings(stack);
            int limit = ProcessingUpgrades.transferLimit(stack.getCount());
            for (var face : settings.faces()) {
                if (!MachineAccess.allowsUpgrade(machine, face, eject, false)) continue;
                var neighbor = position.relative(face);
                if (!level.hasChunkAt(neighbor)) continue;
                if (eject) {
                    changed |=
                            eject(
                                    level,
                                    neighbor,
                                    face.getOpposite(),
                                    inventory,
                                    outputSlot,
                                    settings,
                                    limit);
                } else {
                    changed |=
                            pull(
                                    level,
                                    neighbor,
                                    face.getOpposite(),
                                    inventory,
                                    inputSlot,
                                    settings,
                                    limit,
                                    validInput);
                }
            }
        }
        return changed;
    }

    /**
     * Multi-slot variant of {@link #transfer} executing installed ejector and pulling upgrades
     * across multiple input/output slots.
     */
    public static boolean transfer(
            ServerLevel level,
            BlockPos position,
            Container inventory,
            int[] inputSlots,
            int[] outputSlots,
            List<ItemStack> installed,
            BiPredicate<Integer, ItemStack> validInput) {
        if (level == null || position == null || inventory == null || installed == null) {
            return false;
        }
        var machine = level.getBlockEntity(position);
        if (machine == null) return false;
        boolean changed = false;
        for (var stack : installed) {
            if (stack == null || stack.isEmpty()) continue;
            var type = WorldNative.itemId(stack);
            boolean eject =
                    type.equals(UpgradeIds.EJECTOR) || type.equals(UpgradeIds.ADVANCED_EJECTOR);
            boolean pull =
                    type.equals(UpgradeIds.PULLING) || type.equals(UpgradeIds.ADVANCED_PULLING);
            if (!eject && !pull) continue;
            var settings = settings(stack);
            int limit = ProcessingUpgrades.transferLimit(stack.getCount());
            for (var face : settings.faces()) {
                if (!MachineAccess.allowsUpgrade(machine, face, eject, false)) continue;
                var neighbor = position.relative(face);
                if (!level.hasChunkAt(neighbor)) continue;
                if (eject && outputSlots != null) {
                    for (int slot : outputSlots) {
                        if (eject(
                                level,
                                neighbor,
                                face.getOpposite(),
                                inventory,
                                slot,
                                settings,
                                limit)) {
                            changed = true;
                            break;
                        }
                    }
                } else if (pull && inputSlots != null) {
                    for (int slot : inputSlots) {
                        Predicate<ItemStack> slotFilter =
                                candidate -> validInput == null || validInput.test(slot, candidate);
                        if (pull(
                                level,
                                neighbor,
                                face.getOpposite(),
                                inventory,
                                slot,
                                settings,
                                limit,
                                slotFilter)) {
                            changed = true;
                            break;
                        }
                    }
                }
            }
        }
        return changed;
    }

    /** Fluid transfer rate in mB/t for a stack of fluid ejector or fluid pulling upgrades. */
    public static int fluidTransferRate(int upgradeCount) {
        return upgradeCount <= 0
                ? 0
                : Math.min(1000, 100 * ProcessingUpgrades.transferLimit(upgradeCount));
    }

    /** Result of a world fluid extraction query via {@link #pullFluid}. */
    public record FluidTransfer(String fluidId, int amount) {
        public static final FluidTransfer EMPTY = new FluidTransfer("", 0);
    }

    /** Callback interface for executing fluid ejector and pulling upgrades on a machine. */
    public interface FluidTransferTarget {
        /**
         * Attempts to push up to {@code maxMb} of fluid from this machine out of {@code
         * machineFace} into {@code neighborPos} through {@code neighborFace}.
         *
         * @return millibuckets transferred
         */
        default int pushFluid(
                ServerLevel level,
                Direction machineFace,
                BlockPos neighborPos,
                Direction neighborFace,
                int maxMb) {
            return 0;
        }

        /**
         * Attempts to pull up to {@code maxMb} of fluid into this machine through {@code
         * machineFace} from {@code neighborPos} via {@code neighborFace}.
         *
         * @return millibuckets transferred
         */
        default int pullFluid(
                ServerLevel level,
                Direction machineFace,
                BlockPos neighborPos,
                Direction neighborFace,
                int maxMb) {
            return 0;
        }
    }

    /** Executes installed fluid ejector and fluid pulling upgrades respecting face access rules. */
    public static boolean transferFluids(
            ServerLevel level,
            BlockPos position,
            List<ItemStack> installed,
            FluidTransferTarget target) {
        if (level == null || position == null || installed == null || target == null) {
            return false;
        }
        var machine = level.getBlockEntity(position);
        if (machine == null) return false;
        boolean changed = false;
        for (var upgrade : installed) {
            if (upgrade == null || upgrade.isEmpty()) continue;
            var type = WorldNative.itemId(upgrade);
            boolean eject = type.equals(UpgradeIds.FLUID_EJECTOR);
            boolean pull = type.equals(UpgradeIds.FLUID_PULLING);
            if (!eject && !pull) continue;
            int rate = fluidTransferRate(upgrade.getCount());
            if (rate <= 0) continue;
            for (var face : faces(upgrade)) {
                if (!MachineAccess.allowsUpgrade(machine, face, eject, true)) continue;
                var neighbor = position.relative(face);
                if (!level.hasChunkAt(neighbor)) continue;
                int moved =
                        eject
                                ? target.pushFluid(level, face, neighbor, face.getOpposite(), rate)
                                : target.pullFluid(level, face, neighbor, face.getOpposite(), rate);
                if (moved > 0) {
                    changed = true;
                }
            }
        }
        return changed;
    }

    /** Pushes up to {@code amount} mB of {@code fluidId} into the neighbor at {@code target}. */
    public static int pushFluid(
            ServerLevel level, BlockPos target, Direction face, String fluidId, int amount) {
        if (level == null || target == null || face == null || fluidId == null || amount <= 0) {
            return 0;
        }
        return WorkshopPlatform.pushFluid(level, target, face, fluidId, amount);
    }

    /**
     * Pulls up to {@code amount} mB of fluid (matching {@code expectedFluidId}, or any fluid if
     * empty) from the neighbor at {@code from} through {@code face}.
     */
    public static FluidTransfer pullFluid(
            ServerLevel level,
            BlockPos from,
            Direction face,
            String expectedFluidId,
            int amount,
            boolean simulate) {
        if (level == null || from == null || face == null || amount <= 0) {
            return FluidTransfer.EMPTY;
        }
        return WorkshopPlatform.pullFluidTransfer(
                level,
                from,
                face,
                expectedFluidId == null ? "" : expectedFluidId,
                amount,
                simulate);
    }

    private static boolean eject(
            ServerLevel level,
            BlockPos target,
            Direction face,
            Container inventory,
            int outputSlot,
            Settings settings,
            int limit) {
        if (outputSlot < 0) return false;
        var stack = inventory.getItem(outputSlot);
        if (stack.isEmpty() || !settings.matches(stack)) return false;
        var offered = stack.copy();
        offered.setCount(Math.min(stack.getCount(), limit));
        int moved = WorldItemAccess.push(level, target, face, offered);
        if (moved <= 0) return false;
        inventory.removeItem(outputSlot, moved);
        return true;
    }

    private static boolean pull(
            ServerLevel level,
            BlockPos from,
            Direction face,
            Container inventory,
            int inputSlot,
            Settings settings,
            int limit,
            Predicate<ItemStack> validInput) {
        if (inputSlot < 0) return false;
        var existing = inventory.getItem(inputSlot);
        int space = inventory.getMaxStackSize() - existing.getCount();
        if (!existing.isEmpty())
            space = Math.min(space, existing.getMaxStackSize() - existing.getCount());
        if (space <= 0) return false;
        Predicate<ItemStack> allowed =
                stack ->
                        (existing.isEmpty() || WorldNative.sameStack(stack, existing))
                                && settings.matches(stack)
                                && validInput.test(stack);
        var moved =
                WorldItemAccess.pullMatching(level, from, face, Math.min(space, limit), allowed);
        if (moved.isEmpty()) return false;
        if (!allowed.test(moved)) {
            int returned = WorldItemAccess.push(level, from, face, moved);
            moved.shrink(returned);
            if (!moved.isEmpty()) Block.popResource(level, from, moved);
            return false;
        }
        if (existing.isEmpty()) inventory.setItem(inputSlot, moved);
        else {
            existing.grow(moved.getCount());
            inventory.setChanged();
        }
        return true;
    }

    static boolean selectSide(Level level, Player player, ItemStack upgrade, Direction face) {
        if (!player.isShiftKeyDown() || !isRouted(WorldNative.itemId(upgrade))) return false;
        if (level instanceof ServerLevel) {
            var current = settings(upgrade);
            Direction side = current.side == face ? null : face;
            save(
                    upgrade,
                    new Settings(
                            side, current.filters, current.denied, current.meta, current.energy));
            WorldNative.reply(
                    player,
                    Component.translatable(
                            "mhera.upgrades.route",
                            Component.translatable(
                                    side == null
                                            ? "mhera.upgrades.all_faces"
                                            : "mhera.upgrades.face." + side.getName())));
        }
        return true;
    }

    static boolean filter(Level level, Player player, ItemStack upgrade, ItemStack sample) {
        String path = WorldNative.itemId(upgrade);
        if (!(path.equals("mhera:advanced_ejector_upgrade")
                || path.equals("mhera:advanced_pulling_upgrade"))) return false;
        if (sample.isEmpty() && !player.isShiftKeyDown()) {
            if (level instanceof ServerLevel) {
                var hand =
                        player.getMainHandItem() == upgrade
                                ? net.minecraft.world.InteractionHand.MAIN_HAND
                                : net.minecraft.world.InteractionHand.OFF_HAND;
                UpgradeMenu.open(player, hand);
            }
            return true;
        }
        if (level instanceof ServerLevel) {
            var current = settings(upgrade);
            var filters = new Sample[9];
            if (!sample.isEmpty()) filters[0] = Sample.of(sample);
            boolean denied = !sample.isEmpty() && player.isShiftKeyDown();
            save(
                    upgrade,
                    new Settings(current.side, filters, denied, current.meta, current.energy));
            WorldNative.reply(
                    player,
                    sample.isEmpty()
                            ? Component.translatable("mhera.upgrades.filter_clear")
                            : Component.translatable(
                                    denied
                                            ? "mhera.upgrades.filter_exclude"
                                            : "mhera.upgrades.filter_include",
                                    sample.getHoverName()));
        }
        return true;
    }

    private static boolean isRouted(String path) {
        return switch (path) {
            case "mhera:ejector_upgrade",
                    "mhera:advanced_ejector_upgrade",
                    "mhera:pulling_upgrade",
                    "mhera:advanced_pulling_upgrade",
                    "mhera:fluid_ejector_upgrade",
                    "mhera:fluid_pulling_upgrade" ->
                    true;
            default -> false;
        };
    }

    /** Configured transfer faces, or all faces when the player has selected no particular side. */
    public static List<Direction> faces(ItemStack upgrade) {
        return settings(upgrade).faces();
    }

    /** Whether an ejector or pulling upgrade's configured filter allows this candidate stack. */
    public static boolean matchesFilter(ItemStack upgrade, ItemStack candidate) {
        return candidate != null && !candidate.isEmpty() && settings(upgrade).matches(candidate);
    }

    /** Pushes an item stack into the neighbor inventory at {@code target} through {@code face}. */
    public static int pushItem(
            ServerLevel level, BlockPos target, Direction face, ItemStack offer) {
        return WorldItemAccess.push(level, target, face, offer);
    }

    /**
     * Pulls up to {@code maxCount} items from the neighbor inventory at {@code from} via {@code
     * face}.
     */
    public static ItemStack pullItem(
            ServerLevel level, BlockPos from, Direction face, int maxCount) {
        if (level == null || from == null || face == null || maxCount <= 0) {
            return ItemStack.EMPTY;
        }
        return WorldItemAccess.pull(level, from, face, maxCount);
    }

    /**
     * Pulls up to {@code maxCount} items matching {@code filter} from the neighbor inventory at
     * {@code from} via {@code face}.
     */
    public static ItemStack pullItem(
            ServerLevel level,
            BlockPos from,
            Direction face,
            int maxCount,
            Predicate<ItemStack> filter) {
        if (level == null || from == null || face == null || maxCount <= 0) {
            return ItemStack.EMPTY;
        }
        return filter == null
                ? WorldItemAccess.pull(level, from, face, maxCount)
                : WorldItemAccess.pullMatching(level, from, face, maxCount, filter);
    }

    static Settings settings(ItemStack stack) {
        String raw = WorldNative.upgradeConfig(stack);
        String[] data = raw.split(",", -1);
        Direction side = null;
        if (data.length == 3) {
            for (Direction direction : Direction.values())
                if (direction.getName().equals(data[0])) side = direction;
            var filters = new Sample[9];
            if (!data[1].isEmpty()) filters[0] = new Sample(data[1], 0, 0);
            return new Settings(side, filters, Boolean.parseBoolean(data[2]), false, false);
        }
        String[] parts = raw.split(";", -1);
        if (parts.length != 6 || !parts[0].equals("v2"))
            return new Settings(null, new Sample[9], false, false, false);
        for (Direction direction : Direction.values())
            if (direction.getName().equals(parts[1])) side = direction;
        var filters = new Sample[9];
        String[] samples = parts[5].split("\\|", -1);
        for (int i = 0; i < Math.min(9, samples.length); i++) {
            String[] fields = samples[i].split("~", -1);
            if (fields.length != 3 || fields[0].isEmpty()) continue;
            try {
                filters[i] =
                        new Sample(
                                fields[0],
                                Integer.parseInt(fields[1]),
                                Double.parseDouble(fields[2]));
            } catch (NumberFormatException ignored) {
            }
        }
        return new Settings(
                side,
                filters,
                Boolean.parseBoolean(parts[2]),
                Boolean.parseBoolean(parts[3]),
                Boolean.parseBoolean(parts[4]));
    }

    static void save(ItemStack stack, Settings settings) {
        var samples = new java.util.ArrayList<String>(9);
        for (Sample filter : settings.filters)
            samples.add(
                    filter == null ? "" : filter.id + "~" + filter.damage + "~" + filter.energy);
        WorldNative.setUpgradeConfig(
                stack,
                String.join(
                        ";",
                        "v2",
                        settings.side == null ? "" : settings.side.getName(),
                        Boolean.toString(settings.denied),
                        Boolean.toString(settings.meta),
                        Boolean.toString(settings.energy),
                        String.join("|", samples)));
    }

    static String tagSpec(ItemStack stack) {
        return stack == null || stack.isEmpty()
                ? null
                : parseTagSpec(WorldNative.customName(stack));
    }

    static String parseTagSpec(String raw) {
        if (raw == null) return null;
        String trimmed = raw.trim();
        String body;
        if (trimmed.startsWith("#")) {
            body = trimmed.substring(1).trim();
        } else if (trimmed.startsWith("Tag:")) {
            body = trimmed.substring(4).trim();
        } else {
            return null;
        }
        int colon = body.indexOf(':');
        if (colon <= 0 || colon >= body.length() - 1) return null;
        for (int i = 0; i < body.length(); i++) {
            char c = body.charAt(i);
            boolean valid =
                    (c >= 'a' && c <= 'z')
                            || (c >= '0' && c <= '9')
                            || c == '_'
                            || c == '-'
                            || c == '.'
                            || (i == colon && c == ':')
                            || (i > colon && c == '/');
            if (!valid) return null;
        }
        return body;
    }

    record Sample(String id, int damage, double energy) {
        static Sample of(ItemStack stack) {
            String tag = tagSpec(stack);
            if (tag != null) {
                return new Sample("#" + tag, 0, 0);
            }
            return new Sample(
                    WorldNative.itemId(stack), stack.getDamageValue(), WorldNative.stored(stack));
        }

        boolean matches(ItemStack stack, boolean meta, boolean charge) {
            String tag = parseTagSpec(id);
            if (tag != null) {
                return WorkshopPlatform.tagged(stack, tag);
            }
            return id.equals(WorldNative.itemId(stack))
                    && (!meta || damage == stack.getDamageValue())
                    && (!charge || Double.compare(energy, WorldNative.stored(stack)) == 0);
        }
    }

    record Settings(
            Direction side, Sample[] filters, boolean denied, boolean meta, boolean energy) {
        List<Direction> faces() {
            return side == null ? List.of(Direction.values()) : List.of(side);
        }

        boolean matches(ItemStack stack) {
            boolean configured = false, found = false;
            for (Sample sample : filters)
                if (sample != null) {
                    configured = true;
                    if (sample.matches(stack, meta, energy)) {
                        found = true;
                        break;
                    }
                }
            return !configured || denied != found;
        }
    }
}
