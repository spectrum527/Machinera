package com.machinera.mhera.client.armor3d;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/** 雙套裝（納米套＋量子套）玩家防穿模隱藏與第一人稱機械臂渲染處理器。 */
@EventBusSubscriber(modid = "mhera", value = Dist.CLIENT)
public final class NanoPlayerVisibilityHandler {
    private static final ResourceLocation NANO_HELMET =
            ResourceLocation.fromNamespaceAndPath("mhera", "nano_helmet");
    private static final ResourceLocation NANO_CHESTPLATE =
            ResourceLocation.fromNamespaceAndPath("mhera", "nano_chestplate");
    private static final ResourceLocation NANO_LEGGINGS =
            ResourceLocation.fromNamespaceAndPath("mhera", "nano_leggings");

    private static final ResourceLocation QUANTUM_HELMET =
            ResourceLocation.fromNamespaceAndPath("mhera", "quantum_helmet");
    private static final ResourceLocation QUANTUM_CHESTPLATE =
            ResourceLocation.fromNamespaceAndPath("mhera", "quantum_chestplate");
    private static final ResourceLocation QUANTUM_LEGGINGS =
            ResourceLocation.fromNamespaceAndPath("mhera", "quantum_leggings");

    private static final ResourceLocation HAZMAT_HELMET =
            ResourceLocation.fromNamespaceAndPath("mhera", "hazmat_helmet");
    private static final ResourceLocation HAZMAT_CHESTPLATE =
            ResourceLocation.fromNamespaceAndPath("mhera", "hazmat_chestplate");
    private static final ResourceLocation HAZMAT_LEGGINGS =
            ResourceLocation.fromNamespaceAndPath("mhera", "hazmat_leggings");

    private static final ResourceLocation BATPACK =
            ResourceLocation.fromNamespaceAndPath("mhera", "batpack");
    private static final ResourceLocation ADV_BATPACK =
            ResourceLocation.fromNamespaceAndPath("mhera", "advanced_batpack");
    private static final ResourceLocation ENERGY_PACK =
            ResourceLocation.fromNamespaceAndPath("mhera", "energy_pack");
    private static final ResourceLocation CF_PACK =
            ResourceLocation.fromNamespaceAndPath("mhera", "cf_pack");
    private static final ResourceLocation JETPACK =
            ResourceLocation.fromNamespaceAndPath("mhera", "jetpack");
    private static final ResourceLocation ELECTRIC_JETPACK =
            ResourceLocation.fromNamespaceAndPath("mhera", "electric_jetpack");

    private static final ResourceLocation SOLAR_HELMET =
            ResourceLocation.fromNamespaceAndPath("mhera", "solar_helmet");
    private static final ResourceLocation NIGHT_VISION_GOGGLES =
            ResourceLocation.fromNamespaceAndPath("mhera", "night_vision_goggles");
    private static final ResourceLocation ALLOY_CHESTPLATE =
            ResourceLocation.fromNamespaceAndPath("mhera", "alloy_chestplate");

    private static final Deque<BufferEntry> BUFFER_STACK = new ArrayDeque<>();
    private static final Deque<Snapshot> SNAPSHOTS = new ArrayDeque<>();
    private static NanoArmorRenderer nanoArmRenderer;
    private static NanoArmorRenderer quantumArmRenderer;
    private static NanoArmorRenderer hazmatArmRenderer;
    private static NanoArmorRenderer packArmRenderer;
    private static NanoArmorRenderer alloyArmRenderer;

    private NanoPlayerVisibilityHandler() {}

    public static MultiBufferSource currentBufferSource() {
        BufferEntry top = BUFFER_STACK.peek();
        return top != null
                ? top.bufferSource
                : Minecraft.getInstance().renderBuffers().bufferSource();
    }

