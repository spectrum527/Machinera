package com.machinera.mhera.compat;

import net.minecraft.resources.Identifier;

final class TopBlockProvider extends TopProbe.Blocks {
    private static final Identifier ID = Identifier.fromNamespaceAndPath("mhera", "contents");

    @Override
    public Identifier getID() {
        return ID;
    }
}
