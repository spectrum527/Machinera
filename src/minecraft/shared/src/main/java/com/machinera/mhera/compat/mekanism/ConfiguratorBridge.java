package com.machinera.mhera.compat.mekanism;

import com.machinera.mhera.access.MachineAccess.Channel;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;

/**
 * Optional Mekanism mode reader. The block event is the sole executor, so the native configurator
 * capability cannot perform a second click. Never loads an optional class by name.
 */
public final class ConfiguratorBridge {
    private ConfiguratorBridge() {}

    /** Supported operations. Unsupported modes remain under the original tool's control. */
    public enum Mode {
        ITEMS(Channel.ITEM),
        FLUIDS(Channel.FLUID),
        ENERGY(Channel.ENERGY),
        ROTATE(null),
        WRENCH(null),
        PASS(null);

        private final Channel channel;

        Mode(Channel channel) {
            this.channel = channel;
        }

        /** The channel for a configuration click, or null for other operations. */
        public Channel channel() {
            return channel;
        }
    }

    // 1.x accepts ItemStack. In 26.x the inherited generic method uses a more general
    // component-bearing instance. Two-argument radial-menu readers are not interchangeable.
    private static final ClassValue<Optional<Method>> READERS =
            new ClassValue<>() {
                @Override
                protected Optional<Method> computeValue(Class<?> item) {
                    if (!item.getName().equals("mekanism.common.item.ItemConfigurator"))
                        return Optional.empty();
                    for (Method method : item.getMethods()) {
                        if (method.getName().equals("getMode")
                                && !Modifier.isStatic(method.getModifiers())
                                && !method.isBridge()
                                && method.getParameterCount() == 1
                                && method.getParameterTypes()[0].isAssignableFrom(
                                        ItemStack.class)) {
                            return Optional.of(method);
                        }
                    }
                    return Optional.empty();
                }
            };

    /** Reads only an already registered configurator, with no ordinal dependencies. */
    public static Mode mode(ItemStack stack) {
        if (stack.isEmpty()) return Mode.PASS;
        try {
            var item = stack.getItem();
            var reader = READERS.get(item.getClass());
            if (reader.isPresent() && reader.get().invoke(item, stack) instanceof Enum<?> value) {
                return switch (value.name()) {
                    case "CONFIGURATE_ITEMS" -> Mode.ITEMS;
                    case "CONFIGURATE_FLUIDS" -> Mode.FLUIDS;
                    case "CONFIGURATE_ENERGY" -> Mode.ENERGY;
                    case "ROTATE" -> Mode.ROTATE;
                    case "WRENCH" -> Mode.WRENCH;
                    default -> Mode.PASS;
                };
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError incompatible) {
            // A mismatched optional version must not consume a click or open a wrench action.
        }
        return Mode.PASS;
    }
}
