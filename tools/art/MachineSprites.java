/*
 * Original Machinera 16 px machine art. CC BY-SA 4.0 for the resulting assets.
 * From the repository root: java tools/art/MachineSprites.java
 * The only art input is the table of surface names. No external sprite sheets.
 */
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;

class MachineSprites {
    static final Path TEXTURES = Path.of("assets/mhera/textures");
    static final int DOWN = 0, UP = 1, FRONT = 2, BACK = 3, WEST = 4, EAST = 5;
    static final int BLACK = 0x101822,
            INK = 0x202d3b,
            DEEP = 0x35455a,
            STEEL = 0x55677d,
            GREY = 0x8396ac,
            SILVER = 0xbaccdc,
            WHITE = 0xe7f5ff;

    // Shadow, mid-tone, enamel, reflected light.
    record Ramp(int dark, int mid, int main, int light) {}

    static final Ramp ICE = new Ramp(0x17435e, 0x218ba8, 0x47d8e1, 0xc2ffff),
            WATER = new Ramp(0x203e69, 0x296bb6, 0x4eb4f4, 0xafeeff),
            JADE = new Ramp(0x155250, 0x1e9685, 0x57dfad, 0xc0ffd7),
            LEAF = new Ramp(0x2d5338, 0x539b47, 0x98d658, 0xe5ff9b),
            BRASS = new Ramp(0x6b3923, 0xb06b35, 0xedae51, 0xffeb93),
            HOT = new Ramp(0x7e2c25, 0xd04822, 0xff862d, 0xffe174),
            RED = new Ramp(0x661f36, 0xb43341, 0xf4554a, 0xffb380),
            VIOLET = new Ramp(0x49265e, 0x854da9, 0xde74ef, 0xffcff6),
            COIL = new Ramp(0x632f2b, 0xab5231, 0xe7894f, 0xffcd8c),
            METAL = new Ramp(DEEP, STEEL, GREY, SILVER),
            STEAM = new Ramp(0x394e60, 0x7097b2, 0xafdaeb, 0xf3ffff);

    final BufferedImage sheet;
    final String id;
    final int face, t, stroke;
    final boolean on;
    final Ramp color;

    MachineSprites(BufferedImage sheet, String id, int face, boolean active, int frame) {
        this.sheet = sheet;
        this.id = id;
        this.face = face;
        on = active;
        t = frame;
        stroke = new int[] {0, 1, 2, 3, 3, 2, 1, 0}[t];
        color =
                switch (id) {
                    case "extractor",
                            "chemical_reaction_pool",
                            "canner",
                            "solar_distiller",
                            "recycler",
                            "fluid_recycler",
                            "fluid_spreader",
                            "water_kinetic_generator" ->
                            JADE;
                    case "ore_washing_plant",
                            "pump",
                            "water_generator",
                            "fluid_bottler",
                            "rci_lzh",
                            "fluid_regulator",
                            "solar_generator" ->
                            WATER;
                    case "crop_harvester",
                            "cropmatron",
                            "terraformer",
                            "fermenter",
                            "nuclear_reactor",
                            "rt_generator",
                            "classic_mass_fabricator" ->
                            LEAF;
                    case "electric_furnace",
                            "alloy_furnace",
                            "geo_generator",
                            "induction_furnace",
                            "centrifuge",
                            "heated_chemical_reaction_pool",
                            "blast_furnace",
                            "generator",
                            "iron_furnace",
                            "coke_kiln",
                            "stirling_generator",
                            "electric_heat_generator",
                            "fluid_heat_generator",
                            "rt_heat_generator",
                            "solid_heat_generator",
                            "liquid_heat_exchanger" ->
                            HOT;
                    case "mass_fabricator",
                            "matter_generator",
                            "replicator",
                            "uu_assembly_bench",
                            "pattern_storage",
                            "creative_generator" ->
                            VIOLET;
                    case "magnetizer", "rci_rsh", "compressor", "solid_canner" -> RED;
                    case "electric_kinetic_generator",
                            "metal_former",
                            "stirling_kinetic_generator" ->
                            COIL;
                    case "macerator",
                            "personal_chest",
                            "block_cutter",
                            "miner",
                            "semifluid_generator",
                            "classic_canner",
                            "manual_kinetic_generator",
                            "trade_o_mat",
                            "industrial_workbench" ->
                            BRASS;
                    case "steam_generator", "steam_repressurizer", "steam_kinetic_generator" ->
                            STEAM;
                    default -> ICE;
                };
    }

    boolean is(String... names) {
        for (var name : names) if (name.equals(id)) return true;
        return false;
    }

    void p(int x, int y, int rgb) {
        if (x < 0 || x >= 16 || y < 0 || y >= 16)
            throw new IllegalArgumentException(id + " " + x + "," + y);
        sheet.setRGB(x, y + t * 16, rgb);
    }

