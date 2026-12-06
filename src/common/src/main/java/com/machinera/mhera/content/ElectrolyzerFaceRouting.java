package com.machinera.mhera.content;

import java.util.Arrays;

/**
 * Six-face relative fluid routing configuration for the industrial Electrolyzer.
 *
 * <p>Face indices match {@code MachineAccess} and {@link ChemicalOutputRouting}: {@code 0=UP},
 * {@code 1=DOWN}, {@code 2=LEFT}, {@code 3=RIGHT}, {@code 4=FRONT}, {@code 5=BACK}. Each face
 * carries a 3-bit {@link Role} ({@code 0..5}) and a 1-bit auto-push flag packed into a 24-bit
 * integer (bits {@code 0..17} store roles, bits {@code 18..23} store per-face auto-push flags).
 */
public final class ElectrolyzerFaceRouting {
    /** Number of machine-relative faces. */
    public static final int FACE_COUNT = 6;

    /** Relative face index for the top face. */
    public static final int FACE_UP = 0;

    /** Relative face index for the bottom face. */
    public static final int FACE_DOWN = 1;

    /** Relative face index for the left face (viewed from the front). */
    public static final int FACE_LEFT = 2;

    /** Relative face index for the right face (viewed from the front). */
    public static final int FACE_RIGHT = 3;

    /** Relative face index for the front face. */
    public static final int FACE_FRONT = 4;

    /** Relative face index for the back face. */
    public static final int FACE_BACK = 5;

    /** Number of product output tanks supported by the industrial Electrolyzer. */
    public static final int PRODUCT_SLOT_COUNT = 3;

    /** Return value of {@link #outputSlot(int)} when a face does not expose any product tank. */
    public static final int NO_OUTPUT_SLOT = -1;

    /** Return value of {@link #outputSlot(int)} when a face exposes all product tanks. */
    public static final int ANY_OUTPUT_SLOT = -2;

    /** Bitmask covering all 24 serialized routing bits. */
    public static final int PACKED_MASK = 0x00FFFFFF;

    /** Packed bit pattern of {@link #resetDefaults()}. */
    public static final int DEFAULT_PACKED = new ElectrolyzerFaceRouting().pack();

    /** Per-face fluid port role encoded in 3 bits ({@code 0..5}). */
    public enum Role {
        /** Port disabled for fluid piping on this face. */
        NONE,
        /** Accepts electrolysis feedstock into the input tank. */
        INPUT,
        /** Exposes product tank 0 (primary product). */
        PRODUCT_1,
        /** Exposes product tank 1 (secondary product). */
        PRODUCT_2,
        /** Exposes product tank 2 (tertiary product). */
        PRODUCT_3,
        /** Exposes all product tanks (0, 1, and 2). */
        ANY_OUTPUT;

        private static final Role[] VALUES = values();

        /** Returns whether this role permits fluid insertion into the input tank. */
        public boolean allowsInput() {
            return this == INPUT;
        }

        /** Returns whether this role permits fluid extraction from at least one product tank. */
        public boolean allowsOutput() {
            return this == PRODUCT_1
                    || this == PRODUCT_2
                    || this == PRODUCT_3
                    || this == ANY_OUTPUT;
        }

        /**
         * Returns the target product slot index ({@code 0..2}), {@link #ANY_OUTPUT_SLOT} ({@code
         * -2}) for {@link #ANY_OUTPUT}, or {@link #NO_OUTPUT_SLOT} ({@code -1}) for non-output
         * roles.
         */
        public int outputSlot() {
            return switch (this) {
                case PRODUCT_1 -> 0;
                case PRODUCT_2 -> 1;
                case PRODUCT_3 -> 2;
                case ANY_OUTPUT -> ANY_OUTPUT_SLOT;
                case NONE, INPUT -> NO_OUTPUT_SLOT;
            };
        }

