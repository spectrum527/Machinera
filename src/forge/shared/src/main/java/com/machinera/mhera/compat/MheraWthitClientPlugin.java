package com.machinera.mhera.compat;

import com.machinera.mhera.forge.content.CableBlock;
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
import net.minecraft.world.level.block.Block;

/** Forge 1.19.2 WTHIT client plugin rendering Machinera and Era-addon telemetry dynamically. */
public final class MheraWthitClientPlugin implements IWailaClientPlugin {
    @Override
    public void register(IClientRegistrar registrar) {
        registrar.body(BlockProvider.INSTANCE, Block.class);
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
