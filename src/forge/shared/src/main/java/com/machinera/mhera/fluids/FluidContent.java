package com.machinera.mhera.fluids;

import com.machinera.mhera.content.IndustrialFluid;
import com.machinera.mhera.equipment.PortableSprayLogic;
import com.machinera.mhera.forge.ForgeVersion;
import com.machinera.mhera.forge.content.ForgeContent;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.MissingMappingsEvent;
import net.minecraftforge.registries.RegistryObject;

/** Registers the native Forge fluid families with their world blocks, buckets and artwork. */
public final class FluidContent {
    private static final DeferredRegister<FluidType> TYPES =
            DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, "mhera");
    private static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(ForgeRegistries.FLUIDS, "mhera");
    private static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, "mhera");
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, "mhera");

    private FluidContent() {}

    private static FluidType.Properties fluidProperties(IndustrialFluid spec) {
        var properties =
                FluidType.Properties.create()
                        .descriptionId("fluid.mhera." + spec.path())
                        .density(spec.density())
                        .viscosity(spec.viscosity())
                        .temperature(spec.temperature())
                        .lightLevel(spec.light());
        if (spec.path().equals("ethanol")) {
            properties
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY);
        }
        return properties;
    }

    /** Attaches the source/flow/block/bucket registrations to the mod bus. */
    public static void register(IEventBus bus) {
        MinecraftForge.EVENT_BUS.addListener(FluidContent::remapLegacyContent);
        IndustrialFluid.ALL.forEach(Family::new);
        TYPES.register(bus);
        FLUIDS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }

    private static void remapLegacyContent(MissingMappingsEvent event) {
        remap(event, ForgeRegistries.FLUID_TYPES.get(), "ethanol");
        remap(event, ForgeRegistries.FLUIDS, "ethanol", "flowing_ethanol");
        remap(event, ForgeRegistries.BLOCKS, "ethanol");
        remap(event, ForgeRegistries.ITEMS, "ethanol_bucket", "ethanol_cell");
        for (var missing : event.getMappings(ForgeRegistries.ITEMS.getRegistryKey(), "mhera")) {
            if (!missing.getKey().getPath().equals("hydrated_tin_dust")) continue;
            var tin = new ResourceLocation("mhera", "tin_dust");
            var target = ForgeRegistries.ITEMS.getValue(tin);
            if (target == null || target == Items.AIR) continue;
            // A normal remap requests the retired numeric ID for an already loaded item.
            // Keep the world's tin ID, alias the old name and retire only its numeric slot.
            if (missing.getRegistry() instanceof ForgeRegistry<?> staging
                    && staging.getValue(tin) == target) {
                staging.addAlias(missing.getKey(), tin);
                missing.ignore();
            } else {
                missing.remap(target);
            }
        }
    }

    private static <T> void remap(
            MissingMappingsEvent event, IForgeRegistry<T> registry, String... paths) {
        if (!event.getKey().equals(registry.getRegistryKey())) return;
        for (var missing : event.getMappings(registry.getRegistryKey(), "cvera")) {
            for (String path : paths) {
                if (missing.getKey().getPath().equals(path)) {
                    var replacement = new ResourceLocation("mhera", path);
                    if (registry.containsKey(replacement))
                        missing.remap(registry.getValue(replacement));
                }
            }
        }
    }

    private static final class Family {
        final RegistryObject<FluidType> type;
        final RegistryObject<ForgeFlowingFluid.Source> source;
        final RegistryObject<ForgeFlowingFluid.Flowing> flow;
        final RegistryObject<LiquidBlock> block;
        final RegistryObject<BucketItem> bucket;
        final IndustrialFluid spec;

        Family(IndustrialFluid spec) {
            this.spec = spec;
            String path = spec.path();
            type =
                    TYPES.register(
                            path,
                            () ->
                                    new FluidType(fluidProperties(spec)) {
                                        @Override
                                        public void initializeClient(
                                                Consumer<IClientFluidTypeExtensions> consumer) {
                                            consumer.accept(
                                                    new IClientFluidTypeExtensions() {
                                                        @Override
                                                        public ResourceLocation getStillTexture() {
                                                            return new ResourceLocation(
                                                                    "mhera", spec.still());
                                                        }

                                                        @Override
                                                        public ResourceLocation
                                                                getFlowingTexture() {
                                                            return new ResourceLocation(
                                                                    "mhera", spec.flow());
                                                        }

                                                        @Override
                                                        public int getTintColor() {
                                                            return spec.argb();
                                                        }
                                                    });
                                        }
                                    });
            source = FLUIDS.register(path, () -> new ForgeFlowingFluid.Source(properties()));
            flow =
                    FLUIDS.register(
                            "flowing_" + path, () -> new ForgeFlowingFluid.Flowing(properties()));
            block =
                    BLOCKS.register(
                            path,
                            () ->
                                    new LiquidBlock(
                                            source,
                                            ForgeVersion.liquidProperties()
                                                    .noCollission()
                                                    .noLootTable()
                                                    .strength(100)
                                                    .lightLevel(s -> spec.light())));
            if (path.equals("sodium_hydroxide") || path.equals("sulfuric_acid")) {
                MinecraftForge.EVENT_BUS.addListener(
                        (LivingTickEvent event) ->
                                PortableSprayLogic.tickCorrosiveContact(
                                        ForgeVersion.level(event.getEntity()),
                                        event.getEntity(),
                                        source,
                                        "mhera:" + path));
            }
            bucket =
                    ITEMS.register(
                            path + "_bucket",
                            () -> {
                                var properties =
                                        ForgeContent.itemProperties(path + "_bucket")
                                                .stacksTo(1)
                                                .craftRemainder(Items.BUCKET);
                                return spec.isGas()
                                        ? new GasBucketItem(source, properties)
                                        : new BucketItem(source, properties);
                            });
        }

        private ForgeFlowingFluid.Properties properties() {
            var properties =
                    new ForgeFlowingFluid.Properties(type, source, flow)
                            .bucket(bucket)
                            .tickRate(spec.tickDelay());
            // Keep old block IDs readable, but give fluid placement utilities no gas block.
            return spec.isGas() ? properties : properties.block(block);
        }
    }
}