        /** Returns whether this role allows extracting or pushing product {@code slotIndex}. */
        public boolean allowsOutputSlot(int slotIndex) {
            if (slotIndex < 0 || slotIndex >= PRODUCT_SLOT_COUNT) {
                return false;
            }
            return this == ANY_OUTPUT || outputSlot() == slotIndex;
        }

        /** Decodes a 3-bit role ordinal safely, falling back to {@link #NONE} for invalid codes. */
        public static Role fromCode(int code) {
            return code >= 0 && code < VALUES.length ? VALUES[code] : NONE;
        }
    }

    private final Role[] roles = new Role[FACE_COUNT];
    private final boolean[] autoPush = new boolean[FACE_COUNT];

    /** Creates a new routing table initialized to backwards-compatible electrolyzer defaults. */
    public ElectrolyzerFaceRouting() {
        resetDefaults();
    }

    /**
     * Resets all six faces to the backwards-compatible defaults: {@code DOWN=PRODUCT_1 (autoPush)},
     * {@code UP=PRODUCT_2 (autoPush)}, {@code BACK=PRODUCT_3 (autoPush)}, and {@code
     * LEFT/RIGHT/FRONT=INPUT (no autoPush)}.
     */
    public void resetDefaults() {
        roles[FACE_UP] = Role.PRODUCT_2;
        autoPush[FACE_UP] = true;
        roles[FACE_DOWN] = Role.PRODUCT_1;
        autoPush[FACE_DOWN] = true;
        roles[FACE_LEFT] = Role.INPUT;
        autoPush[FACE_LEFT] = false;
        roles[FACE_RIGHT] = Role.INPUT;
        autoPush[FACE_RIGHT] = false;
        roles[FACE_FRONT] = Role.INPUT;
        autoPush[FACE_FRONT] = false;
        roles[FACE_BACK] = Role.PRODUCT_3;
        autoPush[FACE_BACK] = true;
    }

    /** Packs all six face roles (18 bits) and auto-push flags (6 bits) into a 24-bit integer. */
    public int pack() {
        int packed = 0;
        for (int face = 0; face < FACE_COUNT; face++) {
            Role role = roles[face] == null ? Role.NONE : roles[face];
            packed |= (role.ordinal() & 0x7) << (face * 3);
            if (role.allowsOutput() && autoPush[face]) {
                packed |= 1 << (18 + face);
            }
        }
        return packed;
    }

    /**
     * Replaces this routing table from a 24-bit packed integer, falling back to {@link Role#NONE}
     * and {@code autoPush=false} for out-of-range role codes or non-output faces.
     */
    public void unpack(int packed) {
        for (int face = 0; face < FACE_COUNT; face++) {
            int code = (packed >>> (face * 3)) & 0x7;
            Role role = Role.fromCode(code);
            roles[face] = role;
            autoPush[face] = role.allowsOutput() && ((packed >>> (18 + face)) & 1) != 0;
        }
    }

    /** Creates a routing table decoded from a 24-bit packed integer. */
    public static ElectrolyzerFaceRouting fromPacked(int packed) {
        var routing = new ElectrolyzerFaceRouting();
        routing.unpack(packed);
        return routing;
    }

    /** Returns the configured {@link Role} for {@code face}, or {@link Role#NONE} if invalid. */
    public Role role(int face) {
        return validFace(face) ? roles[face] : Role.NONE;
    }

    /**
     * Sets the role for {@code face}, automatically disabling auto-push when switched to a
     * non-output role. Returns {@code true} if the routing state changed.
     */
    public boolean setRole(int face, Role role) {
        if (!validFace(face)) {
            return false;
        }
        Role next = role == null ? Role.NONE : role;
        boolean nextAutoPush = next.allowsOutput() && autoPush[face];
        if (roles[face] == next && autoPush[face] == nextAutoPush) {
            return false;
        }
        roles[face] = next;
        autoPush[face] = nextAutoPush;
        return true;
    }

