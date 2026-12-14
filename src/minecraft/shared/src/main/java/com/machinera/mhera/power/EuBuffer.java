package com.machinera.mhera.power;

/** Read-only access to the FE held in a device's live internal buffer. */
public interface EuBuffer {
    /** Returns the current contents and actual capacity, including installed upgrades. */
    Reading bufferedEu();

    /** The stored amount and capacity in FE. A zero capacity means no buffer. */
    record Reading(double stored, double capacity) {}
}
