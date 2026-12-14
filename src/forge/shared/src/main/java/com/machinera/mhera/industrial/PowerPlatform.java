package com.machinera.mhera.industrial;

import com.machinera.mhera.forge.ForgeVersion;
import com.machinera.mhera.forge.content.ForgeContent;
import com.machinera.mhera.platform.ConfigFacade;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Registers the electrical generating devices and the parts fitted by players. */
public final class PowerPlatform {
    private static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, "mhera");
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, "mhera");
    private static final DeferredRegister<BlockEntityType<?>> TYPES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "mhera");
    private static final List<RegistryObject<PowerBlock>> DEVICES = new ArrayList<>();
    private static final RegistryObject<BlockEntityType<PowerNode>> TYPE =
            TYPES.register(
                    "power_device",
                    () ->
                            BlockEntityType.Builder.of(
                                            PowerNode::new,
                                            DEVICES.stream()
                                                    .map(RegistryObject::get)
                                                    .toArray(Block[]::new))
                                    .build(null));

    private PowerPlatform() {}

    static boolean handFluid(PowerNode node, Player player, InteractionHand hand) {
        return net.minecraftforge.fluids.FluidUtil.interactWithFluidHandler(
                player, hand, new LavaInlet(node));
    }

    static boolean tradeCapability(
            ServerLevel level,
            BlockPos pos,
            net.minecraft.core.Direction face,
            ItemStack price,
            ItemStack goods) {
        var entity = level.getBlockEntity(pos);
        if (entity == null || entity.isRemoved()) return false;
        var handler =
                entity.getCapability(
                                net.minecraftforge.common.capabilities.ForgeCapabilities
                                        .ITEM_HANDLER,
                                face)
                        .orElse(null);
        if (handler == null) return false;
        int slots = handler.getSlots();
        int[] takePlan = new int[slots];
        int owed = goods.getCount();
        for (int i = 0; i < slots && owed > 0; i++) {
            var current = handler.getStackInSlot(i);
            if (!current.isEmpty() && WorkshopPlatform.sameItem(current, goods)) {
                var taken = handler.extractItem(i, owed, true);
                if (!taken.isEmpty() && WorkshopPlatform.sameItem(taken, goods)) {
                    takePlan[i] = taken.getCount();
                    owed -= taken.getCount();
                }
            }
        }
        if (owed > 0) return false;
        var remainder = price.copy();
        for (int i = 0; i < slots && !remainder.isEmpty(); i++) {
            remainder = handler.insertItem(i, remainder, true);
        }
        if (!remainder.isEmpty()) return false;
        var extracted = new ArrayList<ItemStack>();
        for (int i = 0; i < slots; i++) {
            if (takePlan[i] > 0) {
                var got = handler.extractItem(i, takePlan[i], false);
                if (!got.isEmpty()) extracted.add(got);
            }
        }
        var payment = price.copy();
        for (int i = 0; i < slots && !payment.isEmpty(); i++) {
            payment = handler.insertItem(i, payment, false);
        }
        if (!payment.isEmpty()) {
            for (var rollback : extracted) {
                var left = rollback;
                for (int i = 0; i < slots && !left.isEmpty(); i++) {
                    left = handler.insertItem(i, left, false);
                }
                if (!left.isEmpty()) Block.popResource(level, pos, left);
            }
            return false;
        }
        return true;
    }

    /** Installs the physical blocks and item types for this game version. */
    public static void install(IEventBus bus, ConfigFacade config) {
        PowerSettings.config = config;
        for (var kind : PowerKind.values()) {
            var block =
                    BLOCKS.register(
                            kind.path,
                            () ->
                                    new PowerBlock(
                                            ForgeVersion.metalProperties()
                                                    .strength(2, 10)
                                                    .sound(SoundType.METAL)
                                                    .requiresCorrectToolForDrops(),
                                            kind));
            DEVICES.add(block);
            ITEMS.register(
                    kind.path,
                    () -> new BlockItem(block.get(), ForgeContent.itemProperties(kind.path)));
        }
        for (String path : PowerKind.PARTS)
            ITEMS.register(
                    path,
                    () ->
                            new Item(
                                    path.equals("rtg_pellet")
                                            ? ForgeContent.itemProperties(path).stacksTo(1)
                                            : ForgeContent.itemProperties(path)));
        ITEMS.register(
                "debug_item", () -> new DebugItem(ForgeContent.itemProperties("debug_item")));
        PowerMenus.install(bus);
        ChargeTypes.install(bus);
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist
                == net.minecraftforge.api.distmarker.Dist.CLIENT) ChargeTypes.installRenderer(bus);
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
        return com.machinera.mhera.forge.equipment.ForgeGear.powerSlotLimit(stack);
    }

    static double charge(ItemStack stack, double energy, int tier) {
        return com.machinera.mhera.power.FeItems.charge(stack, (long) energy);
    }

    static String blockId(net.minecraft.world.level.block.state.BlockState state) {
        return ForgeRegistries.BLOCKS.getKey(state.getBlock()).toString();
    }

    static String dimension(ServerLevel level) {
        return level.dimension().location().toString();
    }

    static String link(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getString("mhera_frequency_link") : "";
    }

    static void link(ItemStack stack, String value) {
        if (value.isEmpty()) stack.removeTagKey("mhera_frequency_link");
        else stack.getOrCreateTag().putString("mhera_frequency_link", value);
    }

    static boolean vehicle(net.minecraft.world.entity.Entity entity) {
        var key = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        String path = key == null ? "" : key.getPath();
        return path.contains("minecart") || path.endsWith("boat") || path.endsWith("raft");
    }

    static boolean shock(
            ServerLevel level, net.minecraft.world.entity.LivingEntity victim, int damage) {
        return victim.hurt(ForgeVersion.magicDamage(victim), damage);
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
        return stack.hasTag() ? stack.getTag().getInt("mhera_reactor_use") : 0;
    }

    static void setUse(ItemStack stack, int value) {
        stack.getOrCreateTag().putInt("mhera_reactor_use", value);
    }

    static BlockEntityType<PowerNode> type() {
        return TYPE.get();
    }

    static void meltdown(ServerLevel level, BlockPos pos, float power) {
        float limit = PowerSettings.explosionLimit();
        if (limit <= 0) return;
        level.removeBlock(pos, false);
        ForgeVersion.explodeBlock(
                level,
                null,
                pos.getX() + 0.5,
                pos.getY() + 0.5,
                pos.getZ() + 0.5,
                Math.min(power, limit));
    }
}
