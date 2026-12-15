package com.machinera.mhera.fluids;

import com.machinera.mhera.content.IndustrialFluid;
import com.machinera.mhera.equipment.PortableSprayLogic;
import com.machinera.mhera.forge.ForgeVersion;
import com.machinera.mhera.forge.content.ForgeContent;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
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

    /** Attaches the source/flow/block/bucket registrations to the mod bus. */
    public static void register(IEventBus bus) {
        IndustrialFluid.ALL.forEach(Family::new);
        TYPES.register(bus);
        FLUIDS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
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
                                    new FluidType(
                                            FluidType.Properties.create()
                                                    .descriptionId("fluid.mhera." + path)
                                                    .density(spec.density())
                                                    .viscosity(spec.viscosity())
                                                    .temperature(spec.temperature())
                                                    .lightLevel(spec.light())) {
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
            if (path.equals("sodium_hydroxide")) {
                MinecraftForge.EVENT_BUS.addListener(
                        (LivingTickEvent event) ->
                                PortableSprayLogic.tickCausticContact(
                                        ForgeVersion.level(event.getEntity()),
                                        event.getEntity(),
                                        source));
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