    /**
     * Cycles the role of {@code face} by {@code delta} steps. Transitioning from {@link Role#NONE}
     * or {@link Role#INPUT} to a product output role automatically enables auto-push; transitioning
     * to {@link Role#NONE} or {@link Role#INPUT} disables auto-push. Returns {@code true} if the
     * routing state changed.
     */
    public boolean cycleRole(int face, int delta) {
        if (!validFace(face)) {
            return false;
        }
        Role previous = roles[face];
        int count = Role.VALUES.length;
        int nextOrdinal = Math.floorMod(previous.ordinal() + delta, count);
        Role next = Role.VALUES[nextOrdinal];
        if (next == previous) {
            return false;
        }
        roles[face] = next;
        if (next.allowsOutput()) {
            if (!previous.allowsOutput()) {
                autoPush[face] = true;
            }
        } else {
            autoPush[face] = false;
        }
        return true;
    }

    /** Returns whether automatic fluid pushing is enabled on {@code face}. */
    public boolean isAutoPush(int face) {
        return validFace(face) && roles[face].allowsOutput() && autoPush[face];
    }

    /**
     * Sets automatic fluid pushing for {@code face} (ignored/forced {@code false} for non-output
     * roles). Returns {@code true} if the state changed.
     */
    public boolean setAutoPush(int face, boolean enabled) {
        if (!validFace(face)) {
            return false;
        }
        boolean effective = roles[face].allowsOutput() && enabled;
        if (autoPush[face] == effective) {
            return false;
        }
        autoPush[face] = effective;
        return true;
    }

    /**
     * Toggles automatic fluid pushing on {@code face} when its role allows output. Returns {@code
     * true} if toggled.
     */
    public boolean toggleAutoPush(int face) {
        if (!validFace(face) || !roles[face].allowsOutput()) {
            return false;
        }
        autoPush[face] = !autoPush[face];
        return true;
    }

    /** Returns whether {@code face} accepts fluid insertion into the feedstock tank. */
    public boolean allowsInput(int face) {
        return validFace(face) && roles[face].allowsInput();
    }

    /** Returns whether {@code face} exposes at least one product tank for output. */
    public boolean allowsOutput(int face) {
        return validFace(face) && roles[face].allowsOutput();
    }

    /**
     * Returns the output product slot index exposed on {@code face}: {@code 0}, {@code 1}, or
     * {@code 2} for a single product role, {@code -2} ({@link #ANY_OUTPUT_SLOT}) for {@link
     * Role#ANY_OUTPUT}, or {@code -1} ({@link #NO_OUTPUT_SLOT}) for non-output or invalid faces.
     */
    public int outputSlot(int face) {
        return validFace(face) ? roles[face].outputSlot() : NO_OUTPUT_SLOT;
    }

    /** Returns whether {@code face} may output or auto-push product tank {@code slotIndex}. */
    public boolean allowsOutputSlot(int face, int slotIndex) {
        return validFace(face) && roles[face].allowsOutputSlot(slotIndex);
    }

    /** Returns whether all six faces currently match {@link #resetDefaults()}. */
    public boolean isDefault() {
        return pack() == DEFAULT_PACKED;
    }

    /** Returns an independent copy of this routing configuration. */
    public ElectrolyzerFaceRouting copy() {
        return fromPacked(pack());
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ElectrolyzerFaceRouting that)) {
            return false;
        }
        return Arrays.equals(roles, that.roles) && Arrays.equals(autoPush, that.autoPush);
    }

    @Override
    public int hashCode() {
        return pack();
    }

    @Override
    public String toString() {
        return "ElectrolyzerFaceRouting{roles="
                + Arrays.toString(roles)
                + ", autoPush="
                + Arrays.toString(autoPush)
                + "}";
    }

    private static boolean validFace(int face) {
        return face >= 0 && face < FACE_COUNT;
    }
}
