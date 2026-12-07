package com.machinera.mhera.compat;

import com.machinera.mhera.forge.content.CableBlock;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * Forge 1.20.1 Jade plugin displaying Machinera and Era-addon EU, fluid, heat, kinetic, and
 * electric boat telemetry via dynamic interface probing.
 */
@WailaPlugin
public final class MheraJadePlugin implements IWailaPlugin {
    private static final ResourceLocation DEVICE_UID =
            ResourceLocation.fromNamespaceAndPath("mhera", "device");
    private static final ResourceLocation ENTITY_UID =
            ResourceLocation.fromNamespaceAndPath("mhera", "electric_entity");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(DeviceProvider.INSTANCE, BlockEntity.class);
        registration.registerEntityDataProvider(EntityProvider.INSTANCE, Entity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(DeviceProvider.INSTANCE, Block.class);
        registration.registerBlockComponent(CableProvider.INSTANCE, CableBlock.class);
        registration.registerEntityComponent(EntityProvider.INSTANCE, Entity.class);
    }

    private enum DeviceProvider
            implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return DEVICE_UID;
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getLevel() instanceof ServerLevel server) {
                MheraProbeData.writeBlock(
                        data, server, accessor.getBlockState(), accessor.getBlockEntity());
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            for (Component line : MheraProbeData.readBlock(accessor.getServerData())) {
                tooltip.add(line);
            }
        }
    }

    private enum CableProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return DEVICE_UID;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            tooltip.add(Component.translatable("top.mhera.conductor"));
        }
    }

    private enum EntityProvider
            implements IEntityComponentProvider, IServerDataProvider<EntityAccessor> {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return ENTITY_UID;
        }

        @Override
        public void appendServerData(CompoundTag data, EntityAccessor accessor) {
            MheraProbeData.writeEntity(data, accessor.getEntity());
        }

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            for (Component line : MheraProbeData.readEntity(accessor.getServerData())) {
                tooltip.add(line);
            }
        }
    }
}