    private static boolean isWearingAny(
            LivingEntity entity, EquipmentSlot slot, ResourceLocation... ids) {
        Item item = entity.getItemBySlot(slot).getItem();
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
        for (ResourceLocation id : ids) {
            if (id.equals(key)) return true;
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        BUFFER_STACK.push(new BufferEntry(entity, event.getMultiBufferSource()));

        if (entity instanceof ArmorStand) {
            return;
        }
        if (!(event.getRenderer().getModel() instanceof HumanoidModel<?> model)) {
            return;
        }
        boolean hasHead =
                isWearingAny(
                        entity, EquipmentSlot.HEAD, NANO_HELMET, QUANTUM_HELMET, HAZMAT_HELMET);
        boolean hasOpenFaceHead =
                isWearingAny(entity, EquipmentSlot.HEAD, SOLAR_HELMET, NIGHT_VISION_GOGGLES);
        boolean hasChest =
                isWearingAny(
                        entity,
                        EquipmentSlot.CHEST,
                        NANO_CHESTPLATE,
                        QUANTUM_CHESTPLATE,
                        HAZMAT_CHESTPLATE,
                        ALLOY_CHESTPLATE,
                        BATPACK,
                        ADV_BATPACK,
                        ENERGY_PACK,
                        CF_PACK,
                        JETPACK,
                        ELECTRIC_JETPACK);
        boolean hasLegs =
                isWearingAny(
                        entity,
                        EquipmentSlot.LEGS,
                        NANO_LEGGINGS,
                        QUANTUM_LEGGINGS,
                        HAZMAT_LEGGINGS);

        if (!hasHead && !hasOpenFaceHead && !hasChest && !hasLegs) {
            return;
        }

        SNAPSHOTS.push(Snapshot.capture(model));

        if (hasHead) {
            model.head.visible = false;
            model.hat.visible = false;
        } else if (hasOpenFaceHead) {
            model.hat.visible = false;
        }
        if (hasChest) {
            model.body.visible = false;
            model.leftArm.visible = false;
            model.rightArm.visible = false;
            if (model instanceof PlayerModel<?> playerModel) {
                playerModel.jacket.visible = false;
                playerModel.leftSleeve.visible = false;
                playerModel.rightSleeve.visible = false;
            }
        }
        if (hasLegs) {
            model.leftLeg.visible = false;
            model.rightLeg.visible = false;
            if (model instanceof PlayerModel<?> playerModel) {
                playerModel.leftPants.visible = false;
                playerModel.rightPants.visible = false;
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        if (!BUFFER_STACK.isEmpty() && BUFFER_STACK.peek().entity == event.getEntity()) {
            BUFFER_STACK.pop();
        }
        if (!(event.getRenderer().getModel() instanceof HumanoidModel<?> model)) {
            return;
        }
        if (!SNAPSHOTS.isEmpty() && SNAPSHOTS.peek().model == model) {
            SNAPSHOTS.pop().restore();
        }
    }

    @SubscribeEvent
    public static void onRenderArm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        ItemStack chestStack = player.getItemBySlot(EquipmentSlot.CHEST);
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(chestStack.getItem());
        boolean isNano = NANO_CHESTPLATE.equals(key);
        boolean isQuantum = QUANTUM_CHESTPLATE.equals(key);
        boolean isHazmat = HAZMAT_CHESTPLATE.equals(key);
        boolean isAlloy = ALLOY_CHESTPLATE.equals(key);
        boolean isPack =
                BATPACK.equals(key)
                        || ADV_BATPACK.equals(key)
                        || ENERGY_PACK.equals(key)
                        || CF_PACK.equals(key)
                        || JETPACK.equals(key)
                        || ELECTRIC_JETPACK.equals(key);
        if (!isNano && !isQuantum && !isHazmat && !isAlloy && !isPack) {
            return;
        }
        if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player)
                instanceof PlayerRenderer playerRenderer)) {
            return;
        }

        PlayerModel<AbstractClientPlayer> playerModel = playerRenderer.getModel();
        boolean isRight = event.getArm() == HumanoidArm.RIGHT;