    void box(int x, int y, int w, int h, int c) {
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) p(x + i, y + j, c);
    }

    void bevel(int x, int y, int w, int h, int hi, int base, int low) {
        box(x, y, w, h, low);
        box(x, y, w - 1, h - 1, hi);
        box(x + 1, y + 1, w - 2, h - 2, base);
    }

    void recess(int x, int y, int w, int h) {
        bevel(x, y, w, h, BLACK, INK, GREY);
        box(x + 1, y + 1, w - 2, 1, 0x16212e);
        p(x + w - 1, y, STEEL);
        p(x, y + h - 1, DEEP);
    }

    void stamp(int x, int y, String... rows) {
        for (int j = 0; j < rows.length; j++)
            for (int i = 0; i < rows[j].length(); i++) {
                char ch = rows[j].charAt(i);
                if (ch != '.')
                    p(
                            x + i,
                            y + j,
                            switch (ch) {
                                case '#' -> BLACK;
                                case ':' -> INK;
                                case 'o' -> DEEP;
                                case 's' -> STEEL;
                                case 'm' -> GREY;
                                case 'a' -> SILVER;
                                case 'w' -> WHITE;
                                case '1' -> color.dark;
                                case '2' -> color.mid;
                                case '3' -> color.main;
                                case '4' -> color.light;
                                default -> throw new IllegalArgumentException(rows[j]);
                            });
            }
    }

    // Cold rolled steel, graphite for hot machinery, inset corners with a bolt and a lit edge.
    void shell() {
        boolean dark =
                id.contains("kinetic")
                        || id.contains("heat_generator")
                        || is(
                                "blast_furnace",
                                "steam_generator",
                                "liquid_heat_exchanger",
                                "condenser");
        boolean advanced =
                is(
                        "centrifuge",
                        "alloy_furnace",
                        "induction_furnace",
                        "advanced_miner",
                        "replicator",
                        "matter_generator",
                        "mass_fabricator",
                        "classic_mass_fabricator",
                        "uu_scanner",
                        "pattern_storage",
                        "nuclear_reactor",
                        "reactor_chamber",
                        "rt_generator",
                        "teleporter");
        int hi = dark ? 0xc1b9b8 : advanced ? 0xb9cee6 : 0xd9e6ef;
        int body = dark ? 0x827981 : advanced ? 0x72869f : 0x9aabbc;
        int edge = dark ? 0x514852 : advanced ? 0x40526b : 0x65778b;
        int rim = dark ? 0x2c252e : advanced ? 0x273348 : 0x344257;
        box(0, 0, 16, 16, rim);
        bevel(1, 1, 14, 14, hi, body, edge);
        box(2, 2, 12, 1, (body + 0x0c0c0c));
        box(2, 13, 12, 1, body - 0x0f0f0f);
        for (int u : new int[] {1, 13})
            for (int v : new int[] {1, 13}) {
                box(u, v, 2, 2, edge);
                p(u, v, hi);
                p(u + 1, v + 1, rim);
            }
        for (int i = 0; i < 2; i++) {
            int x = 3 + i * 8;
            box(x, 0, 2, 1, edge);
            box(x, 15, 2, 1, BLACK);
        }
    }

    void indicator(int x, int y) {
        box(x, y, 4, 2, INK);
        box(x + 1, y, 2, 1, on ? JADE.light : color.mid);
        box(x + 1, y + 1, 2, 1, on ? JADE.mid : color.dark);
    }

    void vents(int x, int y, int w, int n) {
        for (int row = 0; row < n; row++) {
            box(x, y + row * 2, w, 1, INK);
            box(x + 1, y + row * 2, w - 2, 1, BLACK);
            box(x, y + row * 2 + 1, w, 1, GREY);
        }
    }

    // Circular inspection windows. Integral diameters keep the rim symmetric.
    void disk(double x, double y, double radius, int c) {
        for (int j = 0; j < 16; j++)
            for (int i = 0; i < 16; i++) if (Math.hypot(i - x, j - y) <= radius) p(i, j, c);
    }

    void port() {
        disk(7.5, 7.5, 6.5, INK);
        disk(7.5, 8, 5.9, SILVER);
        disk(7.5, 7, 5.9, STEEL);
        disk(7.5, 7.5, 5.2, BLACK);
        disk(7.5, 7.5, 4.4, INK);
    }

    // Single blade pitch per eight frames. The marked tips give a direction even at mip level 1.
    void rotor(int blades, double radius, Ramp paint, boolean curved) {
        double pitch = 2 * Math.PI / blades;
        for (int y = 2; y < 14; y++)
            for (int x = 2; x < 14; x++) {
                double r = Math.hypot(x - 7.5, y - 7.5);
                if (r > radius || r < 1.4) continue;
                double phase =
                        (Math.atan2(y - 7.5, x - 7.5) + (curved ? 0.13 * r : 0)) / pitch - t / 8.0;
                phase -= Math.floor(phase);
                if (phase < 0.56) {
                    int blade = phase < 0.2 ? SILVER : STEEL;
                    if (r > radius - 1.2) blade = on ? paint.light : paint.main;
                    else if (on && phase >= 0.2) blade = paint.mid;
                    p(x, y, blade);
                }
            }
        disk(7.5, 7.5, 2, BLACK);
        bevel(6, 6, 4, 4, SILVER, DEEP, STEEL);
        box(7, 7, 2, 2, on ? paint.main : GREY);
        p(7, 7, WHITE);
    }

    void belt(int x, int y, int w) {
        box(x, y, w, 2, BLACK);
        for (int i = 0; i < w; i++) {
            p(x + i, y, ((i - t) & 3) < 2 ? SILVER : STEEL);
            if (((i - t) & 3) == 1) p(x + i, y + 1, on ? color.main : GREY);
        }
    }

    void crusher() {
        recess(2, 3, 12, 10);
        box(3, 3, 10, 1, STEEL);
        for (int i = 0; i < 4; i++) {
            int h = (i + t) % 4;
            int left = 3 + i, right = 12 - i;
            for (int x : new int[] {left, right}) {
                box(x, 6, 1, 4, h % 2 == 0 ? GREY : DEEP);
                box(x, 5 + h % 2, 1, 2, h % 2 == 0 ? WHITE : SILVER);
                p(x, 9 - h % 2, h % 2 == 0 ? STEEL : GREY);
            }
        }
        box(7, 6, 2, 3, BLACK);
        if (on) {
            for (int i = 0; i < 3; i++) {
                int q = (t + 3 * i) % 8;
                p(4 + q, 10 + (q % 2), (q & 2) == 0 ? color.light : color.main);
            }
            int y = 4 + (t % 4);
            box(7, y, 2, 1, color.main);
            p(7, y - 1, color.light);
        }
        box(4, 12, 8, 2, INK);
        box(5, 12, 6, 1, on ? BRASS.main : STEEL);
        for (int x : new int[] {3, 10}) stamp(x, 2, "33#", "2##");
    }

    void press() {
        recess(2, 2, 12, 12);
        for (int x : new int[] {3, 12}) {
            box(x, 3, 1, 9, STEEL);
            box(x, 3, 1, 4, SILVER);
            p(x, 8, BRASS.main);
        }
        int y = 5 + stroke;
        box(6, 3, 4, y - 2, STEEL);
        box(7, 3, 1, y - 2, WHITE);
        box(4, y, 8, 3, BLACK);
        box(4, y, 8, 1, SILVER);
        box(4, y + 1, 8, 1, STEEL);
        box(5, y + 1, 6, 1, color.mid);
        box(6, y + 1, 3, 1, on ? RED.light : RED.main);
        if (on) {
            box(6, y + 3, 4, 9 - y, BRASS.mid);
            box(6, y + 3, 4, 1, BRASS.light);
        }
        box(4, 11, 8, 2, STEEL);
        box(4, 11, 8, 1, SILVER);
        // Hydraulic pressure climbs on the downstroke and vents on the return.
        box(4, 13, 8, 1, INK);
        if (on) box(4, 13, t < 4 ? 2 * t + 1 : 16 - 2 * t, 1, BRASS.main);
    }

    void washer() {
        port();
        disk(7.5, 7.5, 4.6, WATER.dark);
        for (int x = 4; x <= 11; x++) {
            int y = 8 + (on ? new int[] {0, 0, 1, 1, 0, 0, -1, -1}[(x + t) % 8] : 0);
            box(x, y, 1, (x == 4 || x == 11 ? 10 : 11) - y, on ? WATER.mid : ICE.dark);
            p(x, y, on ? ICE.main : WATER.mid);
        }
        if (on)
            for (int i = 0; i < 4; i++)
                p(5 + ((i * 3 + t / 2) % 6), 10 - (t + 2 * i) % 6, i == 1 ? BRASS.main : ICE.light);
        stamp(5, 4, ".aw...", "w.....", "a.....");
        box(12, 6, 2, 4, STEEL);
        box(12, 7, 1, 2, SILVER);
        indicator(6, 13);
    }

    void spin() {
        port();
        disk(7.5, 7.5, 5.1, on ? HOT.dark : INK);
        rotor(4, 4.9, HOT, true);
        for (int i = 0; i < 3; i++) {
            box(2, 5 + 2 * i, 1, 2, BLACK);
            box(13, 5 + 2 * i, 1, 2, BLACK);
            for (int x : new int[] {2, 13})
                p(x, 5 + 2 * i, on ? ((i + t) % 4 == 0 ? HOT.light : HOT.main) : COIL.mid);
        }
        indicator(6, 13);
    }

    void rollingMill() {
        recess(2, 3, 12, 10);
        for (int x : new int[] {3, 9}) {
            int d = x == 3 ? t : -t;
            box(x, 4, 4, 8, COIL.dark);
            box(x + 1, 4, 2, 8, COIL.main);
            for (int i = 0; i < 4; i++) {
                box(
                        x + i,
                        4,
                        1,
                        8,
                        switch ((i + d) & 3) {
                            case 0 -> COIL.light;
                            case 1 -> COIL.main;
                            case 2 -> COIL.mid;
                            default -> COIL.dark;
                        });
            }
            box(x, 4, 4, 1, SILVER);
            box(x, 11, 4, 1, STEEL);
        }
        box(7, 2, 2, 12, BLACK);
        box(7, 3, 2, 10, on ? BRASS.main : STEEL);
        if (on) box(7, 3 + t, 2, 2, WHITE);
        for (int x : new int[] {4, 10}) box(x, 13, 2, 1, COIL.mid);
    }

    void cutter() {
        recess(2, 2, 12, 12);
        disk(7.5, 7.5, 4.5, SILVER);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 4 * (i + t / 8.0);
            int x = (int) Math.round(7.5 + 4.8 * Math.cos(a)),
                    y = (int) Math.round(7.5 + 4.8 * Math.sin(a));
            p(x, y, WHITE);
            p(
                    (int) Math.round(7.5 + 3.5 * Math.cos(a)),
                    (int) Math.round(7.5 + 3.5 * Math.sin(a)),
                    GREY);
        }
        disk(7.5, 7.5, 2.5, STEEL);
        box(7, 7, 2, 2, BLACK);
        box(3, 11, 10, 1, COIL.dark);
        belt(3, 12, 10);
        if (on)
            for (int i = 0; i < 3; i++)
                p(9 + (i + t) % 4, 10 - ((t + 2 * i) % 3), i == 0 ? WHITE : HOT.light);
    }

    // Fire front has low embers and two offset tongues. The grate above it stays still.
    void fire(int x, int bottom, int w, int h) {
        box(x, bottom - h + 1, w, h, BLACK);
        for (int i = 0; i < w; i++) {
            int flicker = new int[] {1, 2, 4, 2, 3, 5, 2, 1}[(t + i) % 8];
            int height = on ? Math.min(h, 1 + ((i % 3 == 1 ? 2 : 0) + flicker) * h / 8) : 1;
            for (int j = 0; j < height; j++) {
                int c = j == height - 1 ? HOT.mid : j == 0 ? HOT.light : HOT.main;
                p(x + i, bottom - j, on ? c : (i % 3 == 1 ? DEEP : INK));
            }
            if (on && (t + 3 * i) % 7 == 1 && height < h - 1)
                p(x + i, bottom - height - 1, HOT.main);
        }
    }

    // Three feeder chutes pour into a single refractory crucible.
    void alloyFurnace() {
        recess(2, 2, 12, 12);
        for (int i = 0; i < 3; i++) {
            int x = 4 + i * 3;
            box(x, 3, 2, 2, COIL.mid);
            box(x, 3, 2, 1, COIL.light);
            int drop = (t + i * 3) % 8;
            if (on && drop < 4) {
                p(x, 5 + drop, HOT.main);
                p(x + 1, 5 + drop, HOT.light);
            }
        }
        box(3, 8, 10, 1, on ? HOT.main : GREY);
        box(4, 9, 8, 2, on ? HOT.mid : STEEL);
        box(5, 11, 6, 1, on ? HOT.dark : DEEP);
        if (on) {
            p(4 + t, 8, WHITE);
            p(4 + (t + 3) % 8, 9, HOT.light);
        }
        box(6, 12, 4, 1, COIL.mid);
        p(4, 9, SILVER);
        p(11, 9, SILVER);
    }

    void furnace() {
        boolean iron = is("iron_furnace"), induction = is("induction_furnace");
        if (is("generator", "solid_heat_generator")) {
            recess(2, 2, 12, 9);
            fire(3, 9, 10, 6);
            for (int x = 4; x < 13; x += 3) box(x, 4, 1, 6, DEEP);
            vents(3, 11, 6, 2);
            indicator(9, 12);
            return;
        }
        if (induction) {
            for (int y : new int[] {3, 8}) {
                recess(2, y, 12, 5);
                for (int i = 0; i < 10; i++) {
                    int coil = (i + t + y) % 8;
                    box(i + 3, y + 1, 1, 2, on ? (coil == 0 ? HOT.light : HOT.mid) : COIL.dark);
                    p(i + 3, y + 2, on ? (coil == 1 ? HOT.light : HOT.main) : INK);
                }
            }
            indicator(6, 13);
            return;
        }
        recess(2, 2, 12, 5);
        box(4, 4, 8, 1, on ? HOT.mid : STEEL);
        if (on) box(4 + t, 4, 2, 1, HOT.light);
        if (!iron) {
            box(2, 7, 12, 1, DEEP);
            for (int i = 0; i < 4; i++) {
                int x = 4 + i * 2;
                box(x, 8, 1, 5, on ? HOT.mid : DEEP);
                p(x, 9 + ((i + t) % 4), on ? HOT.light : STEEL);
            }
            box(3, 13, 10, 1, INK);
            indicator(10, 4);
        } else {
            recess(2, 7, 12, 7);
            fire(3, 12, 10, 5);
            box(4, 6, 8, 1, WHITE);
        }
    }

    void shredder() {
        recess(2, 3, 12, 11);
        stamp(4, 2, "....33..", "3233333.", "....33..");
        box(3, 5, 10, 1, JADE.dark);
        belt(3, 6, 10);
        for (int i = 0; i < 5; i++) {
            int x = 3 + 2 * i;
            box(x, 8, 1, 2, STEEL);
            p(x, 8 + (i + t) % 2, WHITE);
            p(x + 1, 9 - (i + t) % 2, JADE.mid);
        }
        if (on) {
            box(3 + t, 4, 3, 2, COIL.mid);
            p(4 + t, 4, COIL.light);
            for (int i = 0; i < 3; i++) p(4 + 3 * i, 10 + (t + i) % 3, JADE.light);
        }
        box(4, 12, 8, 1, JADE.mid);
    }

    void fluidShredder() {
        recess(2, 3, 12, 11);
        stamp(4, 2, "....33..", "3233333.", "....33..");
        p(3, 3, SILVER);
        p(12, 3, SILVER);
        p(3, 4, WATER.main);
        p(12, 4, WATER.main);
        box(3, 5, 10, 6, INK);
        for (int x = 3; x <= 12; x++) {
            int crest = on ? new int[] {0, 0, 1, 1, 0, 0, -1, -1}[(x + t) & 7] : 0;
            int topY = 6 + (crest < 0 ? -1 : 0);
            box(x, topY, 1, 11 - topY, on ? WATER.mid : WATER.dark);
            p(x, topY, on ? (crest < 0 ? ICE.light : ICE.main) : WATER.mid);
        }
        p(3, 5, SILVER);
        p(3, 6, WHITE);
        p(12, 7, STEEL);
        for (int i = 0; i < 5; i++) {
            int x = 3 + 2 * i;
            box(x, 8, 1, 2, STEEL);
            p(x, 8 + ((i + t) & 1), WHITE);
            p(x + 1, 9 - ((i + t) & 1), on ? JADE.main : JADE.mid);
        }
        if (on) {
            p(3 + t, 6, WHITE);
            p(3 + ((t + 4) & 7), 7, ICE.light);
            p(3 + ((t * 2) % 10), 8, JADE.light);
            for (int i = 0; i < 3; i++) {
                p(4 + 3 * i, 10 + ((t + i) & 1), i == (t % 3) ? ICE.light : JADE.light);
            }
        }
        box(3, 11, 10, 1, INK);
        if (on) {
            p(3 + t, 11, JADE.light);
            p(12 - t, 11, ICE.main);
        }
        box(4, 12, 8, 1, JADE.mid);
        if (on) p(4 + t, 12, JADE.light);
    }

    void spout() {
        boolean bottle = is("fluid_bottler"), extract = is("extractor");
        boolean solid = is("solid_canner"), classic = is("classic_canner");
        recess(2, 2, 12, 12);
        if (extract) {
            for (int x : new int[] {4, 9}) {
                bevel(x, 3, 3, 5, SILVER, STEEL, DEEP);
                box(x + 1, 4, 1, 3, JADE.mid);
                box(x + 1, 7, 1, 2, GREY);
                if (on) p(x + 1, 8 + (t + x) % 4, JADE.light);
            }
            box(3, 11, 10, 2, JADE.dark);
            box(3, 11, 10, 1, on ? JADE.main : JADE.mid);
            if (on) p(4 + t, 11, JADE.light);
            box(3, 5, 10, 1, GREY);
            return;
        }
        if (classic) {
            for (int x : new int[] {3, 9}) {
                box(x, 3, 4, 1, SILVER);
                box(x + 1, 4, 2, 1, STEEL);
                if (on) p(x + 1, 5 + (x + t) % 3, BRASS.light);
                bevel(x, 8, 4, 4, BRASS.light, BRASS.mid, BRASS.dark);
            }
            belt(3, 12, 10);
            return;
        }
        bevel(5, 2, 6, 3, SILVER, STEEL, DEEP);
        box(7, 4, 2, 2, solid ? RED.main : GREY);
        if (solid) {
            box(7, 4, 2, 1 + stroke, SILVER);
            box(5, 4 + stroke, 6, 1, RED.main);
        } else if (on) box(7, 6, 2, 1 + t % 3, color.light);
        if (bottle) {
            stamp(5, 6, ".awwa.", ".a..m.", "wa..am", "w....m", "a....m", "maaaam");
        } else {
            bevel(5, 7, 6, 5, WHITE, SILVER, STEEL);
            box(6, 8, 4, 3, INK);
        }
        int h = on ? 1 + (t / 2) % 3 : 1;
        box(6, 11 - h, 4, h, on ? color.main : color.mid);
        p(6, 11 - h, color.light);
        belt(3, 12, 10);
        box(12, 4, 1, 6, DEEP);
        box(12, 10 - h, 1, h, on ? JADE.main : color.mid);
    }

    void vat() {
        boolean heat = is("heated_chemical_reaction_pool");
        if (face == UP) {
            port();
            disk(7.5, 7.5, 4.4, color.dark);
            if (on) rotor(2, 4.3, color, true);
            box(7, 2, 2, 5, SILVER);
            box(7, 10, 2, 4, GREY);
            box(6, 6, 4, 4, DEEP);
            box(7, 7, 2, 2, BRASS.main);
            return;
        }
        recess(2, 3, 12, 10);
        box(5, 2, 6, 2, STEEL);
        box(7, 3, 2, 4, COIL.main);
        box(3, 7, 10, 5, color.dark);
        box(3, 7, 10, 1, on ? color.light : color.main);
        if (on)
            for (int i = 0; i < 5; i++) {
                int x = 3 + (2 * i + t / 2) % 10, y = 11 - (t + 3 * i) % 7;
                p(x, y, (i & 1) == 0 ? color.light : color.main);
                if (i == 2) p(x, Math.min(11, y + 1), color.mid);
            }
        stamp(3, 4, ".aw", "a..", "m..");
        if (heat) {
            for (int i = 0; i < 5; i++)
                box(3 + i * 2, 12, 1, 2, on ? ((i + t) % 3 == 0 ? HOT.light : HOT.main) : COIL.mid);
        } else indicator(6, 12);
    }

    void electrodes() {
        boolean classic = is("classic_electrolyzer");
        recess(2, 2, 12, 12);
        for (int x : new int[] {3, 9}) {
            Ramp r = x == 3 ? WATER : classic ? JADE : ICE;
            box(x, 5, 4, 7, r.dark);
            box(x, 5, 4, 1, on ? r.main : r.mid);
            box(x + 1, 3, 2, 6, x == 3 ? COIL.main : SILVER);
            box(x + 1, 7, 2, 2, on ? r.light : STEEL);
            if (on) {
                p(x, 11 - (x + t) % 8, r.light);
                p(x + 3, 11 - (x + 3 + t) % 7, r.main);
            }
            box(x, 12, 4, 1, r.mid);
        }
        box(7, 2, 2, 12, classic ? STEEL : COIL.dark);
        if (classic) stamp(6, 5, "..44", ".43.", "4333", "..3.", ".3..");
    }

    void heatPort() {
        // The orange square marks the coupling, including when the source is cold.
        recess(2, 2, 12, 12);
        bevel(4, 4, 8, 8, COIL.main, COIL.mid, COIL.dark);
        bevel(5, 5, 6, 6, on ? HOT.light : COIL.light, on ? HOT.main : COIL.mid, HOT.dark);
        box(6, 6, 4, 4, on ? HOT.light : COIL.dark);
        box(7, 7, 2, 2, on ? WHITE : COIL.main);
        for (int x : new int[] {3, 12})
            for (int j = 0; j < 4; j++)
                box(x, 4 + 2 * j, 1, 1, on ? (j == (t / 2) ? HOT.light : HOT.mid) : GREY);
        if (on) {
            box(4 + t, 3, 1, 1, HOT.light);
            box(11 - t, 12, 1, 1, HOT.light);
        }
        switch (id) {
            case "electric_heat_generator" -> stamp(5, 1, "33#33#", "2#32#3");
            case "solid_heat_generator" -> stamp(5, 1, "ssssa#", "s##ss#");
            case "stirling_generator" -> stamp(5, 1, "aassaa", "s#mm#s");
            case "steam_generator" -> {
                box(5, 1, 6, 2, STEAM.dark);
                box(6, 1, 4, 1, STEAM.main);
            }
            case "blast_furnace" -> {
                hazard(1);
                box(4, 13, 8, 1, INK);
                for (int i = 0; i < 4; i++) p(4 + 2 * i, 13, on ? HOT.main : COIL.mid);
            }
            case "fermenter" -> stamp(5, 1, "..43.3", "..333.");
            case "liquid_heat_exchanger" -> {
                box(5, 1, 3, 2, WATER.main);
                box(8, 1, 3, 2, HOT.main);
            }
            case "fluid_heat_generator" -> {
                box(6, 1, 4, 2, WATER.mid);
                box(7, 1, 2, 1, ICE.light);
            }
            case "rt_heat_generator" -> {
                box(4, 1, 8, 2, INK);
                for (int i = 0; i < 3; i++) box(5 + 2 * i, 1, 1, 2, BRASS.main);
                box(6, 13, 4, 1, LEAF.mid);
            }
        }
    }

    void hazard(int y) {
        for (int i = 0; i < 10; i++) {
            p(i + 3, y, (i & 3) < 2 ? BRASS.light : BLACK);
            p(i + 3, y + 1, ((i + 1) & 3) < 2 ? BRASS.main : INK);
        }
    }

    void columns(Ramp a, Ramp b) {
        recess(2, 2, 12, 12);
        for (int x : new int[] {4, 9}) {
            Ramp r = x == 4 ? a : b;
            bevel(x - 1, 3, 5, 10, STEEL, BLACK, DEEP);
            box(x, 4, 3, 8, r.dark);
            box(x, 4, 1, 8, on ? r.main : r.mid);
            if (on)
                for (int i = 0; i < 8; i++) {
                    int q = (i + (x == 4 ? t : -t)) & 7;
                    p(x + 1, 4 + i, q == 1 ? r.light : q < 4 ? r.main : r.mid);
                    if (q == 4 || q == 6) p(x + 2, 4 + i, r.light);
                }
            box(x - 1, 3, 4, 1, SILVER);
            box(x - 1, 12, 4, 1, GREY);
        }
        box(2, 7, 12, 2, DEEP);
        box(3, 7, 10, 1, GREY);
        indicator(6, 7);
    }

    void boiler() {
        boolean steam = is("steam_generator", "steam_repressurizer");
        recess(2, 2, 12, 12);
        if (steam) {
            disk(7.5, 6.5, 4, STEEL);
            disk(7.5, 6.5, 3, STEAM.light);
            box(5, 5, 1, 1, WATER.mid);
            box(10, 5, 1, 1, RED.mid);
            box(7, 7, 2, 1, INK);
            int dx = on ? stroke - 1 : -2;
            p(7 + dx, 5, RED.mid);
            p(7 + dx / 2, 6, RED.mid);
            if (is("steam_repressurizer")) {
                box(3, 10, 10, 3, STEEL);
                if (on) box(4 + t, 13, 1, 1, ICE.light);
                box(3 + stroke, 10, 2, 3, STEAM.main);
                box(11 - stroke, 10, 2, 3, STEAM.main);
            } else fire(3, 12, 10, 3);
        } else {
            for (int y : new int[] {4, 7, 10}) {
                box(3, y, 10, 2, WATER.dark);
                box(3, y, 10, 1, on ? ICE.main : STEAM.mid);
                if (on) box(3 + ((y + t) & 7), y, 2, 1, WHITE);
            }
            box(3, 4, 1, 4, SILVER);
            box(12, 7, 1, 4, SILVER);
            if (on) p(7, 11 + (t % 3), ICE.light);
        }
    }

    void motor() {
        port();
        if (is("manual_kinetic_generator")) {
            disk(7.5, 7.5, 2, STEEL);
            double a = Math.PI * t / 4 - 2.4;
            for (int i = 0; i <= 9; i++) {
                int x = (int) Math.round(7.5 + i * .5 * Math.cos(a)),
                        y = (int) Math.round(7.5 + i * .5 * Math.sin(a));
                disk(x, y, i > 7 ? 1.2 : 0.8, i > 7 ? BRASS.main : SILVER);
            }
            return;
        }
        if (is("kinetic_transmitter")) {
            boolean input = face == FRONT;
            Ramp paint = input ? COIL : ICE;
            rotor(4, 4.9, paint, true);
            for (int x : new int[] {3, 11})
                for (int y : new int[] {3, 11}) bevel(x, y, 2, 2, SILVER, STEEL, INK);
            box(7, 7, 2, 2, on ? paint.light : paint.main);
            p(7, 7, WHITE);
            int mark = on ? paint.light : paint.main;
            if (input) {
                box(6, 1, 4, 1, mark);
                box(6, 14, 4, 1, mark);
                box(1, 6, 1, 4, mark);
                box(14, 6, 1, 4, mark);
            } else {
                box(7, 1, 2, 1, mark);
                box(7, 14, 2, 1, mark);
                box(1, 7, 1, 2, mark);
                box(14, 7, 1, 2, mark);
            }
            return;
        }
        boolean wind = id.startsWith("wind_"), water = id.startsWith("water_");
        if (is("pump")) {
            disk(7.5, 7.5, 4.5, WATER.dark);
            rotor(5, 4.7, ICE, true);
            for (int x : new int[] {3, 11}) {
                box(x, 3, 2, 2, WATER.mid);
                box(x, 11, 2, 2, WATER.mid);
            }
            return;
        }
        if (water) disk(7.5, 7.5, 4.6, WATER.dark);
        rotor(wind ? 3 : water ? 6 : is("steam_kinetic_generator") ? 8 : 4, 4.9, color, !water);
        if (id.contains("kinetic")) {
            // Square keyed shaft. Keep the same corner keys in both states.
            for (int x : new int[] {3, 11})
                for (int y : new int[] {3, 11}) bevel(x, y, 2, 2, SILVER, STEEL, INK);
        }
        if (water) stamp(5, 11, "3..3..", "133133");
        if (wind) stamp(5, 2, ".4433.", "3...33");
        if (is("electric_kinetic_generator"))
            for (int x : new int[] {2, 13}) for (int i = 0; i < 4; i++) p(x, 4 + i * 2, COIL.main);
        if (is("stirling_kinetic_generator")) box(6, 13, 4, 1, HOT.main);
        if (is("steam_kinetic_generator")) box(6, 13, 4, 1, ICE.main);
    }

    void solar() {
        if (face == UP) {
            for (int j = 0; j < 3; j++)
                for (int i = 0; i < 3; i++) {
                    int x = 2 + i * 4, y = 2 + j * 4;
                    box(x, y, 4, 4, 0x15213e);
                    box(x, y, 3, 3, 0x27437e);
                    box(x, y, 3, 1, 0x426abc);
                    p(x, y, 0x839ed7);
                    if (on && (t + i + 2 * j) % 8 < 2) {
                        box(x + 1, y, 1, 3, 0x5b8ad4);
                        p(x + 1, y, ICE.light);
                    }
                }
        } else {
            box(1, 1, 14, 3, 0x1b325f);
            box(1, 1, 14, 1, 0x5a80bf);
            for (int x = 3; x < 14; x += 4) box(x, 1, 1, 3, STEEL);
            if (is("solar_distiller")) {
                recess(2, 4, 12, 10);
                box(3, 10, 10, 3, WATER.dark);
                box(3, 10, 10, 1, on ? ICE.main : ICE.mid);
                stamp(4, 5, ".aw...aw", "a....a..");
                if (on) {
                    for (int i = 0; i < 3; i++) p(5 + 3 * i, 6 + (t + 2 * i) % 5, ICE.light);
                    box(3 + t, 10, 3, 1, ICE.light);
                }
            } else {
                vents(4, 9, 8, 2);
                box(3, 5, 10, 3, DEEP);
                box(4, 6, 8, 1, on ? BRASS.main : BRASS.dark);
                if (on) {
                    p(4 + t, 6, BRASS.light);
                    box(3 + t, 1, 3, 1, STEAM.main);
                    p(4 + t, 2, ICE.mid);
                }
            }
        }
    }

    void oreDrill() {
        if (is("advanced_miner") && face != DOWN) {
            port();
            disk(7.5, 7.5, 4.7, JADE.dark);
            box(3, 7, 10, 1, INK);
            box(7, 3, 1, 10, INK);
            p(5, 5, JADE.main);
            p(10, 8, BRASS.light);
            p(7, 11, ICE.main);
            if (on)
                for (int i = 0; i < 9; i++) {
                    double a = t * Math.PI / 4;
                    p(
                            (int) Math.round(7.5 + i * .55 * Math.cos(a)),
                            (int) Math.round(7.5 + i * .55 * Math.sin(a)),
                            JADE.light);
                }
        } else if (face == DOWN) {
            port();
            rotor(3, 4.4, color, true);
        } else {
            recess(2, 2, 12, 12);
            for (int x : new int[] {3, 11}) {
                box(x, 3, 2, 9, STEEL);
                for (int i = 0; i < 4; i++) p(x, 3 + 2 * i, GREY);
            }
            box(6, 2, 4, 8, STEEL);
            for (int j = 0; j < 8; j++)
                for (int i = 0; i < 4; i++) {
                    int s = (i + j - t) & 3;
                    p(i + 6, j + 2, s == 0 ? WHITE : s == 1 ? SILVER : s == 2 ? STEEL : DEEP);
                }
            stamp(5, 9, "433332", ".4332.", "..32..");
            if (on) p(4 + t, 12 - t % 2, BRASS.light);
        }
        hazard(1);
    }

    void field() {
        boolean farm = is("crop_harvester"), water = is("cropmatron");
        recess(2, 2, 12, 12);
        if (face == UP) {
            for (int x = 4; x <= 10; x += 3) {
                box(x, 3, 2, 10, BRASS.dark);
                for (int i = 0; i < 3; i++) {
                    box(x, 4 + 3 * i, 2, 1, LEAF.mid);
                    p(x, 3 + 3 * i, LEAF.main);
                }
            }
            box(3, 3 + t, 10, 2, water ? ICE.main : SILVER);
            box(4, 4 + t, 8, 1, water ? WATER.mid : STEEL);
            return;
        }
        if (farm) {
            for (int x = 4; x <= 11; x += 3) {
                box(x, 5, 1, 7, LEAF.mid);
                stamp(x - 1, 3, ".4.", "343", ".3.");
            }
            belt(3, 11, 10);
            box(3 + stroke, 8, 7, 2, SILVER);
            for (int j = 0; j < 4; j++) p(3 + stroke + 2 * j, 7, WHITE);
        } else if (water) {
            stamp(4, 3, "msmaamsm", ".maaaam.", "...ss...");
            if (on) {
                for (int j = 0; j < 4; j++) p(4 + 2 * j, 6 + (t + j) % 5, ICE.light);
                p(4 + t, 3, ICE.light);
            }
            stamp(5, 9, "43...3", ".33134", "..33..", "..2...");
        } else {
            stamp(
                    4,
                    4,
                    "..3333..",
                    ".344433.",
                    "33344333",
                    ".333333.",
                    "..2332..",
                    "...22...",
                    "...22...");
            box(3, 11, 10, 2, BRASS.mid);
            box(3, 11, 10, 1, LEAF.main);
            if (on) {
                box(3, 3 + t, 10, 1, ICE.main);
                p(4 + t, 3 + t, WHITE);
            }
        }
    }

    void supplyPort() {
        boolean input = face == FRONT, item = is("weighted_item_distributor");
        Ramp pipe = item ? input ? RED : BRASS : input ? WATER : JADE;
        port();
        disk(7.5, 7.5, 4.7, pipe.mid);
        disk(7.5, 7.5, 3.5, pipe.dark);
        if (on) {
            double r = 1 + (input ? 7 - t : t) * 0.5;
            disk(7.5, 7.5, r, pipe.light);
            disk(7.5, 7.5, r - 1, pipe.mid);
        }
        if (item) {
            bevel(5, 5, 6, 6, BRASS.light, BRASS.mid, BRASS.dark);
            box(7, 5, 2, 3, SILVER);
        } else if (is("weighted_fluid_distributor")) {
            stamp(6, 5, ".aa.", ".aa.", "awwa", "aaaa", ".aa.");
        } else {
            box(6, 6, 4, 4, BLACK);
            box(7, 7, 2, 2, on ? WHITE : SILVER);
        }
        if (on) {
            // Eight positions along the pipe rim leave the input/output color unobstructed.
            int a = input ? 7 - t : t;
            box(2, 4 + a, 2, 1, pipe.light);
            box(12, 11 - a, 2, 1, pipe.light);
        }
    }

    void regulator() {
        recess(2, 2, 12, 12);
        if (is("fluid_spreader")) {
            disk(7.5, 7.5, 4.6, STEEL);
            disk(7.5, 7.5, 3.6, DEEP);
            for (int x = 6; x <= 10; x += 2)
                for (int y = 6; y <= 10; y += 2) p(x, y, on ? JADE.main : BLACK);
            for (int i = 0; i < 4; i++) {
                double a = Math.PI * .5 * i;
                double r = 3 + t % 4;
                p(
                        (int) Math.round(7.5 + r * Math.cos(a)),
                        (int) Math.round(7.5 + r * Math.sin(a)),
                        on ? JADE.light : GREY);
            }
            box(5, 2, 6, 1, LEAF.main);
            if (on) p(4 + t, 13, JADE.light);
        } else {
            bevel(4, 4, 8, 8, SILVER, STEEL, DEEP);
            box(5, 5, 6, 6, BLACK);
            box(6, 6, 4, 4, on ? WATER.main : WATER.dark);
            box(7, 7, 2, 2, on ? ICE.light : WATER.mid);
            box(3, 3 + t, 1, 3, ICE.main);
            box(12, 10 - t, 1, 3, ICE.main);
        }
    }

    void gridBench() {
        boolean uu = is("uu_assembly_bench"), auto = is("batch_crafter");
        if (face == UP) {
            recess(2, 2, 12, 12);
            for (int i = 0; i < 3; i++)
                for (int j = 0; j < 3; j++) {
                    int x = 3 + i * 4, y = 3 + j * 4;
                    bevel(x, y, 3, 3, SILVER, STEEL, DEEP);
                    box(x, y, 2, 2, (i + j) % 2 == 0 ? SILVER : GREY);
                    p(x, y, WHITE);
                    if ((on && (i + 3 * j + t) % 8 < 3) || (i == 1 && j == 1))
                        box(x, y, 2, 2, on ? color.light : color.main);
                }
        } else {
            recess(2, 3, 12, 10);
            if (uu || auto) {
                box(3, 4, 10, 1, GREY);
                box(4 + t, 4, 2, 4, SILVER);
                box(4 + t, 7, 2, 1, color.main);
                if (on) p(4 + t, 8, color.light);
                box(5, 9, 6, 2, uu ? VIOLET.mid : BRASS.mid);
                belt(3, 11, 10);
            } else {
                stamp(
                        3,
                        4,
                        ".aaaa..mm.",
                        "aaaaaa.aa.",
                        "..22...aa.",
                        "..22..#ss#",
                        "..22..#33#",
                        "..22..#33#",
                        "..11..#22#");
            }
            box(4, 2, 8, 1, color.main);
        }
    }

    void matter() {
        boolean scan = is("uu_scanner"), copy = is("replicator");
        if (scan || copy) {
            recess(2, 2, 12, 12);
            stamp(5, 5, "..44..", ".4334.", "433332", "233321", ".2221.", "..11..");
            for (int x : new int[] {3, 12}) {
                box(x, 4, 1, 8, STEEL);
                p(x, 4 + t, ICE.light);
            }
            if (on) {
                box(4, 4 + t, 8, 1, ICE.light);
                box(4, 3 + t, 8, 1, ICE.mid);
                if (copy)
                    for (int i = 0; i < 4; i++)
                        box(4 + 2 * i, 12, 1, 1, i <= (t / 2) ? VIOLET.light : VIOLET.mid);
            }
            if (scan) box(5, 2, 6, 1, ICE.main);
            else for (int x : new int[] {2, 12}) box(x, 5, 2, 6, VIOLET.mid);
        } else if (is("pattern_storage")) {
            for (int i = 0; i < 3; i++) {
                recess(2, 2 + 4 * i, 12, 4);
                box(4, 3 + 4 * i, 5, 1, SILVER);
                box(10, 3 + 4 * i, 2, 1, i == 0 ? ICE.main : STEEL);
            }
        } else {
            if (is("matter_generator")) {
                recess(2, 2, 12, 12);
                stamp(3, 3, "sm......ms", ".sa....as.", "..m....m..");
                stamp(3, 10, "..m....m..", ".sa....as.", "sm......ms");
            } else if (is("creative_generator")) {
                recess(2, 2, 12, 12);
                bevel(3, 3, 10, 10, BRASS.light, VIOLET.dark, BRASS.mid);
                stamp(4, 6, ".33..33.", "3..33..3", "3..33..3", ".33..33.");
                if (on) p(4 + t, 6 + (t % 3), WHITE);
                if (on) p(11 - t, 9 - (t % 3), VIOLET.light);
                return;
            } else {
                port();
                for (int i : new int[] {3, 12}) box(i, 5, 1, 6, color.mid);
            }
            disk(7.5, 7.5, on ? 2.4 + stroke * .5 : 3.2, color.dark);
            disk(7.5, 7.5, on ? 1.6 + stroke * .5 : 2.2, color.mid);
            box(6, 6, 4, 4, on ? color.main : color.mid);
            box(7, 7, 2, 2, on ? WHITE : color.main);
            if (on)
                for (int i = 0; i < 3; i++) {
                    double a = t * Math.PI / 4 + i * Math.PI * 2 / 3;
                    p(
                            (int) Math.round(7.5 + 4.7 * Math.cos(a)),
                            (int) Math.round(7.5 + 4.7 * Math.sin(a)),
                            color.light);
                }
        }
    }

    void storage(Ramp paint) {
        boolean pad = id.endsWith("_chargepad");
        boolean wood = paint == BRASS;
        if (wood) {
            for (int i = 0; i < 4; i++) bevel(0, 4 * i, 16, 4, 0xcf9754, 0x946034, 0x553621);
            for (int x : new int[] {1, 13}) box(x, 0, 2, 16, 0x663f27);
        } else {
            bevel(0, 0, 16, 16, paint.light, paint.main, paint.dark);
            bevel(2, 2, 12, 12, paint.mid, paint.main, paint.light);
            for (int i : new int[] {2, 12}) box(1, i, 14, 2, paint.mid);
        }
        if (pad && face == UP) {
            bevel(2, 2, 12, 12, SILVER, DEEP, INK);
            for (int i = 0; i < 3; i++) {
                int j = 3 + 2 * i;
                box(
                        j,
                        j,
                        16 - 2 * j,
                        16 - 2 * j,
                        on && i == 2 - t / 3 ? ICE.light : on ? ICE.main : ICE.mid);
                box(j + 1, j + 1, 14 - 2 * j, 14 - 2 * j, ICE.dark);
            }
            if (on) {
                p(4 + t, 1, ICE.light);
                p(11 - t, 14, ICE.light);
                p(1, 11 - t, ICE.light);
                p(14, 4 + t, ICE.light);
            }
            return;
        }
        box(0, 6, 16, 4, INK);
        box(0, 7, 16, 1, STEEL);
        // End plates and insulated ribs keep the storage tiers readable from above.
        if (!pad && (face == UP || face == DOWN)) {
            bevel(4, 3, 8, 10, paint.light, paint.mid, paint.dark);
            for (int i = 0; i < 3; i++) {
                box(5, 4 + i * 3, 6, 2, paint.dark);
                box(5, 4 + i * 3, 5, 1, paint.light);
            }
        } else if (face != FRONT) {
            for (int i : new int[] {2, 11}) {
                box(i, 5, 3, 6, DEEP);
                box(i, 5, 3, 1, SILVER);
                box(i + 1, 6, 1, 4, GREY);
            }
        }
        if (face == FRONT) {
            bevel(4, 4, 8, 8, SILVER, BLACK, STEEL);
            bevel(6, 6, 4, 4, COIL.light, COIL.main, COIL.dark);
            box(7, 7, 2, 2, WHITE);
        }
        if (pad) {
            box(3, 2, 10, 2, INK);
            box(4, 2, 8, 1, on ? ICE.main : ICE.dark);
            if (on) {
                p(4 + t, 2, ICE.light);
                box(4, 3, t + 1, 1, ICE.mid);
            }
        }
    }

    void transformer() {
        // 'active' is the selected step-up mode here, not a power-transfer signal.
        Ramp r =
                switch (id) {
                    case "lv_transformer" -> BRASS;
                    case "mv_transformer" -> METAL;
                    case "hv_transformer" -> RED;
                    default -> new Ramp(0x8f6529, 0xe8b332, 0xf9df79, 0xfffadc);
                };
        storage(r);
        if (face == FRONT) {
            box(2, 2, 12, 12, INK);
            for (int i : new int[] {3, 10})
                for (int j : new int[] {3, 10})
                    bevel(
                            i,
                            j,
                            3,
                            3,
                            on ? BRASS.light : COIL.light,
                            on ? BRASS.main : COIL.main,
                            COIL.dark);
            if (on) stamp(5, 5, "..ww..", ".wwww.", "wwwwww", "..ww..", "..ww..", "..ww..");
            else stamp(5, 5, "..ww..", "..ww..", "..ww..", "wwwwww", ".wwww.", "..ww..");
        } else {
            bevel(5, 5, 6, 6, SILVER, INK, STEEL);
            box(7, 7, 2, 2, on ? BRASS.light : COIL.main);
        }
    }

    void dispatch() {
        recess(2, 2, 12, 12);
        if (is("sorting_machine")) {
            String[] letter =
                    switch (face) {
                        case DOWN ->
                                new String[] {
                                    "3333.", "3...3", "3...3", "3...3", "3...3", "3...3", "3333."
                                };
                        case UP ->
                                new String[] {
                                    "3...3", "3...3", "3...3", "3...3", "3...3", "3...3", ".333."
                                };
                        case FRONT ->
                                new String[] {
                                    "3...3", "33..3", "33..3", "3.3.3", "3..33", "3..33", "3...3"
                                };
                        case BACK ->
                                new String[] {
                                    ".3333", "3....", "3....", ".333.", "....3", "....3", "3333."
                                };
                        case WEST ->
                                new String[] {
                                    "3...3", "3...3", "3...3", "3.3.3", "3.3.3", "33.33", "3...3"
                                };
                        default ->
                                new String[] {
                                    "33333", "3....", "3....", "3333.", "3....", "3....", "33333"
                                };
                    };
            stamp(5, 4, letter);
            belt(4, 12, 8);
            box(4, 2, 8, 1, on ? BRASS.mid : BRASS.dark);
            if (on) box(4 + t, 2, 1, 1, BRASS.light);
        } else if (is("item_buffer")) {
            bevel(4, 4, 8, 7, BRASS.light, BRASS.mid, BRASS.dark);
            box(4, 6, 8, 1, BRASS.dark);
            box(7, 6, 2, 2, SILVER);
            belt(3, 11, 10);
            if (on) p(4 + t, 9, BRASS.light);
        } else {
            bevel(3, 3, 6, 6, STEEL, ICE.dark, BLACK);
            box(10, 3, 2, 6, GREY);
            box(10, 4, 2, 3, BLACK);
            if (is("trade_o_mat")) bevel(4, 4, 4, 4, BRASS.light, BRASS.main, BRASS.mid);
            else stamp(4, 4, "..33", ".33.", "3333", "..3.", ".3..");
            box(4, 10, 8, 2, BLACK);
            box(5, 10, 6, 1, on ? JADE.main : GREY);
            if (on) {
                p(4 + t, 10, WHITE);
                box(10, 4 + t / 2, 2, 1, BRASS.light);
            }
        }
    }

    void atom() {
        if (is("nuclear_reactor") && face != UP) {
            recess(2, 4, 12, 10);
            for (int i = 0; i < 3; i++) {
                int x = 4 + i * 3;
                box(x, 5, 2, 7, on ? LEAF.mid : DEEP);
                box(x, 6, 1, 5, on ? LEAF.main : GREY);
                if (on) p(x, 5 + (i * 2 + t) % 8, LEAF.light);
            }
            hazard(2);
        } else {
            disk(7.5, 7.5, 6.4, INK);
            disk(7.5, 7.5, 5.6, BRASS.main);
            stamp(
                    3,
                    4,
                    "###....###",
                    "####..####",
                    ".##.##.##.",
                    "....##....",
                    "..........",
                    "....##....",
                    "...####...",
                    "..######..");
            if (on) {
                for (int i = 0; i < 8; i++) {
                    p(4 + i, 13, i == t ? LEAF.light : LEAF.mid);
                    p(4 + i, 2, 7 - i == t ? LEAF.light : LEAF.mid);
                }
                box(7, 6, 2, 2, LEAF.light);
            }
        }
    }

    void fieldCoil() {
        if (is("teleporter") && face == UP) {
            port();
            rotor(5, 4.7, ICE, true);
            return;
        }
        recess(2, 2, 12, 12);
        if (is("tesla_coil")) {
            for (int i = 0; i < 6; i++) {
                box(2, 2 + 2 * i, 12, 2, COIL.dark);
                box(3, 2 + 2 * i, 10, 1, COIL.main);
                box(5, 2 + 2 * i, 3, 1, COIL.light);
            }
            if (on)
                for (int i = 0; i < 12; i++) {
                    int x = 4 + new int[] {1, 2, 4, 3, 5, 6, 3, 0}[(t + i) % 8];
                    box(x, i + 2, 2, 1, ICE.light);
                    p(x + 2, i + 2, ICE.main);
                }
        } else if (is("magnetizer")) {
            stamp(
                    4,
                    4,
                    "aa....aa",
                    "aa....aa",
                    "33....33",
                    "33....33",
                    "33....33",
                    "33....33",
                    "13333331",
                    ".122221.");
            if (on) for (int x = 6; x < 10; x++) p(x, 9 - (t + x % 2) % 8, ICE.light);
        } else if (is("chunk_loader")) {
            for (int i = 0; i < 3; i++)
                for (int j = 0; j < 3; j++) {
                    int x = 4 + 3 * i, y = 4 + 3 * j;
                    box(x, y, 2, 2, on ? JADE.mid : STEEL);
                    if (on && (i + 3 * j) % 8 == t) box(x, y, 2, 2, JADE.light);
                }
            box(7, 7, 2, 2, on ? JADE.light : RED.main);
        } else {
            for (int i = 0; i < 3; i++) {
                int x = 4 + 3 * i;
                box(x, 3, 2, 10, color.dark);
                box(x, 4, 1, 8, on ? color.main : color.mid);
                if (on) box(x, 4 + ((t + 3 * i) % 8), 2, 1, color.light);
            }
            if (!is("teleporter")) for (int i = 0; i < 3; i++) box(3, 4 + 3 * i, 10, 1, STEEL);
        }
    }

    void front() {
        switch (id) {
            case "generator", "iron_furnace", "electric_furnace", "induction_furnace" -> furnace();
            case "alloy_furnace" -> alloyFurnace();
            case "macerator" -> crusher();
            case "compressor" -> press();
            case "metal_former" -> rollingMill();
            case "recycler" -> shredder();
            case "fluid_recycler" -> fluidShredder();
            case "block_cutter" -> cutter();
            case "centrifuge" -> spin();
            case "ore_washing_plant" -> washer();
            case "solid_canner", "classic_canner", "canner", "extractor", "fluid_bottler" ->
                    spout();
            case "chemical_reaction_pool", "heated_chemical_reaction_pool" -> vat();
            case "classic_electrolyzer", "electrolyzer" -> electrodes();
            case "coke_kiln" -> {
                for (int y = 0; y < 16; y += 4)
                    for (int x = 0; x < 16; x++) {
                        boolean seam = (x + y) % 8 == 0;
                        box(x, y, 1, 4, 0x785743);
                        if (!seam) {
                            p(x, y, 0xdabc96);
                            box(x, y + 1, 1, 2, 0xbc916e);
                        }
                    }
                recess(1, 3, 14, 11);
                fire(2, 12, 12, 8);
                box(2, 4, 12, 1, DEEP);
                for (int i : new int[] {2, 13}) box(i, 5, 1, 8, STEEL);
            }
            case "blast_furnace",
                    "fermenter",
                    "stirling_generator",
                    "liquid_heat_exchanger",
                    "electric_heat_generator",
                    "solid_heat_generator",
                    "rt_heat_generator",
                    "fluid_heat_generator",
                    "steam_generator" ->
                    heatPort();
            case "condenser", "steam_repressurizer" -> boiler();
            case "semifluid_generator" -> columns(BRASS, COIL);
            case "geo_generator" -> columns(HOT, HOT);
            case "water_kinetic_generator",
                    "wind_kinetic_generator",
                    "kinetic_generator",
                    "kinetic_transmitter",
                    "steam_kinetic_generator",
                    "manual_kinetic_generator",
                    "electric_kinetic_generator",
                    "stirling_kinetic_generator",
                    "water_generator",
                    "wind_generator",
                    "pump" ->
                    motor();
            case "solar_distiller", "solar_generator" -> solar();
            case "advanced_miner", "miner" -> oreDrill();
            case "crop_harvester", "cropmatron", "terraformer" -> field();
            case "weighted_item_distributor", "weighted_fluid_distributor", "fluid_distributor" ->
                    supplyPort();
            case "fluid_regulator", "fluid_spreader" -> regulator();
            case "industrial_workbench", "batch_crafter", "uu_assembly_bench" -> gridBench();
            case "classic_mass_fabricator",
                    "mass_fabricator",
                    "matter_generator",
                    "uu_scanner",
                    "replicator",
                    "pattern_storage",
                    "creative_generator" ->
                    matter();
            case "energy_o_mat", "trade_o_mat", "item_buffer", "sorting_machine" -> dispatch();
            case "nuclear_reactor", "reactor_chamber", "rt_generator" -> atom();
            case "magnetizer", "teleporter", "tesla_coil", "rci_lzh", "rci_rsh", "chunk_loader" ->
                    fieldCoil();
            default -> throw new IllegalArgumentException("Missing face " + id);
        }
    }

    void grate() {
        recess(2, 2, 12, 12);
        for (int i = 0; i < 5; i++) {
            int y = 3 + 2 * i;
            box(3, y, 10, 1, on ? HOT.mid : DEEP);
            box(3, y + 1, 10, 1, STEEL);
            if (on) box(3 + (t + 3 * i) % 8, y, 3, 1, HOT.light);
        }
        box(7, 3, 2, 10, INK);
        box(7, 3, 1, 10, GREY);
    }

    void lid() {
        switch (id) {
            case "macerator", "recycler", "metal_former" -> {
                recess(2, 3, 12, 10);
                for (int x : new int[] {3, 9}) {
                    for (int i = 0; i < 4; i++) {
                        int q = (i + (x == 3 ? -t : t)) & 3;
                        int c = q == 0 ? SILVER : q == 1 ? GREY : q == 2 ? STEEL : DEEP;
                        box(x + i, 4, 1, 8, c);
                        if (q == 0) for (int j = 0; j < 4; j++) p(x + i, 4 + j * 2, WHITE);
                    }
                }
                box(7, 4, 2, 8, on ? color.mid : BLACK);
                if (on) box(7, 4 + t, 2, 1, color.light);
                if (is("recycler")) box(4, 2, 8, 1, JADE.mid);
                else hazard(12);
            }
            case "fluid_recycler" -> {
                recess(2, 3, 12, 10);
                for (int x : new int[] {3, 10}) {
                    for (int i = 0; i < 3; i++) {
                        int q = (i + (x == 3 ? -t : t)) & 3;
                        int c = q == 0 ? SILVER : q == 1 ? GREY : q == 2 ? STEEL : DEEP;
                        box(x + i, 4, 1, 8, c);
                        if (q == 0) for (int j = 0; j < 4; j++) p(x + i, 4 + j * 2, WHITE);
                    }
                }
                box(6, 4, 4, 8, on ? WATER.dark : INK);
                box(7, 4, 2, 8, on ? WATER.mid : WATER.dark);
                for (int j = 0; j < 8; j++) {
                    int phase = (j + t) & 7;
                    if (on) {
                        p(6, 4 + j, phase < 3 ? ICE.main : WATER.dark);
                        p(9, 4 + j, ((7 - j + t) & 7) < 3 ? JADE.main : WATER.dark);
                        if (phase == 0) box(7, 4 + j, 2, 1, ICE.light);
                        else if (phase == 4) box(7, 4 + j, 2, 1, JADE.light);
                    } else if (j % 3 == 1) {
                        box(7, 4 + j, 2, 1, WATER.mid);
                    }
                }
                box(4, 2, 8, 1, JADE.mid);
                if (on) p(4 + t, 2, JADE.light);
            }
            case "solar_distiller", "solar_generator" -> solar();
            case "chemical_reaction_pool", "heated_chemical_reaction_pool" -> vat();
            case "cropmatron", "crop_harvester" -> field();
            case "industrial_workbench", "batch_crafter", "uu_assembly_bench" -> gridBench();
            case "uu_scanner", "replicator" -> {
                recess(2, 2, 12, 12);
                for (int y = 4; y <= 10; y += 3)
                    for (int x = 4; x <= 10; x += 3)
                        box(x, y, 2, 2, is("replicator") ? VIOLET.mid : ICE.mid);
                box(3, 4 + t, 10, 1, on ? ICE.light : GREY);
                box(3, 3 + t, 10, 1, on ? color.main : STEEL);
            }
            case "rt_generator", "nuclear_reactor" -> atom();
            case "rt_heat_generator", "blast_furnace", "electric_heat_generator" -> grate();
            case "centrifuge", "condenser", "stirling_kinetic_generator" -> {
                port();
                rotor(5, 4.6, color, true);
            }
            case "teleporter" -> fieldCoil();
            default -> {
                bevel(3, 3, 10, 10, STEEL, GREY, SILVER);
                bevel(4, 4, 8, 8, SILVER, 0xa5b6c8, STEEL);
                if (id.contains("generator") || id.contains("furnace")) vents(5, 5, 6, 3);
                else {
                    box(5, 5, 6, 1, WHITE);
                    box(6, 10, 4, 1, STEEL);
                    box(6, 11, 4, 1, color.mid);
                }
            }
        }
    }

    void panel() {
        switch (id) {
            case "fermenter" -> columns(LEAF, BRASS);
            case "liquid_heat_exchanger" -> columns(HOT, WATER);
            case "condenser", "steam_kinetic_generator" -> columns(STEAM, ICE);
            case "steam_generator" -> boiler();
            case "electric_heat_generator",
                    "solid_heat_generator",
                    "fluid_heat_generator",
                    "blast_furnace",
                    "alloy_furnace",
                    "induction_furnace",
                    "rt_heat_generator" ->
                    grate();
            case "stirling_generator", "stirling_kinetic_generator" -> {
                recess(2, 2, 12, 12);
                for (int x : new int[] {4, 9}) {
                    int d = x == 4 ? stroke : 3 - stroke;
                    box(x, 3, 3, 5 + d, COIL.dark);
                    box(x + 1, 3, 1, 8, SILVER);
                    bevel(x - 1, 5 + d, 5, 3, COIL.light, COIL.mid, COIL.dark);
                }
                box(4, 11, 8, 1, GREY);
                box(6, 10, 4, 3, STEEL);
                p(6 + stroke, 11, WHITE);
                if (on) box(4 + t, 12, 1, 1, BRASS.light);
            }
            case "fluid_recycler" -> columns(WATER, JADE);
            case "pump",
                    "ore_washing_plant",
                    "extractor",
                    "fluid_bottler",
                    "canner",
                    "classic_canner",
                    "fluid_regulator",
                    "fluid_spreader",
                    "electrolyzer",
                    "mass_fabricator",
                    "classic_mass_fabricator",
                    "replicator",
                    "semifluid_generator" ->
                    columns(color, is("electrolyzer") ? COIL : ICE);
            case "block_cutter",
                    "centrifuge",
                    "miner",
                    "advanced_miner",
                    "kinetic_generator",
                    "electric_kinetic_generator",
                    "water_kinetic_generator",
                    "wind_kinetic_generator" -> {
                port();
                rotor(6, 4.8, color, true);
            }
            default -> {
                // Hinged access door. Keep the family stripe visible in a closely packed line.
                bevel(3, 3, 10, 10, STEEL, 0x8a9db1, SILVER);
                box(4, 4, 8, 2, 0xb2c4d4);
                box(4, 4, 3, 1, color.mid);
                box(10, 4, 2, 1, INK);
                vents(4, 7, 8, 3);
                if (on) {
                    box(4, 7, 8, 1, color.dark);
                    box(4 + t, 7, 1, 1, color.light);
                }
            }
        }
    }

    void safe() {
        bevel(0, 0, 16, 16, STEEL, INK, BLACK);
        bevel(1, 1, 14, 14, BLACK, DEEP, STEEL);
        if (face == FRONT) {
            // Deep door seam, two hinge pins, lever and a notched brass combination dial.
            bevel(2, 2, 12, 12, GREY, INK, 0x111a26);
            box(3, 3, 10, 1, DEEP);
            stamp(
                    5,
                    4,
                    "..4444..",
                    ".43#333.",
                    "43####33",
                    "4##44##2",
                    "43#32#32",
                    "33####32",
                    ".333#22.",
                    "..2222..",
                    "..####..");
            stamp(2, 6, ".#.", "#w#", "#a#", ".a#", ".m#", ".m#", ".#.");
            p(4, 4, JADE.main);
            for (int y : new int[] {4, 9}) stamp(13, y, "waa", "am#", "am#", "so#");
        } else if (face == UP || face == DOWN) {
            for (int x : new int[] {3, 10}) {
                bevel(x, 0, 3, 16, face == UP ? SILVER : STEEL, face == UP ? GREY : INK, BLACK);
                for (int y : new int[] {1, 13}) stamp(x + 1, y, "w", "o");
            }
        } else {
            bevel(2, 3, 12, 10, GREY, INK, BLACK);
            box(3, 4, 10, 1, DEEP);
            for (int x : new int[] {3, 12}) for (int y : new int[] {4, 10}) stamp(x, y, "m", "#");
            if (face == BACK) {
                for (int x : new int[] {5, 9}) bevel(x, 2, 2, 12, STEEL, DEEP, BLACK);
            } else {
                stamp(5, 5, "..33..", ".3oo3.", ".3::3.", "saaaam", "sm##mm", "sm#omm", "osssso");
            }
        }
        for (int x : new int[] {0, 13})
            for (int y : new int[] {0, 13}) {
                bevel(x, y, 3, 3, SILVER, STEEL, GREY);
                p(x, y, WHITE);
            }
    }

    void draw() {
        if (is("personal_chest")) {
            safe();
            return;
        }
        shell();
        if (id.endsWith("_transformer")) transformer();
        else if (is("batbox", "batbox_chargepad")) storage(BRASS);
        else if (is("cesu", "cesu_chargepad")) storage(COIL);
        else if (is("mfe", "mfe_chargepad")) storage(new Ramp(STEEL, GREY, SILVER, WHITE));
        else if (is("mfsu", "mfsu_chargepad")) storage(RED);
        else if (is("uhv_storage", "uhv_storage_chargepad")) storage(VIOLET);
        else if (is(
                        "sorting_machine",
                        "weighted_item_distributor",
                        "weighted_fluid_distributor",
                        "fluid_distributor",
                        "kinetic_transmitter")
                || face == FRONT) front();
        else if (is("stirling_kinetic_generator") && face == BACK) heatPort();
        else if (is("stirling_kinetic_generator") && face == DOWN) columns(HOT, WATER);
        else if (face == UP) lid();
        else if (face == DOWN && is("advanced_miner", "miner")) oreDrill();
        else if (face == DOWN) {
            bevel(3, 3, 10, 10, STEEL, 0x788a9f, SILVER);
            for (int y : new int[] {4, 11}) box(5, y, 6, 1, DEEP);
        } else if (is("cropmatron")) field();
        else if (id.equals("advanced_miner") && face == BACK) oreDrill();
        else if (face == BACK && is("solid_heat_generator")) furnace();
        else if (face == BACK && is("rt_heat_generator")) atom();
        else if (face == BACK
                && !on
                && !is(
                        "steam_generator",
                        "stirling_generator",
                        "kinetic_generator",
                        "fermenter",
                        "steam_kinetic_generator",
                        "condenser",
                        "replicator",
                        "mass_fabricator",
                        "classic_mass_fabricator",
                        "miner",
                        "advanced_miner",
                        "electric_heat_generator",
                        "fluid_heat_generator",
                        "fluid_regulator")) {
            vents(4, 4, 8, 4);
            box(5, 12, 6, 1, color.mid);
        } else panel();
    }

    static final Set<String> PASSIVE =
            Set.of(
                    "tank",
                    "mining_pipe",
                    "mining_pipe_tip",
                    "reactor_vessel",
                    "reactor_fluid_port",
                    "reactor_redstone_port",
                    "reactor_access_hatch",
                    "coke_kiln_grate",
                    "coke_kiln_hatch");
    static final String[] GROUPS = {
        "blocks/machine/",
        "blocks/generator/",
        "blocks/personal/",
        "blocks/wiring/transformer/",
        "blocks/wiring/chargepad/",
        "blocks/wiring/storage/",
        "blocks/steam/coke_kiln"
    };

    static void write(String id, int face, String key, boolean active) throws IOException {
        int count = active && !id.endsWith("_transformer") ? 8 : 1;
        var data = new BufferedImage(16, count * 16, BufferedImage.TYPE_INT_RGB);
        for (int t = 0; t < count; t++) new MachineSprites(data, id, face, active, t).draw();
        Path png = TEXTURES.resolve(key + ".png");
        ImageIO.write(data, "png", png.toFile());
        if (count > 1) {
            int ticks =
                    switch (id) {
                        case "solar_generator",
                                "solar_distiller",
                                "water_generator",
                                "fermenter",
                                "cropmatron",
                                "chunk_loader",
                                "rt_generator",
                                "nuclear_reactor",
                                "uu_scanner" ->
                                3;
                        case "teleporter",
                                "tesla_coil",
                                "rci_lzh",
                                "rci_rsh",
                                "energy_o_mat",
                                "trade_o_mat",
                                "fluid_regulator" ->
                                1;
                        default -> 2;
                    };
            Files.writeString(
                    TEXTURES.resolve(key + ".png.mcmeta"),
                    "{\n  \"animation\": {\n    \"frametime\": " + ticks + "\n  }\n}\n");
        }
    }

    /** Generate each shared surface once, preferring the front over other faces. */
    public static void main(String[] args) throws IOException {
        var filter = Set.of(args);
        var seen = new HashSet<String>();
        var inventory = new StringBuilder();
        for (var line : Files.readAllLines(Path.of("src/datagen/machine-surfaces.tsv"))) {
            var row = line.split("\t");
            String id = row[0];
            if (PASSIVE.contains(id) || Arrays.stream(GROUPS).noneMatch(row[4]::startsWith))
                continue;
            if (!filter.isEmpty() && !filter.contains(id)) continue;
            for (int face : new int[] {FRONT, EAST, WEST, BACK, UP, DOWN}) {
                String key = row[2 + face];
                if (key.equals("blocks/steam/refractory_bricks")) continue;
                inventory
                        .append(id)
                        .append('\t')
                        .append(TEXTURES.resolve(key + ".png"))
                        .append('\n');
                if (!seen.add(key)) continue;
                write(id, face, key, row[1].equals("on"));
            }
        }
        if (filter.isEmpty()) {
            Files.createDirectories(Path.of("build"));
            Files.writeString(Path.of("build/machine-art.tsv"), inventory);
        }
    }
}
