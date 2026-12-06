package com.machinera.mhera.logistics;

import java.util.List;

/**
 * Block-entity contract exposing fluid tank telemetry for Jade, WTHIT, and The One Probe with zero
 * addon-side probe plugin code.
 */
public interface FluidContentsProvider {
    /** Returns the list of fluid tanks exposed by this block entity. */
    List<FluidContents> fluidContents();
}
