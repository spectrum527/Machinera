package com.machinera.mhera.industrial;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.industrial.ContainerFillingProvider.Mapping;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class ContainerFillingProviderTest {
    static final String OWNER = "orchard:bottles";
    static final String EMPTY = "minecraft:glass_bottle";
    static final String FULL = "orchard:juice_bottle";
    static final String JUICE = "orchard:juice";
    static final Mapping RECIPE = new Mapping(EMPTY, FULL, JUICE, 250, true);

    @AfterEach
    void clear() {
        ContainerFillingProvider.replace(OWNER, List.of());
        ContainerFillingProvider.replace("another:owner", List.of());
    }

    @Test
    void fixedPortionsAreExactAndDoNotTakeOverOtherFluids() {
        ContainerFillingProvider.replace(OWNER, List.of(RECIPE));
        assertTrue(ContainerFillingProvider.canFill(EMPTY));
        assertNull(ContainerFillingProvider.lookup(EMPTY, true, "minecraft:water"));
        assertNull(ContainerFillingProvider.lookup("minecraft:bucket", true, JUICE));
        var fill = ContainerFillingProvider.lookup(EMPTY, true, JUICE);
        assertEquals(RECIPE, fill);
        assertFalse(fill.accepts(true, JUICE, 249));
        assertTrue(fill.accepts(true, JUICE, 250));
        assertTrue(fill.accepts(true, JUICE, 500));
        assertFalse(fill.accepts(true, "", 500));
        var drain = ContainerFillingProvider.lookup(FULL, false, "");
        assertEquals(RECIPE, drain);
        assertFalse(drain.accepts(false, "", 249));
        assertFalse(drain.accepts(false, "minecraft:water", 500));
        assertTrue(drain.accepts(false, "", 250));
        assertTrue(drain.accepts(false, JUICE, 250));
    }

    @Test
    void collisionsAreAtomicAndOwnersCanBeRemovedIndependently() {
        ContainerFillingProvider.replace(OWNER, List.of(RECIPE));
        var other = new Mapping(EMPTY, "another:bottle", "another:juice", 250, false);
        ContainerFillingProvider.replace("another:owner", List.of(other));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        ContainerFillingProvider.replace(
                                OWNER,
                                List.of(new Mapping(EMPTY, FULL, other.fluid(), 250, true))));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        ContainerFillingProvider.replace(
                                OWNER,
                                List.of(new Mapping(EMPTY, other.filled(), JUICE, 250, true))));
        assertEquals(List.of(RECIPE, other), ContainerFillingProvider.mappings());
        ContainerFillingProvider.replace(OWNER, List.of());
        assertNull(ContainerFillingProvider.lookup(FULL, false, ""));
        assertTrue(ContainerFillingProvider.canFill(EMPTY));
        assertFalse(
                ContainerFillingProvider.lookup(other.filled(), false, "")
                        .accepts(false, "", 1000));
        assertThrows(
                IllegalArgumentException.class, () -> new Mapping(EMPTY, FULL, JUICE, 0, true));
        assertThrows(
                IllegalArgumentException.class,
                () -> new Mapping("#tag:bottles", FULL, JUICE, 250, true));
    }
}
