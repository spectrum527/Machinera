package com.machinera.mhera.api.crop;

import java.util.Map;

/** Decision and proposed integer fields for a host action, such as care or scanning. */
public record ActionResult(boolean allowed, Map<String, Integer> values) {
    /** Captures the proposed values without retaining the caller's mutable map. */
    public ActionResult {
        values = Map.copyOf(values);
    }
}