        playerModel.setAllVisible(true);
        if (isRight) {
            playerModel.rightArmPose = HumanoidModel.ArmPose.EMPTY;
        } else {
            playerModel.leftArmPose = HumanoidModel.ArmPose.EMPTY;
        }
        playerModel.attackTime = 0.0F;
        playerModel.crouching = false;
        playerModel.swimAmount = 0.0F;
        playerModel.setupAnim(player, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);

        ModelPart targetArm = isRight ? playerModel.rightArm : playerModel.leftArm;
        targetArm.xRot = 0.0F;
        targetArm.yRot = 0.0F;
        targetArm.zRot = 0.0F;

        NanoArmorRenderer renderer;
        if (isQuantum) {
            if (quantumArmRenderer == null) {
                quantumArmRenderer = NanoArmorRenderer.createQuantum();
            }
            renderer = quantumArmRenderer;
        } else if (isHazmat) {
            if (hazmatArmRenderer == null) {
                hazmatArmRenderer = NanoArmorRenderer.createHazmat();
            }
            renderer = hazmatArmRenderer;
        } else if (isAlloy) {
            if (alloyArmRenderer == null) {
                alloyArmRenderer = NanoArmorRenderer.createExtra("alloy_chestplate");
            }
            renderer = alloyArmRenderer;
        } else if (isPack) {
            if (packArmRenderer == null) {
                packArmRenderer = NanoArmorRenderer.createPack("electric_jetpack");
            }
            renderer = packArmRenderer;
        } else {
            if (nanoArmRenderer == null) {
                nanoArmRenderer = NanoArmorRenderer.createNano();
            }
            renderer = nanoArmRenderer;
        }

        renderer.renderFirstPersonArm(
                event.getPoseStack(),
                event.getMultiBufferSource(),
                event.getPackedLight(),
                player,
                chestStack,
                playerModel,
                isRight);
        event.setCanceled(true);
    }

    private record BufferEntry(LivingEntity entity, MultiBufferSource bufferSource) {}

    private record Snapshot(
            HumanoidModel<?> model,
            boolean head,
            boolean hat,
            boolean body,
            boolean leftArm,
            boolean rightArm,
            boolean leftLeg,
            boolean rightLeg,
            boolean jacket,
            boolean leftSleeve,
            boolean rightSleeve,
            boolean leftPants,
            boolean rightPants) {
        static Snapshot capture(HumanoidModel<?> m) {
            boolean jacket = false,
                    leftSleeve = false,
                    rightSleeve = false,
                    leftPants = false,
                    rightPants = false;
            if (m instanceof PlayerModel<?> pm) {
                jacket = pm.jacket.visible;
                leftSleeve = pm.leftSleeve.visible;
                rightSleeve = pm.rightSleeve.visible;
                leftPants = pm.leftPants.visible;
                rightPants = pm.rightPants.visible;
            }
            return new Snapshot(
                    m,
                    m.head.visible,
                    m.hat.visible,
                    m.body.visible,
                    m.leftArm.visible,
                    m.rightArm.visible,
                    m.leftLeg.visible,
                    m.rightLeg.visible,
                    jacket,
                    leftSleeve,
                    rightSleeve,
                    leftPants,
                    rightPants);
        }

        void restore() {
            model.head.visible = head;
            model.hat.visible = hat;
            model.body.visible = body;
            model.leftArm.visible = leftArm;
            model.rightArm.visible = rightArm;
            model.leftLeg.visible = leftLeg;
            model.rightLeg.visible = rightLeg;
            if (model instanceof PlayerModel<?> pm) {
                pm.jacket.visible = jacket;
                pm.leftSleeve.visible = leftSleeve;
                pm.rightSleeve.visible = rightSleeve;
                pm.leftPants.visible = leftPants;
                pm.rightPants.visible = rightPants;
            }
        }
    }
}
