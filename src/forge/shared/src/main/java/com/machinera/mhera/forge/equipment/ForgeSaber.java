package com.machinera.mhera.forge.equipment;

import com.machinera.mhera.audio.SaberAudio;
import com.machinera.mhera.content.PortableEquipment;
import com.machinera.mhera.equipment.QuantumSaber;
import com.machinera.mhera.equipment.SaberHalo;
import com.machinera.mhera.forge.ForgeVersion;
import java.util.UUID;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.ForgeRegistries;

/** Powered saber transitions, genuine melee modifiers on Forge 1.19.2. */
final class ForgeSaber {
    private static final String STATE = "mhera_saber_active";
    private static final AttributeModifier ACTIVE_DAMAGE =
            new AttributeModifier(
                    UUID.fromString("d04c28f9-6592-46fc-9f05-f225d6a63a1f"),
                    "Machinera nano saber damage",
                    20,
                    AttributeModifier.Operation.ADDITION);
    private static final AttributeModifier IDLE_DAMAGE =
            new AttributeModifier(
                    ACTIVE_DAMAGE.getId(),
                    "Machinera nano saber damage",
                    4,
                    AttributeModifier.Operation.ADDITION);
    private static final AttributeModifier SPEED =
            new AttributeModifier(
                    UUID.fromString("04306501-90e4-4a5b-8d6a-49cf7ef990df"),
                    "Machinera nano saber speed",
                    -3,
                    AttributeModifier.Operation.ADDITION);

    private ForgeSaber() {}

    static void install(IEventBus modBus, IEventBus gameBus) {
        gameBus.addListener(
                (ItemAttributeModifierEvent event) -> {
                    var item = event.getItemStack();
                    if (event.getSlotType() == EquipmentSlot.MAINHAND
                            && ForgeGear.type(item) == PortableEquipment.NANO_SABER) {
                        event.addModifier(
                                Attributes.ATTACK_DAMAGE,
                                poweredStrike(item) ? ACTIVE_DAMAGE : IDLE_DAMAGE);
                        event.addModifier(Attributes.ATTACK_SPEED, SPEED);
                    }
                });
        gameBus.addListener(
                (net.minecraftforge.event.entity.player.ItemTooltipEvent event) ->
                        QuantumSaber.tooltip(event.getItemStack(), event.getToolTip()));
        gameBus.addListener(ForgeSaber::remap);
        gameBus.addListener(ForgeSaber::onHit);
        if (FMLEnvironment.dist == Dist.CLIENT) Client.install(modBus);
    }

    private static void remap(net.minecraftforge.registries.MissingMappingsEvent event) {
        if (!event.getKey().equals(ForgeRegistries.ITEMS.getRegistryKey())) return;
        for (var mapping : event.getMappings(ForgeRegistries.ITEMS.getRegistryKey(), "avera")) {
            if (mapping.getKey().getPath().equals("quantum_saber"))
                mapping.remap(
                        ForgeRegistries.ITEMS.getValue(
                                new ResourceLocation("mhera", "quantum_saber")));
        }
    }

    static void setActive(ItemStack stack, boolean enabled) {
        if (enabled) stack.getOrCreateTag().putBoolean(STATE, true);
        else stack.removeTagKey(STATE);
    }

    static boolean active(ItemStack stack) {
        var type = ForgeGear.type(stack);
        return (type == PortableEquipment.NANO_SABER || type == PortableEquipment.QUANTUM_SABER)
                && stack.hasTag()
                && stack.getTag().getBoolean(STATE);
    }

    private static boolean poweredStrike(ItemStack stack) {
        return active(stack) && ForgeGear.stored(stack) >= QuantumSaber.HIT_FE;
    }

    static void use(PlayerInteractEvent.RightClickItem event) {
        var stack = event.getItemStack();
        if (!active(stack)
                && !event.getEntity().isCreative()
                && ForgeGear.stored(stack) < QuantumSaber.START_FE) return;
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()) return;
        if (active(stack)) stack.removeTagKey(STATE);
        else {
            stack.getOrCreateTag().putBoolean(STATE, true);
            SaberAudio.play(ForgeVersion.serverLevel(player), player, "power_up");
        }
    }

    static void tick(ServerPlayer player, ItemStack stack) {
        if (!player.isCreative()
                && ForgeVersion.level(player).getGameTime() % QuantumSaber.IDLE_TICKS == 0
                && active(stack)
                && !ForgeGear.spend(stack, QuantumSaber.IDLE_FE)) {
            stack.removeTagKey(STATE);
        }
    }

    private static void onHit(LivingHurtEvent event) {
        var source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player)
                || source.getDirectEntity() != player
                || !source.getMsgId().equals("player")) return;
        var stack = player.getMainHandItem();
        if (stack.getItem() instanceof QuantumSaber) {
            if (event.getAmount() > 0
                    && source.getDirectEntity() == player
                    && active(stack)
                    && !player.isCreative()
                    && !ForgeGear.spend(stack, QuantumSaber.HIT_FE)) setActive(stack, false);
            return;
        }
        if (!poweredStrike(stack)) return;
        if (!player.isCreative() && !ForgeGear.spend(stack, QuantumSaber.HIT_FE)) {
            stack.removeTagKey(STATE);
            return;
        }
        var level = ForgeVersion.serverLevel(player);
        SaberAudio.play(level, player, level.getRandom().nextBoolean() ? "swing1" : "swing2");
    }

    private static final class Client {
        static void install(IEventBus bus) {
            bus.addListener(
                    (FMLClientSetupEvent event) ->
                            event.enqueueWork(
                                    () -> {
                                        for (var device :
                                                java.util.List.of(
                                                        PortableEquipment.NANO_SABER,
                                                        PortableEquipment.QUANTUM_SABER)) {
                                            ItemProperties.register(
                                                    ForgeRegistries.ITEMS.getValue(
                                                            new ResourceLocation(
                                                                    "mhera", device.path)),
                                                    new ResourceLocation("mhera", "saber_active"),
                                                    (stack, world, entity, seed) ->
                                                            ForgeSaber.active(stack) ? 1 : 0);
                                        }
                                        MinecraftForge.EVENT_BUS.addListener(
                                                EventPriority.LOWEST,
                                                (RenderLivingEvent.Pre<?, ?> e) ->
                                                        SaberHalo.begin(
                                                                e.getEntity(), e.getPoseStack()));
                                        MinecraftForge.EVENT_BUS.addListener(
                                                (RenderLivingEvent.Post<?, ?> e) ->
                                                        SaberHalo.end(
                                                                e.getEntity(), e.getPoseStack()));
                                    }));
        }
    }
}
