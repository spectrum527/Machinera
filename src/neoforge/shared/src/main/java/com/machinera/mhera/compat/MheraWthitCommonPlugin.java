package com.machinera.mhera.compat;

import com.machinera.mhera.gameplay.IndustrialMachine;
import com.machinera.mhera.industrial.ChemicalPoolNode;
import com.machinera.mhera.industrial.PowerNode;
import com.machinera.mhera.industrial.WorkshopNode;
import com.machinera.mhera.logistics.TransportNode;
import mcp.mobius.waila.api.ICommonRegistrar;
import mcp.mobius.waila.api.IDataProvider;
import mcp.mobius.waila.api.IDataWriter;
import mcp.mobius.waila.api.IPluginConfig;
import mcp.mobius.waila.api.IServerAccessor;
import mcp.mobius.waila.api.IWailaCommonPlugin;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Shared NeoForge WTHIT common plugin syncing Machinera EU, fluid, reactor, and electric boat data.
 */
public final class MheraWthitCommonPlugin implements IWailaCommonPlugin {
    @Override
    public void register(ICommonRegistrar registrar) {
        registrar.blockData(BlockData.INSTANCE, IndustrialMachine.class);
        registrar.blockData(BlockData.INSTANCE, WorkshopNode.class);
        registrar.blockData(BlockData.INSTANCE, ChemicalPoolNode.class);
        registrar.blockData(BlockData.INSTANCE, PowerNode.class);
        registrar.blockData(BlockData.INSTANCE, TransportNode.class);
        registrar.entityData(EntityData.INSTANCE, Entity.class);
    }

    private enum BlockData implements IDataProvider<BlockEntity> {
        INSTANCE;

        @Override
        public void appendData(
                IDataWriter data, IServerAccessor<BlockEntity> accessor, IPluginConfig config) {
            var entity = accessor.getTarget();
            if (entity != null && accessor.getLevel() instanceof ServerLevel server) {
                MheraProbeData.writeBlock(data.raw(), server, entity.getBlockState(), entity);
            }
        }
    }

    private enum EntityData implements IDataProvider<Entity> {
        INSTANCE;

        @Override
        public void appendData(
                IDataWriter data, IServerAccessor<Entity> accessor, IPluginConfig config) {
            var entity = accessor.getTarget();
            if (entity != null) {
                MheraProbeData.writeEntity(data.raw(), entity);
            }
        }
    }
}
