package com.machinera.mhera.compat;

import com.machinera.mhera.forge.content.CableBlock;
import com.machinera.mhera.forge.content.MachineBlock;
import com.machinera.mhera.industrial.ChemicalPoolBlock;
import com.machinera.mhera.industrial.PowerBlock;
import com.machinera.mhera.industrial.WorkshopBlock;
import com.machinera.mhera.logistics.TransportBlock;
import com.machinera.mhera.world.WorldMachineBlock;
import mcp.mobius.waila.api.IBlockAccessor;
import mcp.mobius.waila.api.IBlockComponentProvider;
import mcp.mobius.waila.api.IClientRegistrar;
import mcp.mobius.waila.api.IEntityAccessor;
import mcp.mobius.waila.api.IEntityComponentProvider;
import mcp.mobius.waila.api.IPluginConfig;
import mcp.mobius.waila.api.ITooltip;
import mcp.mobius.waila.api.IWailaClientPlugin;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

/** Forge 1.19.2 WTHIT client plugin rendering Machinera EU, fluid, reactor, and boat telemetry. */
public final class MheraWthitClientPlugin implements IWailaClientPlugin {
    @Override
    public void register(IClientRegistrar registrar) {
        registrar.body(BlockProvider.INSTANCE, MachineBlock.class);
        registrar.body(BlockProvider.INSTANCE, WorkshopBlock.class);
        registrar.body(BlockProvider.INSTANCE, ChemicalPoolBlock.class);
        registrar.body(BlockProvider.INSTANCE, PowerBlock.class);
        registrar.body(BlockProvider.INSTANCE, TransportBlock.class);
        registrar.body(BlockProvider.INSTANCE, WorldMachineBlock.class);
        registrar.body(CableProvider.INSTANCE, CableBlock.class);
        registrar.body(EntityProvider.INSTANCE, Entity.class);
    }

    private enum BlockProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendBody(ITooltip tooltip, IBlockAccessor accessor, IPluginConfig config) {
            for (Component line : MheraProbeData.readBlock(accessor.getData().raw())) {
                tooltip.addLine(line);
            }
        }
    }

    private enum CableProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendBody(ITooltip tooltip, IBlockAccessor accessor, IPluginConfig config) {
            tooltip.addLine(Component.translatable("top.mhera.conductor"));
        }
    }

    private enum EntityProvider implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendBody(ITooltip tooltip, IEntityAccessor accessor, IPluginConfig config) {
            for (Component line : MheraProbeData.readEntity(accessor.getData().raw())) {
                tooltip.addLine(line);
            }
        }
    }
}
