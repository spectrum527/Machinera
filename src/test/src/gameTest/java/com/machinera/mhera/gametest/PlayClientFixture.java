package com.machinera.mhera.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.machinera.mhera.client.ClientServices;
import com.machinera.mhera.config.ActiveConfig;
import com.machinera.mhera.equipment.MeterMenu;
import com.machinera.mhera.gameplay.MachineMenu;
import com.machinera.mhera.platform.NeoForgePlatform;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.vehicle.Boat;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

/** Operates the real 1.21.1 client from its isolated acceptance directory. */
@Mod(value = "mhera_gametest", dist = Dist.CLIENT)
public final class PlayClientFixture {
    private final Path input = Path.of("qa-input.txt");
    private final Path output = Path.of("qa-output.json");
    private String chat = "";
    private int chatCount;
    private String boatKind = "";
    private final java.util.concurrent.ConcurrentHashMap<String, SoundInstance> played =
            new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.concurrent.ConcurrentHashMap<String, Integer> starts =
            new java.util.concurrent.ConcurrentHashMap<>();
    private CompletableFuture<Void> reload = CompletableFuture.completedFuture(null);

    /** Hooks the test screen and input driver for the selected physical-client profile. */
    public PlayClientFixture(IEventBus modBus) {
        if (!Boolean.getBoolean("mhera.qa.clientAcceptance")) {
            return;
        }
        ClientServices.registerMenuScreen(modBus, PlayMenuFixture::menuType, SampleScreen::new);
        NeoForge.EVENT_BUS.addListener(
                ClientChatReceivedEvent.System.class,
                event -> {
                    chat = event.getMessage().getString();
                    chatCount++;
                });
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> tick());
        NeoForge.EVENT_BUS.addListener(
                PlaySoundSourceEvent.class,
                event -> {
                    var sound = event.getSound();
                    if (sound.getLocation().getNamespace().equals("mhera")) {
                        played.put(event.getName(), sound);
                        starts.merge(event.getName(), 1, Integer::sum);
                    }
                });
    }

    private void tick() {
        if (!Files.isRegularFile(input)) {
            return;
        }
        var result = new JsonObject();
        try {
            var request = JsonParser.parseString(Files.readString(input)).getAsJsonObject();
            Files.delete(input);
            result.addProperty("seq", request.get("seq").getAsInt());
            var mc = Minecraft.getInstance();
            var bindings =
                    Arrays.stream(mc.options.keyMappings)
                            .filter(key -> key.getName().equals("key.mhera.open_status"))
                            .toList();
            result.addProperty("bindings", bindings.size());
            KeyMapping key = bindings.getFirst();
            var soundKeys =
                    Arrays.stream(mc.options.keyMappings)
                            .filter(
                                    binding ->
                                            binding.getName()
                                                    .equals("key.mhera.toggle_machine_sounds"))
                            .toList();
            act(mc, key, soundKeys.getFirst(), request.get("action").getAsString());
            result.addProperty("key", key.getKey().getName());
            result.addProperty("soundBindings", soundKeys.size());
            result.addProperty("soundKey", soundKeys.getFirst().getKey().getName());
            result.addProperty(
                    "screen", mc.screen == null ? "" : mc.screen.getClass().getSimpleName());
            result.addProperty("title", mc.screen == null ? "" : mc.screen.getTitle().getString());
            result.addProperty(
                    "text", mc.screen == null ? "" : mc.screen.getNarrationMessage().getString());
            result.addProperty("overlay", mc.getOverlay() != null);
            result.addProperty("world", mc.level != null);
            UiProbe.record(mc, mc.screen, result);
            result.addProperty(
                    "hudPosition",
                    com.machinera.mhera.audio.MachineSoundConfig.jetpackHudPosition().name());
            result.addProperty("hudWidth", mc.getWindow().getGuiScaledWidth());
            result.addProperty("hudHeight", mc.getWindow().getGuiScaledHeight());
            result.addProperty("probeLoaded", ModList.get().isLoaded("theoneprobe"));
            if (mc.screen instanceof ConfigurationScreen.ConfigurationSectionScreen) {
                var labels = new com.google.gson.JsonArray();
                buttons(mc.screen).forEach(button -> labels.add(button.getMessage().getString()));
                result.add("settingButtons", labels);
            }
            result.addProperty(
                    "player", mc.player == null ? "" : mc.player.getGameProfile().getName());
            result.addProperty("integrated", mc.getSingleplayerServer() != null);
            result.addProperty("reloadDone", reload.isDone());
            result.addProperty("reloadFailed", reload.isCompletedExceptionally());
            result.addProperty("chat", chat);
            result.addProperty("chatCount", chatCount);
            recordLoop(mc, result, "macerator", "machine.macerator.operate");
            recordLoop(mc, result, "generator", "generator.generator.loop");
            result.addProperty("laserStarts", starts.getOrDefault("item.laser.shoot", 0));
            result.addProperty(
                    "teleporterStarts", starts.getOrDefault("machine.teleporter.use", 0));
            result.addProperty("wrenchStarts", starts.getOrDefault("item.wrench.use", 0));
            if (mc.level != null && mc.getOverlay() == null) {
                result.addProperty("iconsBaked", sprite(mc, "mhera:items/battery/re_battery_0"));
                result.addProperty(
                        "machineFacesBaked",
                        sprite(mc, "mhera:blocks/machine/processing/basic/macerator_front")
                                && sprite(
                                        mc,
                                        "mhera:blocks/machine/processing/basic/macerator_front_active"));
                result.addProperty("vanillaStoneBaked", sprite(mc, "minecraft:block/stone"));
            }
            if (mc.player != null && mc.level != null && !boatKind.isEmpty()) {
                result.addProperty("boatNearby", nearbyBoat(mc) != null);
                result.addProperty(
                        "heldItem",
                        BuiltInRegistries.ITEM
                                .getKey(mc.player.getMainHandItem().getItem())
                                .toString());
                if (mc.player.getVehicle() instanceof Boat boat
                        && mc.getEntityRenderDispatcher().getRenderer(boat)
                                instanceof BoatRenderer renderer) {
                    var texture = renderer.getModelWithLocation(boat).getFirst();
                    result.addProperty("boatTexture", texture.toString());
                    result.addProperty(
                            "boatTextureLoaded",
                            mc.getResourceManager().getResource(texture).isPresent());
                }
            }
            if (mc.getSingleplayerServer() != null && mc.level != null) {
                var services =
                        ModList.get()
                                .getModContainerById("mhera")
                                .orElseThrow()
                                .getCustomExtension(NeoForgePlatform.class)
                                .orElseThrow()
                                .services();
                services.config()
                        .current()
                        .ifPresent(
                                snapshot -> {
                                    result.addProperty(
                                            "integratedRatio",
                                            snapshot.get(
                                                    ActiveConfig.scalarKey(
                                                            "balance/energyRetainedInStorageBlockDrops",
                                                            Double.class)));
                                    result.addProperty(
                                            "integratedHeat",
                                            snapshot.get(
                                                    ActiveConfig.scalarKey(
                                                            "balance/fermenter/hU_per_run",
                                                            Integer.class)));
                                });
            }
            if (mc.player != null) {
                result.addProperty("menuId", mc.player.containerMenu.containerId);
                result.addProperty("height", mc.player.getY());
                result.addProperty("flightX", mc.player.getX());
                result.addProperty("flightZ", mc.player.getZ());
                result.addProperty(
                        "flightSpeed", mc.player.getDeltaMovement().horizontalDistance() * 20);
                result.addProperty("flightYSpeed", mc.player.getDeltaMovement().y * 20);
                result.addProperty("flightHp", mc.player.getHealth());
                result.addProperty("flightTick", mc.player.tickCount);
                var worn = mc.player.getItemBySlot(EquipmentSlot.CHEST);
                if (worn.getItem() instanceof com.machinera.mhera.equipment.FlightTank tank) {
                    var fuel = tank.fuel(worn);
                    result.addProperty("flightFuel", fuel.volume());
                    result.addProperty("flightHeat", fuel.available());
                }
                result.addProperty(
                        "flightKey",
                        Arrays.stream(mc.options.keyMappings)
                                .filter(k -> k.getName().equals("key.mhera.jetpack_hover"))
                                .findFirst()
                                .orElseThrow()
                                .getKey()
                                .getName());
                result.addProperty(
                        "chestItem",
                        BuiltInRegistries.ITEM
                                .getKey(mc.player.getItemBySlot(EquipmentSlot.CHEST).getItem())
                                .toString());
                result.addProperty("grounded", mc.player.onGround());
                var vehicle = mc.player.getVehicle();
                result.addProperty(
                        "vehicle",
                        vehicle == null
                                ? ""
                                : BuiltInRegistries.ENTITY_TYPE
                                        .getKey(vehicle.getType())
                                        .toString());
                result.addProperty(
                        "bootEnergy",
                        mc.player
                                .getItemBySlot(EquipmentSlot.FEET)
                                .getOrDefault(PlayMenuFixture.energyComponent(), 0L));
                result.addProperty(
                        "jetpackEnergy",
                        mc.player
                                .getItemBySlot(EquipmentSlot.CHEST)
                                .getOrDefault(PlayMenuFixture.energyComponent(), 0L));
                if (mc.player.containerMenu instanceof MachineMenu machine) {
                    result.addProperty("machineCapacity", machine.capacity());
                    result.addProperty("machineDuration", machine.duration());
                }
                if (mc.player.containerMenu instanceof MeterMenu meter) {
                    result.addProperty("meterMode", meter.mode());
                    result.addProperty("meterAmount", meter.reading().max());
                }
            }
        } catch (Exception failure) {
            result.addProperty("error", failure.toString());
        }
        try {
            Path temp = output.resolveSibling("qa-output.tmp");
            Files.writeString(temp, result.toString());
            Files.move(
                    temp,
                    output,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private void recordLoop(Minecraft mc, JsonObject result, String name, String event) {
        result.addProperty(name + "Starts", starts.getOrDefault(event, 0));
        var sound = played.get(event);
        result.addProperty(name + "Playing", sound != null && mc.getSoundManager().isActive(sound));
    }

    private static Stream<AbstractButton> buttons(GuiEventListener widget) {
        if (widget instanceof AbstractButton button) return Stream.of(button);
        if (widget instanceof ContainerEventHandler parent) {
            return parent.children().stream().flatMap(PlayClientFixture::buttons);
        }
        return Stream.empty();
    }

    private void act(Minecraft mc, KeyMapping key, KeyMapping soundKey, String action) {
        switch (action) {
            case "state" -> {}
            case "connect" -> {
                String address = "127.0.0.1:" + Integer.getInteger("mhera.qa.clientPort");
                ConnectScreen.startConnecting(
                        new TitleScreen(),
                        mc,
                        ServerAddress.parseString(address),
                        new ServerData("P2 local server", address, ServerData.Type.OTHER),
                        false,
                        null);
            }
            case "bind" -> {
                mc.options.setKey(key, InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_F9));
                KeyMapping.resetMapping();
            }
            case "press" -> press(mc, GLFW.GLFW_KEY_F9);
            case "bind-sounds" -> {
                mc.options.setKey(
                        soundKey, InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_F8));
                KeyMapping.resetMapping();
            }
            case "press-sounds" -> press(mc, GLFW.GLFW_KEY_F8);
            case "hud-next" -> {
                var choices =
                        Arrays.stream(com.machinera.mhera.client.HudCorner.values())
                                .map(choice -> choice.getTranslatedName().getString())
                                .toList();
                buttons(mc.screen)
                        .filter(
                                button ->
                                        button.active
                                                && choices.contains(
                                                        button.getMessage().getString()))
                        .findFirst()
                        .orElseThrow()
                        .onPress();
            }
            case "client-settings", "sound-settings" -> {
                var mod = ModList.get().getModContainerById("mhera").orElseThrow();
                var factory = mod.getCustomExtension(IConfigScreenFactory.class).orElseThrow();
                mc.setScreen(factory.createScreen(mod, mc.screen));
            }
            case "sound-disable",
                    "sound-enable",
                    "sound-done",
                    "settings-reset",
                    "settings-undo" -> {
                var target =
                        switch (action) {
                            case "sound-disable" -> CommonComponents.OPTION_ON;
                            case "sound-enable" -> CommonComponents.OPTION_OFF;
                            case "settings-reset" -> ConfigurationScreen.RESET;
                            case "settings-undo" -> ConfigurationScreen.UNDO;
                            default -> CommonComponents.GUI_DONE;
                        };
                buttons(mc.screen)
                        .filter(
                                button ->
                                        button.active
                                                && button.getMessage()
                                                        .getString()
                                                        .equals(target.getString()))
                        .findFirst()
                        .orElseThrow()
                        .onPress();
            }
            case "esc" -> press(mc, GLFW.GLFW_KEY_ESCAPE);
            case "chat" -> mc.setScreen(new ChatScreen(""));
            case "ping" ->
                    mc.screen.children().stream()
                            .filter(Button.class::isInstance)
                            .map(Button.class::cast)
                            .filter(
                                    b ->
                                            b.getMessage()
                                                    .getString()
                                                    .equals(
                                                            Component.translatable(
                                                                            "screen.mhera.test_connection")
                                                                    .getString()))
                            .findFirst()
                            .orElseThrow()
                            .onPress();
            case "reload-config" -> mc.getConnection().sendCommand("mhera config reload");
            case "values" -> mc.getConnection().sendCommand("ic2accept values");
            case "menu" -> mc.getConnection().sendCommand("ic2accept menu");
            case "macerator" -> mc.getConnection().sendCommand("ic2accept macerator");
            case "macerator-stop" -> mc.getConnection().sendCommand("ic2accept stop-macerator");
            case "laser-shot" -> mc.getConnection().sendCommand("ic2accept laser");
            case "meter-open" -> mc.getConnection().sendCommand("ic2accept meter");
            case "meter-next" ->
                    mc.screen.children().stream()
                            .filter(Button.class::isInstance)
                            .map(Button.class::cast)
                            .findFirst()
                            .orElseThrow()
                            .onPress();
            case "meter-shot" -> shot(mc, "ic2-meter.png");
            case "quantum-ready" -> mc.getConnection().sendCommand("ic2accept quantum");
            case "quantum-boost" -> {
                var boost =
                        Arrays.stream(mc.options.keyMappings)
                                .filter(
                                        binding ->
                                                binding.getName().equals("key.mhera.quantum_boost"))
                                .findFirst()
                                .orElseThrow();
                mc.options.setKey(boost, InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_F7));
                KeyMapping.resetMapping();
                mc.keyboardHandler.keyPress(
                        mc.getWindow().getWindow(), GLFW.GLFW_KEY_F7, 0, GLFW.GLFW_PRESS, 0);
            }
            case "quantum-release" ->
                    mc.keyboardHandler.keyPress(
                            mc.getWindow().getWindow(), GLFW.GLFW_KEY_F7, 0, GLFW.GLFW_RELEASE, 0);
            case "boat-rubber_boat", "boat-carbon_boat", "boat-electric_boat" -> {
                boatKind = action.substring(5);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.getConnection().sendCommand("ic2accept boat " + boatKind);
            }
            case "boat-launch" -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            case "boat-board" -> {
                var boat = nearbyBoat(mc);
                if (boat == null) throw new IllegalStateException("No matching boat in the pool");
                mc.gameMode.interact(mc.player, boat, InteractionHand.MAIN_HAND);
            }
            case "rider-camera" -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                mc.player.setXRot(24);
            }
            case "first-person-camera" -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case "shot-rubber_boat", "shot-carbon_boat", "shot-electric_boat" ->
                    shot(mc, "mhera-" + action.substring(5) + ".png");
            case "hide-chat" -> {
                mc.gui.getChat().clearMessages(false);
                mc.getToasts().clear();
            }
            case "machine-screenshot" -> shot(mc, "ic2-machine.png");
            case "flight-walk", "flight-stand" -> {
                mc.options.keyUp.setDown(action.equals("flight-walk"));
                mc.options.keySprint.setDown(action.equals("flight-walk"));
            }
            case "flight-crouch", "flight-release" ->
                    mc.options.keyShift.setDown(action.equals("flight-crouch"));
            case "hud-narrow" -> GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 820, 520);
            case "flight-g" -> press(mc, GLFW.GLFW_KEY_G);
            case "flight-back" ->
                    mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            case "flight-first" ->
                    mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            case "flight-air-pack", "flight-high-pack" -> shot(mc, action + ".png");
            case "flight-g-down", "flight-g-up" ->
                    mc.keyboardHandler.keyPress(
                            mc.getWindow().getWindow(),
                            GLFW.GLFW_KEY_G,
                            0,
                            action.equals("flight-g-down") ? GLFW.GLFW_PRESS : GLFW.GLFW_RELEASE,
                            0);
            case "flight-hud", "flight-reserve", "flight-ground" -> shot(mc, action + ".png");
            case "flight-ready" -> mc.getConnection().sendCommand("ic2accept flight");
            case "flight-start" -> mc.options.keyJump.setDown(true);
            case "flight-stop" -> mc.options.keyJump.setDown(false);
            case "flight-hover" -> {
                var hover =
                        Arrays.stream(mc.options.keyMappings)
                                .filter(
                                        binding ->
                                                binding.getName().equals("key.mhera.jetpack_hover"))
                                .findFirst()
                                .orElseThrow();
                mc.options.setKey(hover, InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_F8));
                KeyMapping.resetMapping();
                press(mc, GLFW.GLFW_KEY_F8);
            }
            case "pack-on", "pack-off", "pack-refresh" -> {
                var packs = mc.getResourcePackRepository();
                packs.reload();
                if (action.equals("pack-on") && !packs.addPack("file/qa-status")) {
                    throw new IllegalStateException("Could not enable test pack");
                }
                if (action.equals("pack-off") && !packs.removePack("file/qa-status")) {
                    throw new IllegalStateException("Could not disable test pack");
                }
                reload = mc.reloadResourcePacks();
            }
            case "disconnect" -> {
                mc.level.disconnect();
                mc.disconnect(new TitleScreen());
                mc.setScreen(new TitleScreen());
            }
            case "single-a", "single-b" ->
                    mc.createWorldOpenFlows()
                            .openWorld(action, () -> mc.setScreen(new TitleScreen()));
            case "quit" -> mc.stop();
            default -> panelAction(mc, action);
        }
    }

    private void panelAction(Minecraft mc, String action) {
        var request = action.split(":", 2);
        if (request.length != 2) throw new IllegalArgumentException("Unknown action " + action);
        var argument = request[1];
        switch (request[0]) {
            case "ui" -> UiProbe.use(mc, argument, false, true);
            case "ui-item" -> UiProbe.use(mc, argument, true, false);
            case "ui-use-on" -> UiProbe.use(mc, argument, true, true);
            case "snapshot-ui" -> {
                if (!argument.matches("[a-z0-9_-]+"))
                    throw new IllegalArgumentException("Invalid screenshot name");
                shot(mc, argument + ".png");
            }
            case "move-ui", "click-ui", "scroll-ui" -> {
                var screen = mc.screen;
                var center = UiProbe.pointer(mc, screen, argument, mc.getWindow().getWindow());
                if (request[0].equals("click-ui")) {
                    screen.mouseClicked(center[0], center[1], GLFW.GLFW_MOUSE_BUTTON_LEFT);
                    screen.mouseReleased(center[0], center[1], GLFW.GLFW_MOUSE_BUTTON_LEFT);
                } else if (request[0].equals("scroll-ui")
                        && !screen.mouseScrolled(center[0], center[1], 0, -1)) {
                    throw new IllegalStateException("The panel did not accept a scroll event");
                }
            }
            case "gui-scale" -> {
                mc.options.guiScale().set(Integer.parseInt(argument));
                mc.resizeDisplay();
            }
            default -> throw new IllegalArgumentException("Unknown action " + action);
        }
    }

    private Boat nearbyBoat(Minecraft mc) {
        String entityId = "mhera:" + boatKind;
        var boats =
                mc.level.getEntitiesOfClass(
                        Boat.class,
                        mc.player.getBoundingBox().inflate(6),
                        boat ->
                                BuiltInRegistries.ENTITY_TYPE
                                        .getKey(boat.getType())
                                        .toString()
                                        .equals(entityId));
        return boats.stream().findFirst().orElse(null);
    }

    private static void press(Minecraft mc, int key) {
        long window = mc.getWindow().getWindow();
        mc.keyboardHandler.keyPress(window, key, 0, GLFW.GLFW_PRESS, 0);
        mc.keyboardHandler.keyPress(window, key, 0, GLFW.GLFW_RELEASE, 0);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), message -> {});
    }

    private static boolean sprite(Minecraft mc, String id) {
        var key = net.minecraft.resources.ResourceLocation.parse(id);
        return mc.getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
                .apply(key)
                .contents()
                .name()
                .equals(key);
    }

    private static final class SampleScreen
            extends AbstractContainerScreen<PlayMenuFixture.SampleMenu> {
        SampleScreen(PlayMenuFixture.SampleMenu menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
        }

        @Override
        protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
            graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xffd7d7d7);
        }
    }
}
