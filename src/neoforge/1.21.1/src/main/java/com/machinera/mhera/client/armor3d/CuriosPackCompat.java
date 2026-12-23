package com.machinera.mhera.client.armor3d;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;

/**
 * 零硬依賴 Curios 背部飾品欄讀取器： 僅在遊戲有安裝 Curios 時透過快取反射讀取 back 槽位並尊重玩家的「隱藏飾品」開關； 若未安裝 Curios
 * 則完全靜默跳過，不造成任何依賴或崩潰。
 */
public final class CuriosPackCompat {
    private static boolean initialized = false;
    private static boolean available = false;

    private static Method getCuriosInventoryMethod;
    private static Method getStacksHandlerMethod;
    private static Method getStacksMethod;
    private static Method getRendersMethod;
    private static Method getSlotsMethod;
    private static Method getStackInSlotMethod;

    private CuriosPackCompat() {}

    private static void ensureInit() {
        if (initialized) {
            return;
        }
        initialized = true;
        if (!ModList.get().isLoaded("curios")) {
            return;
        }
        try {
            Class<?> curiosApi = Class.forName("top.theillusivec4.curios.api.CuriosApi");
            Class<?> itemHandler =
                    Class.forName(
                            "top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
            Class<?> stacksHandler =
                    Class.forName(
                            "top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler");
            Class<?> dynamicHandler =
                    Class.forName(
                            "top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler");

            getCuriosInventoryMethod =
                    curiosApi.getMethod("getCuriosInventory", LivingEntity.class);
            getStacksHandlerMethod = itemHandler.getMethod("getStacksHandler", String.class);
            getStacksMethod = stacksHandler.getMethod("getStacks");
            getRendersMethod = stacksHandler.getMethod("getRenders");
            getSlotsMethod = dynamicHandler.getMethod("getSlots");
            getStackInSlotMethod = dynamicHandler.getMethod("getStackInSlot", int.class);
            available = true;
        } catch (Throwable ignored) {
            available = false;
        }
    }

    public static ItemStack findVisibleBackPack(
            LivingEntity entity, Predicate<ItemStack> predicate) {
        ensureInit();
        if (!available || entity == null) {
            return ItemStack.EMPTY;
        }
        try {
            Object invOptObj = getCuriosInventoryMethod.invoke(null, entity);
            if (!(invOptObj instanceof Optional<?> invOpt) || invOpt.isEmpty()) {
                return ItemStack.EMPTY;
            }
            Object handler = invOpt.get();
            Object stacksOptObj = getStacksHandlerMethod.invoke(handler, "back");
            if (!(stacksOptObj instanceof Optional<?> stacksOpt) || stacksOpt.isEmpty()) {
                return ItemStack.EMPTY;
            }
            Object stacksHandler = stacksOpt.get();
            Object dynamicStacks = getStacksMethod.invoke(stacksHandler);
            Object rendersObj = getRendersMethod.invoke(stacksHandler);
            List<?> renders = rendersObj instanceof List<?> list ? list : null;

            int slots = (int) getSlotsMethod.invoke(dynamicStacks);
            for (int i = 0; i < slots; i++) {
                if (renders != null && i < renders.size() && Boolean.FALSE.equals(renders.get(i))) {
                    continue;
                }
                Object stackObj = getStackInSlotMethod.invoke(dynamicStacks, i);
                if (stackObj instanceof ItemStack stack
                        && !stack.isEmpty()
                        && predicate.test(stack)) {
                    return stack;
                }
            }
        } catch (Throwable ignored) {
            // Silently ignore any Curios API mismatch
        }
        return ItemStack.EMPTY;
    }

    public static boolean hasVisibleElytra(LivingEntity entity) {
        return !findVisibleBackPack(
                        entity, stack -> stack.is(Items.ELYTRA) || stack.canElytraFly(entity))
                .isEmpty();
    }
}
