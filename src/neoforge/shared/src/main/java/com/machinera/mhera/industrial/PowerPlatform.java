package com.machinera.mhera.industrial;

import com.machinera.mhera.platform.ConfigFacade;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the electrical generating devices and the parts fitted by players. */
public final class PowerPlatform {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("mhera");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("mhera");
    private static final DeferredRegister<BlockEntityType<?>> TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "mhera");
    private static final DeferredRegister<DataComponentType<?>> DATA =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, "mhera");
    private static final java.util.function.Supplier<DataComponentType<Integer>> USE =
            DATA.register(
                    "reactor_use",
                    () ->
                            DataComponentType.<Integer>builder()
                                    .persistent(Codec.intRange(0, Integer.MAX_VALUE))
                                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                                    .build());
    private static final List<DeferredBlock<PowerBlock>> DEVICES = new ArrayList<>();
    private static final java.util.function.Supplier<BlockEntityType<PowerNode>> TYPE =
            TYPES.register(
                    "power_device",
                    () ->
                            PowerNative.type(
                                    DEVICES.stream()
                                            .map(DeferredBlock::get)
                                            .toArray(Block[]::new)));

    private static final java.util.function.Supplier<DataComponentType<String>> LINK =
            DATA.register(
                    "frequency_link",
                    () ->
                            DataComponentType.<String>builder()
                                    .persistent(Codec.STRING)
                                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                                    .build());

    private PowerPlatform() {}

    static boolean handFluid(PowerNode node, Player player, InteractionHand hand) {
        return PowerNative.handFluid(node, player, hand);
    }

    static boolean tradeCapability(
            ServerLevel level,
            BlockPos pos,
            net.minecraft.core.Direction face,
            ItemStack price,
            ItemStack goods) {
        return PowerNative.tradeCapability(level, pos, face, price, goods);
    }

    /** Installs the physical blocks and item types for this game version. */
    public static void install(IEventBus bus, ConfigFacade config) {
        PowerSettings.config = config;
        for (var kind : PowerKind.values()) {
            var block =
                    BLOCKS.registerBlock(
                            kind.path,
                            p ->
                                    new PowerBlock(
                                            p.strength(2, 10)
                                                    .sound(SoundType.METAL)
                                                    .requiresCorrectToolForDrops(),
                                            kind));
            DEVICES.add(block);
            ITEMS.registerSimpleBlockItem(block);
        }
        for (String path : PowerKind.PARTS)
            ITEMS.registerItem(path, p -> new Item(path.equals("rtg_pellet") ? p.stacksTo(1) : p));
        ITEMS.registerItem("debug_item", DebugItem::new);
        PowerMenus.install(bus);
        ChargeTypes.install(bus);
        DATA.register(bus);
        PowerNative.automation(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
    }

    static boolean acceptsCharge(ItemStack stack, int tier) {
        return com.machinera.mhera.power.FeItems.canCharge(stack);
    }

    static boolean canDischarge(ItemStack stack, int tier) {
        return com.machinera.mhera.power.FeItems.canDischarge(stack);
    }

    static double discharge(ItemStack stack, double room, double capacity, int tier) {
        return com.machinera.mhera.power.EuItems.isElectric(stack)
                ? com.machinera.mhera.power.EuItems.discharge(stack, room, capacity, tier)
                : com.machinera.mhera.power.FeItems.discharge(stack, (long) room);
    }

    static double storedEnergy(ItemStack stack) {
        return com.machinera.mhera.power.FeItems.stored(stack);
    }

    static double equipmentCapacity(ItemStack stack) {
        return com.machinera.mhera.power.FeItems.capacity(stack);
    }

    static int powerSlotLimit(ItemStack stack) {
        return com.machinera.mhera.gameplay.PortableGear.powerSlotLimit(stack);
    }

    static double charge(ItemStack stack, double energy, int tier) {
        return com.machinera.mhera.power.FeItems.charge(stack, (long) energy);
    }

    static String blockId(net.minecraft.world.level.block.state.BlockState state) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .getKey(state.getBlock())
                .toString();
    }

    static String dimension(ServerLevel level) {
        return com.machinera.mhera.platform.NeoForgeVersion.dimension(level);
    }

    static String link(ItemStack stack) {
        return stack.getOrDefault(LINK.get(), "");
    }

    static void link(ItemStack stack, String save) {
        if (save.isEmpty()) stack.remove(LINK.get());
        else stack.set(LINK.get(), save);
    }

    static boolean vehicle(net.minecraft.world.entity.Entity entity) {
        var key =
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(
                        entity.getType());
        String path = key == null ? "" : key.getPath();
        return path.contains("minecart") || path.endsWith("boat") || path.endsWith("raft");
    }

    static boolean shock(
            ServerLevel level, net.minecraft.world.entity.LivingEntity victim, int damage) {
        return PowerNative.shock(level, victim, damage);
    }

    static String path(ItemStack stack) {
        String id = WorkshopPlatform.itemId(stack);
        return id.startsWith("mhera:") ? id.substring("mhera:".length()) : "";
    }

    static ItemStack item(String path) {
        return WorkshopPlatform.stack(path.indexOf(':') >= 0 ? path : "mhera:" + path, 1);
    }

    /**
     * Returns the persisted nuclear reactor wear/use counter for {@code stack}, or {@code 0} when
     * empty or unworn. External reactor components registered via {@link
     * com.machinera.mhera.reactor.ReactorComponentRegistry} can read this value to render
     * durability bars and wear tooltips across all supported loaders.
     */
    public static int reactorUse(ItemStack stack) {
        return stack == null || stack.isEmpty() ? 0 : use(stack);
    }

    static int use(ItemStack stack) {
        return stack.getOrDefault(USE.get(), 0);
    }

    static void setUse(ItemStack stack, int value) {
        stack.set(USE.get(), value);
    }

    static BlockEntityType<PowerNode> type() {
        return TYPE.get();
    }

    static void meltdown(ServerLevel level, BlockPos pos, float power) {
        float limit = PowerSettings.explosionLimit();
        if (limit <= 0) return;
        level.removeBlock(pos, false);
        level.explode(
                null,
                pos.getX() + 0.5,
                pos.getY() + 0.5,
                pos.getZ() + 0.5,
                Math.min(power, limit),
                Level.ExplosionInteraction.BLOCK);
    }
}
