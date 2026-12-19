package com.machinera.mhera.power;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.GameData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Forge capability attachment contracts for {@link NativeItems#attach(AttachCapabilitiesEvent)}.
 *
 * <p>Guards against recursive capability gathering when third-party items (such as CustomNPCs'
 * {@code ItemScripted}) query item capabilities from inside {@link ItemStack#getMaxStackSize()}.
 */
class NativeItemsAttachContractTest {
    private static final ResourceLocation FE_CAP_KEY =
            ResourceLocation.fromNamespaceAndPath("mhera", "fe");

    private static ReentrantMaxStackItem reentrantItem;
    private static Item plainUnstackableItem;
    private static Item stackableAdaptedItem;
    private static DirectEuItem directEuItem;
    private static Item mheraDummyItem;

    @BeforeAll
    static void bootstrapItems() {
        SharedConstants.tryDetectVersion();
        try {
            Bootstrap.bootStrap();
        } catch (ExceptionInInitializerError ignored) {
            // NetworkHooks.init() needs ModLauncher; registries are already initialized before it.
        }
        GameData.unfreezeData();

        reentrantItem =
                register("mhera_native_test", "reentrant_scripted", new ReentrantMaxStackItem());
        plainUnstackableItem =
                register(
                        "mhera_native_test",
                        "plain_unstackable",
                        new Item(new Item.Properties().stacksTo(1)));
        stackableAdaptedItem =
                register(
                        "mhera_native_test",
                        "stackable_adapted",
                        new Item(new Item.Properties().stacksTo(16)));
        directEuItem = register("mhera_native_test", "direct_eu", new DirectEuItem());
        mheraDummyItem =
                register(
                        "mhera",
                        "native_items_attach_test_dummy",
                        new Item(new Item.Properties().stacksTo(64)));
    }

    private static <T extends Item> T register(String namespace, String path, T item) {
        var id = ResourceLocation.fromNamespaceAndPath(namespace, path);
        if (!ForgeRegistries.ITEMS.containsKey(id)) {
            ForgeRegistries.ITEMS.register(id, item);
        }
        @SuppressWarnings("unchecked")
        T registered = (T) ForgeRegistries.ITEMS.getValue(id);
        return registered;
    }

    @Test
    void attachDoesNotInvokeGetMaxStackSizeOrRecurseIntoCapabilityGathering() {
        reentrantItem.maxStackCalls.set(0);
        var stack = new ItemStack(reentrantItem);
        var event = new AttachCapabilitiesEvent<>(ItemStack.class, stack);

        assertDoesNotThrow(() -> NativeItems.attach(event));
        assertFalse(event.getCapabilities().containsKey(FE_CAP_KEY));
        assertEquals(
                0,
                reentrantItem.maxStackCalls.get(),
                "NativeItems.attach must not call ItemStack#getMaxStackSize() during capability"
                        + " gathering");
    }

    @Test
    void attachSelectsMheraEuItemsArmorAndMountedStacksWithoutTouchingUnrelatedItems() {
        // Mhera namespace items, direct EuItems, armor items, and stacks with mounted jetpack NBT
        // must all receive the portable FE capability provider.
        assertTrue(attaches(new ItemStack(mheraDummyItem)));
        assertTrue(attaches(new ItemStack(directEuItem)));
        assertTrue(attaches(new ItemStack(Items.IRON_CHESTPLATE)));

        var mountedOrdinary = new ItemStack(plainUnstackableItem);
        mountedOrdinary.getOrCreateTag().putLong("mhera_mounted_jetpack_fe", 1000L);
        assertTrue(attaches(mountedOrdinary));

        // Unrelated items (both stackable and unstackable) must be skipped.
        assertFalse(attaches(ItemStack.EMPTY));
        assertFalse(attaches(new ItemStack(Items.STONE)));
        assertFalse(attaches(new ItemStack(plainUnstackableItem)));
        assertFalse(attaches(new ItemStack(stackableAdaptedItem)));

        // Soft-linked EuItems.registerAdapter(...) items must also be attached even if stackable.
        EuItems.registerAdapter(stackableAdaptedItem, new DummyEuAdapter());
        try {
            assertTrue(attaches(new ItemStack(stackableAdaptedItem)));
        } finally {
            EuItems.unregisterAdapter(stackableAdaptedItem);
        }
    }

    private static boolean attaches(ItemStack stack) {
        var event = new AttachCapabilitiesEvent<>(ItemStack.class, stack);
        NativeItems.attach(event);
        return event.getCapabilities().containsKey(FE_CAP_KEY);
    }

    private static final class ReentrantMaxStackItem extends Item {
        final AtomicInteger maxStackCalls = new AtomicInteger();

        ReentrantMaxStackItem() {
            super(new Item.Properties().stacksTo(1));
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            maxStackCalls.incrementAndGet();
            // Simulates CustomNPCs ItemScripted#getMaxStackSize querying a capability on the same
            // stack during doGatherCapabilities, which re-fires AttachCapabilitiesEvent<ItemStack>.
            NativeItems.attach(new AttachCapabilitiesEvent<>(ItemStack.class, stack));
            return 1;
        }
    }

    private static final class DummyEuAdapter implements EuItem {
        @Override
        public double getStoredEu(ItemStack stack) {
            return 0;
        }

        @Override
        public void setStoredEu(ItemStack stack, double eu) {}

        @Override
        public double getMaxEu(ItemStack stack) {
            return 10_000;
        }

        @Override
        public double getTransferLimit(ItemStack stack) {
            return 128;
        }

        @Override
        public int getEuTier(ItemStack stack) {
            return 1;
        }
    }

    private static final class DirectEuItem extends Item implements EuItem {
        DirectEuItem() {
            super(new Item.Properties().stacksTo(1));
        }

        @Override
        public double getStoredEu(ItemStack stack) {
            return 0;
        }

        @Override
        public void setStoredEu(ItemStack stack, double eu) {}

        @Override
        public double getMaxEu(ItemStack stack) {
            return 10_000;
        }

        @Override
        public double getTransferLimit(ItemStack stack) {
            return 128;
        }

        @Override
        public int getEuTier(ItemStack stack) {
            return 1;
        }
    }
}
