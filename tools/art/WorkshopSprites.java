/*
 * Native Machinera instrument panels. From the repository root run
 * java -Djava.awt.headless=true tools/art/WorkshopSprites.java
 * Atlas positions follow workshop-layouts.json, power-layouts.json and PowerPanel.
 * The generated pixel art is CC BY-SA 4.0.
 */
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

class WorkshopSprites {
    static final Path GUI = Path.of("assets/mhera/textures/gui");
    static final int BLACK = 0x0c131c,
            INK = 0x172431,
            SLATE = 0x2f4253,
            STEEL = 0x516677,
            GREY = 0x8599ab,
            SILVER = 0xbacddc,
            WHITE = 0xeff9ff;
    static final int ICE = 0x67dff6,
            JADE = 0x73efac,
            HONEY = 0xffbf58,
            FIRE = 0xff7841,
            LILAC = 0xd996ff,
            BLUE = 0x53acff;
    final BufferedImage common;
    BufferedImage atlas;

    WorkshopSprites() throws IOException {
        common = ImageIO.read(GUI.resolve("common.png").toFile());
    }

    void box(int x, int y, int w, int h, int color) {
        for (int j = y; j < y + h; j++)
            for (int i = x; i < x + w; i++) atlas.setRGB(i, j, 0xff000000 | color);
    }

    void bevel(int x, int y, int w, int h, int hi, int face, int lo) {
        box(x, y, w, h, lo);
        box(x, y, w - 1, h - 1, hi);
        box(x + 1, y + 1, w - 2, h - 2, face);
    }

    void stamp(int x, int y, int color, String... pixels) {
        for (int j = 0; j < pixels.length; j++)
            for (int i = 0; i < pixels[j].length(); i++)
                if (pixels[j].charAt(i) != '.') box(x + i, y + j, 1, 1, color);
    }

    void copy(int x, int y, int u, int v, int w, int h) {
        for (int j = 0; j < h; j++)
            for (int i = 0; i < w; i++) atlas.setRGB(x + i, y + j, common.getRGB(u + i, v + j));
    }

    void well(int x, int y) {
        copy(x - 1, y - 1, 103, 7, 18, 18);
    }

    void slot(int x, int y, int accent) {
        bevel(x - 4, y - 4, 24, 24, STEEL, BLACK, 0x091018);
        well(x, y);
        box(x, y - 3, 16, 1, accent);
        for (int dx : new int[] {-3, 18}) box(x + dx, y + 17, 1, 2, GREY);
    }

    void instrument(int w, int h, int bottom, int accent) {
        atlas = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
        // Tile the same brushed steel frame and slot wells as PanelCanvas.
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int u = x < 8 ? 16 + x : x >= w - 8 ? 80 + x - w : 24 + (x - 8) % 48;
                int v = y < 8 ? 16 + y : y >= h - 8 ? 80 + y - h : 24 + (y - 8) % 48;
                atlas.setRGB(x, y, common.getRGB(u, v));
            }
        bevel(7, 20, w - 14, bottom - 20, 0x414e5b, GREY, WHITE);
        bevel(8, 21, w - 16, bottom - 22, BLACK, INK, STEEL);
        for (int y = 23; y < bottom - 2; y += 2) box(10, y, w - 20, 1, 0x192939);
        for (int x : new int[] {10, w - 32}) {
            box(x, 9, 22, 3, STEEL);
            box(x, 12, 22, 1, WHITE);
            for (int i = 0; i < 4; i++) box(x + 2 + 5 * i, 10, 3, 1, accent);
        }
    }

    void panel(int w, int h, int accent) {
        int inv = h - 82;
        instrument(w, h, inv - 8, accent);
        box(7, inv - 5, w - 14, 1, GREY);
        box(7, inv - 4, w - 14, 1, WHITE);
        int left = w / 2 - 80;
        for (int i = 0; i < 9; i++)
            for (int dy : new int[] {0, 18, 36, 58}) well(left + 18 * i, inv + dy);
        for (int x : new int[] {left - 7, left + 164}) {
            box(x, inv, 2, 52, GREY);
            box(x, inv + 58, 2, 16, GREY);
        }
    }

    void save(String name) throws IOException {
        ImageIO.write(atlas, "png", GUI.resolve(name + ".png").toFile());
    }

    void pipe(int x, int y, int width) {
        box(x, y - 2, width, 5, BLACK);
        box(x, y - 1, width, 3, STEEL);
        box(x, y - 1, width, 1, GREY);
    }

    void flow(int x, int y, int color) {
        stamp(x, y, color, "#...#..", "##..##.", ".##..##", "##..##.", "#...#..");
    }

    // Clear interior for the native fluid sprite. Glass graduations are overlaid after filling.
    void tank(int x, int y, int h, int color) {
        bevel(x - 4, y - 5, 24, h + 10, STEEL, BLACK, 0x0a1016);
        bevel(x - 2, y - 2, 20, h + 4, GREY, BLACK, STEEL);
        box(x + 1, y - 4, 14, 1, color);
        for (int i = 0; i < h; i += 2) box(x, y + i, 16, 1, 0x14212e);
        for (int i = 0; i < h; i += 5) {
            int width = i % 10 == 0 ? 6 : 3;
            box(246 - width, h - i - 1, width, 1, 0xe2f5ff);
            if (i > 0) box(246 - width, h - i, width, 1, 0x233247);
        }
        box(231, 1, 1, 5, SILVER);
        box(231, 8, 1, 2, GREY);
    }

    void power(int x, int y, int batteryX, int batteryY) {
        stamp(
                x + 1, y - 12, HONEY, "...###", "..###.", ".###..", "######", "..###.", "..##..",
                ".##...", ".#....");
        bevel(x - 2, y - 2, 12, 40, STEEL, BLACK, GREY);
        for (int dy = 0; dy < 36; dy += 4) {
            box(x, y + dy, 8, 3, SLATE);
            box(200, dy, 8, 3, dy > 24 ? FIRE : HONEY);
            box(200, dy, 8, 1, 0xffe7a3);
        }
        battery(batteryX, batteryY);
    }

    void battery(int x, int y) {
        well(x, y);
        stamp(
                x + 5, y + 3, 0x424e5a, "...###", "..###.", ".###..", ".###..", "######", "..###.",
                "..##..", ".##...", ".#....");
    }

    void bar(int x, int y, int w, int h, int color) {
        bar(x, y, w, h, color, 236);
    }

    void bar(int x, int y, int w, int h, int color, int v) {
        bevel(x - 2, y - 2, w + 4, h + 4, STEEL, BLACK, 0x364555);
        for (int i = 0; i < w; i += 6) {
            int n = Math.min(w - i, 5);
            box(x + i, y, n, h, SLATE);
            box(i, v, n, h, color);
            box(i, v, n, 1, WHITE);
        }
    }

    // These arrows are composited over the moving fill, never under it.
    void arrowOverlay() {
        flow(231, 126, BLACK);
        flow(230, 125, BLACK);
        flow(231, 125, WHITE);
    }

    void electricRack() {
        power(20, 38, 16, 80);
        for (int y : new int[] {29, 47, 65, 83}) {
            well(164, y);
            bevel(168, y + 4, 8, 8, STEEL, GREY, SLATE);
            bevel(170, y + 6, 4, 4, SLATE, STEEL, SILVER);
        }
        for (int x : new int[] {38, 154}) {
            box(x, 27, 1, 72, BLACK);
            box(x + 1, 27, 1, 72, SLATE);
        }
    }

    void metal() throws IOException {
        panel(196, 196, ICE);
        electricRack();
        slot(47, 40, ICE);
        slot(130, 40, JADE);
        // Pair of steel rollers and a sheet travelling through the nip.
        for (int y : new int[] {26, 53}) {
            bevel(74, y, 44, 16, STEEL, BLACK, SLATE);
            for (int x : new int[] {76, 110}) bevel(x, y + 2, 6, 12, SILVER, STEEL, SLATE);
            bevel(81, y + 1, 30, 14, INK, GREY, BLACK);
            box(82, y + 3, 28, 3, SILVER);
            box(82, y + 4, 28, 1, WHITE);
            box(82, y + 10, 28, 3, STEEL);
            for (int x : new int[] {84, 106}) box(x, y + 2, 2, 11, SLATE);
            for (int x : new int[] {77, 111}) box(x, y + 7, 4, 2, ICE);
        }
        bar(69, 45, 54, 5, ICE);
        arrowOverlay();
        bevel(54, 74, 84, 22, SILVER, STEEL, BLACK);
        bevel(56, 76, 80, 18, BLACK, INK, GREY);
        box(76, 78, 1, 14, STEEL);
        flow(125, 82, ICE);
        // The induction furnace, recycler and pump also use this battery well.
        battery(201, 49);
        save("guimetalformer");
    }

    void bubbles(int x, int y, int color) {
        stamp(
                x,
                y,
                color,
                "......##",
                ".....#..#",
                "......##",
                "............",
                "..###.......",
                ".#...#....##..",
                "#.....#..#..#.",
                ".#...#....##..",
                "..###......");
    }

    void fermenter() throws IOException {
        panel(196, 196, JADE);
        pipe(34, 55, 32);
        pipe(93, 35, 70);
        flow(44, 53, JADE);
        flow(139, 33, HONEY);
        tank(17, 33, 58, JADE);
        tank(163, 33, 58, HONEY);
        // Jacketed vessel, bubbler and a separate gravity outlet for solids.
        pipe(100, 63, 33);
        box(128, 61, 5, 9, STEEL);
        stamp(127, 65, HONEY, "#######", ".#####.", "..###..", "...#...");
        slot(122, 73, HONEY);
        bevel(73, 26, 15, 7, SILVER, STEEL, BLACK);
        for (int i = 0; i < 5; i++) box(70 - i * 3, 31 + i, 21 + i * 6, 1, i < 2 ? SILVER : GREY);
        bevel(60, 36, 41, 37, SILVER, STEEL, BLACK);
        bevel(65, 39, 31, 31, BLACK, 0x183532, SLATE);
        for (int i = 0; i < 4; i++) box(66, 54 + 4 * i, 29, 4, 0x205341 - i * 0x010202);
        for (int x : new int[] {61, 96}) box(x, 38, 2, 32, GREY);
        for (int y : new int[] {36, 70}) bevel(58, y, 45, 4, WHITE, GREY, SLATE);
        for (int x : new int[] {63, 93}) box(x, 74, 5, 4, STEEL);
        bubbles(71, 43, 0x487e67);
        bubbles(202, 66, JADE);
        stamp(
                73,
                57,
                JADE,
                ".......######",
                ".....#######.",
                "...#####..##.",
                "..####..###..",
                ".####..###...",
                "..#..###.....",
                "...###.......",
                "..#..........");
        bevel(44, 80, 67, 17, BLACK, 0x0f1b23, SLATE);
        save("guifermenter");
    }

    void blast() throws IOException {
        panel(196, 196, FIRE);
        pipe(31, 40, 15);
        pipe(58, 65, 48);
        pipe(90, 40, 18);
        slot(16, 32, ICE);
        slot(16, 74, SILVER);
        stamp(
                21, 55, SILVER, "..###..", "..###..", "..###..", "#######", ".#####.", "..###..",
                "...#...");
        tank(44, 33, 58, ICE);
        flow(77, 63, ICE);
        slot(74, 32, HONEY);
        slot(159, 34, JADE);
        slot(159, 70, GREY);
        // Refractory hearth, hot blast inlet and a half-height working threshold.
        bevel(105, 26, 20, 9, SILVER, STEEL, BLACK);
        for (int y = 0; y < 5; y++) box(104 - y, 33 + y, 22 + y * 2, 1, y == 0 ? SILVER : GREY);
        bevel(99, 37, 32, 38, STEEL, 0x6d4944, BLACK);
        for (int y = 37; y <= 74; y += 6) box(99, y, 32, 1, SLATE);
        bevel(103, 36, 24, 40, BLACK, 0x311f22, STEEL);
        for (int i = 0; i < 18; i++) {
            int c = i < 3 ? 0xffdf76 : i < 9 ? 0xff993f : 0xe14d28;
            box(200, 66 + i * 2, 20, 2, c);
            box(201, 66 + i * 2, 2, 2, i < 9 ? 0xffef9a : 0xff873e);
        }
        for (int y : new int[] {35, 73}) bevel(97, y, 36, 5, SILVER, GREY, SLATE);
        box(200, 110, 20, 1, 0xffeca2);
        for (int x : new int[] {100, 125}) box(x, 55, 5, 2, HONEY);
        bevel(68, 82, 85, 17, BLACK, 0x0f1b23, SLATE);
        bar(135, 55, 18, 7, HONEY);
        arrowOverlay();
        save("guiblastfurnacenew");
    }

    void replicate() throws IOException {
        panel(196, 196, LILAC);
        tank(17, 33, 58, LILAC);
        power(163, 38, 159, 80);
        bevel(43, 25, 110, 20, BLACK, 0x111b28, SLATE);
        bar(52, 39, 92, 4, LILAC);
        for (int i = 0; i < 2; i++) {
            int s = 1 - i * 2;
            int x = i == 0 ? 37 : 130;
            for (int y : new int[] {53, 66}) {
                box(x, y, 29, 1, STEEL);
                for (int k = 0; k < 6; k++)
                    box(65 + i * 65 + k * s, y + (y == 53 ? -k : k), 2, 1, STEEL);
                box(69 + i * 54, y == 53 ? 47 : 70, 5, 3, LILAC);
            }
            for (int j = 0; j < 3; j++) {
                int px = 62 + j * 9 + 2 * i * (35 - j * 9);
                box(px, 55 - j * 2, 2, 9 + 4 * j, 0x664e87);
                box(px, 57 - j * 2, 1, 5 + 4 * j, LILAC);
            }
        }
        slot(90, 52, LILAC);
        bevel(80, 72, 36, 4, SILVER, STEEL, BLACK);
        box(84, 72, 28, 1, LILAC);
        for (int x : new int[] {57, 86, 115}) {
            bevel(x, 79, 24, 18, GREY, STEEL, BLACK);
            bevel(x + 2, 81, 20, 14, BLACK, INK, GREY);
        }
        bevel(65, 84, 8, 8, 0xffad9d, 0xfd6d68, 0xb94142);
        stamp(
                95,
                83,
                JADE,
                "#.......",
                "###.....",
                "#####...",
                "#######.",
                "########",
                "#######.",
                "#####...",
                "###.....",
                "#.......");
        stamp(
                121,
                83,
                ICE,
                "........#...",
                "..########..",
                ".##########.",
                "##......#..#",
                "##.........#",
                "#.........##",
                "#..#......##",
                ".##########.",
                "..########..",
                "...#........");
        save("guireplicator");
    }

    void sun(int x, int y, int color, int center) {
        for (int d = -1; d <= 1; d++) {
            int r = d == 0 ? 9 : 7;
            box(x + d * 7 - 1, y - r - 1, 3, 3, color);
            box(x + d * 7 - 1, y + r - 1, 3, 3, color);
        }
        for (int i : new int[] {-1, 1}) box(x + 9 * i - 1, y - 1, 3, 3, color);
        for (int j = -5; j <= 5; j++) {
            int r = Math.abs(j) == 5 ? 2 : Math.abs(j) == 4 ? 4 : 5;
            box(x - r, y + j, r * 2 + 1, 1, color);
        }
        box(x - 3, y - 3, 7, 7, center);
    }

    void distill() throws IOException {
        panel(196, 196, BLUE);
        pipe(33, 69, 21);
        pipe(141, 69, 22);
        tank(17, 33, 58, BLUE);
        tank(163, 33, 58, ICE);
        flow(40, 67, BLUE);
        flow(149, 67, ICE);
        sun(67, 38, 0x937044, 0xc29a57);
        sun(235, 82, HONEY, 0xfff4a1);
        // Sloping glass condenser, evaporation and condensate trickling into the catch tray.
        for (int i = 0; i < 4; i++) {
            box(82 + 4 * i, 34 + 4 * i, 6, 1, 0x90754a);
            box(78 + 4 * i, 38 + 4 * i, 1, 6, 0x90754a);
        }
        for (int x = 0; x < 97; x++) {
            int y = 49 + x / 7;
            box(50 + x, y, 1, 6, 0x40798d);
            box(50 + x, y, 1, 1, 0xa9edff);
            box(50 + x, y + 4, 1, 1, ICE);
            if (x % 17 < 3) box(50 + x, y + 1, 1, 3, SILVER);
        }
        bevel(50, 68, 69, 10, SILVER, STEEL, BLACK);
        box(53, 67, 63, 7, 0x23669e);
        box(53, 67, 63, 1, BLUE);
        for (int x : new int[] {60, 76, 92}) {
            stamp(x, 57, 0x92b7ce, ".##.", "..##", "..##", ".##.", "##..", "##..", ".##.");
            box(x, 69, 6, 1, BLUE);
        }
        bevel(123, 73, 24, 5, GREY, STEEL, BLACK);
        stamp(131, 63, ICE, "..#..", "..#..", ".###.", ".###.", "#####", "#####", ".###.");
        box(132, 67, 1, 2, WHITE);
        bar(52, 86, 92, 6, ICE);
        save("guisolardestiller");
    }

    void tile(int x, int y, String part) {
        switch (part) {
            case "air" -> {
                for (int i = 0; i < 11; i += 3)
                    for (int j : new int[] {0, 10}) {
                        box(x + i, y + j, 2, 1, ICE);
                        box(x + j, y + i, 1, 2, ICE);
                    }
            }
            case "hatch" -> {
                bevel(x, y, 11, 11, 0xbaffeb, 0x206453, JADE);
                stamp(
                        x + 2, y + 2, JADE, "...#...", "..###..", ".#####.", "#######", "..###..",
                        "..###..", "..###..");
            }
            case "grate" -> {
                bevel(x, y, 11, 11, 0xffebae, 0x663e26, HONEY);
                stamp(
                        x + 2, y + 2, HONEY, "..###..", "..###..", "..###..", "#######", ".#####.",
                        "..###..", "...#...");
            }
            case "front" -> {
                bevel(x, y, 11, 11, WHITE, STEEL, SILVER);
                box(x + 2, y + 2, 7, 7, BLACK);
                stamp(x + 3, y + 3, FIRE, "..#..", "..##.", "#.##.", "#####", "#####");
                box(x + 5, y + 6, 2, 2, HONEY);
                box(x + 2, y + 9, 7, 1, FIRE);
                stamp(x + 3, y + 12, FIRE, "#####", ".###.", "..#..");
            }
            default -> {
                bevel(x, y, 11, 11, 0xd99770, 0x9a5a46, 0x542e29);
                for (int dy : new int[] {3, 7}) {
                    box(x, y + dy, 10, 1, 0x5b3935);
                    box(x + 1, y + dy + 1, 9, 1, 0xbf7755);
                }
                box(x + 3, y, 1, 3, 0x5e3c37);
                box(x + 7, y + 4, 1, 3, 0x5e3c37);
                box(x + 3, y + 8, 1, 2, 0x5e3c37);
            }
        }
    }

    // Wikiera paints the localized caption below the plans. Each three-bar marker highlights
    // the layer shown, and the flame is at the front of the middle course.
    void kilnPlans() throws IOException {
        atlas = new BufferedImage(192, 58, BufferedImage.TYPE_INT_ARGB);
        bevel(0, 0, 192, 58, STEEL, INK, BLACK);
        String[] centers = {"hatch", "air", "grate"};
        int[] colors = {JADE, ICE, HONEY};
        for (int layer = 0; layer < centers.length; layer++) {
            int x = 21 + 64 * layer;
            if (layer > 0) box(x - 21, 6, 1, 46, SLATE);
            for (int row = 0; row < 3; row++) {
                box(x - 14, 22 + row * 5, 9, 3, row == layer ? colors[layer] : STEEL);
            }
            bevel(x - 2, 9, 39, 39, STEEL, BLACK, SLATE);
            for (int i = 0; i < 9; i++) {
                String part = i == 4 ? centers[layer] : layer == 1 && i == 7 ? "front" : "brick";
                tile(x + 12 * (i % 3), 11 + 12 * (i / 3), part);
            }
        }
        Files.createDirectories(GUI.resolve("illustrations"));
        save("illustrations/coke_kiln_layers");
    }

    void kiln() throws IOException {
        panel(196, 184, HONEY);
        // The top path carries solids. Creosote drains from beneath the chamber.
        pipe(36, 56, 23);
        flow(44, 54, JADE);
        slot(20, 48, JADE);
        slot(130, 48, HONEY);
        bar(98, 52, 24, 7, HONEY);
        arrowOverlay();
        box(71, 72, 6, 12, BLACK);
        box(72, 72, 4, 10, STEEL);
        pipe(71, 82, 93);
        flow(139, 80, HONEY);
        stamp(
                139, 69, HONEY, "...#...", "...#...", "..###..", ".#####.", "#######", "#######",
                ".#####.");
        tank(163, 33, 50, HONEY);

        // Tapered refractory shell with two steel straps and a recessed firebox.
        bevel(64, 29, 20, 6, SILVER, STEEL, BLACK);
        for (int i = 0; i < 5; i++) box(64 - i * 2, 34 + i, 20 + i * 4, 1, 0xd99770 - i * 0x100c09);
        bevel(55, 39, 38, 36, 0xd99770, 0x98523b, 0x482a27);
        for (int i = 0; i < 5; i++) {
            int y = 42 + 6 * i;
            box(56, y, 36, 1, 0xcc8056);
            box(56, y + 5, 36, 1, 0x60332c);
            for (int x = 58 + 5 * (i % 2); x < 92; x += 10) box(x, y, 1, 5, 0x60332c);
        }
        for (int y : new int[] {38, 71}) {
            bevel(53, y, 42, 5, SILVER, STEEL, BLACK);
            for (int x : new int[] {56, 90}) box(x, y + 1, 2, 2, GREY);
        }
        bevel(61, 44, 26, 26, 0x502b25, INK, 0xc5784b);
        bevel(63, 46, 22, 22, STEEL, BLACK, SLATE);
        flame(65, 48, 0x834432);
        flame(230, 65, FIRE);
        save("guicokekiln");
    }

    void flame(int x, int y, int color) {
        String[] shape = {
            "....#....",
            "....##...",
            "...###...",
            "...####..",
            ".#.####..",
            ".#######.",
            "#########",
            "#########",
            ".#######."
        };
        for (int row = 0; row < shape.length; row++) {
            for (int col = 0; col < shape[row].length(); col++) {
                if (shape[row].charAt(col) == '#') {
                    boolean hot = color == FIRE && row >= 5 && Math.abs(col - 4) <= row - 5;
                    box(x + col * 2, y + row * 2, 2, 2, hot ? HONEY : color);
                }
            }
        }
    }

    void modeKey(int x, int y, int width, int height) {
        bevel(x, y, width, height, SILVER, STEEL, BLACK);
        bevel(x + 2, y + 2, width - 4, height - 4, BLACK, 0x10212c, GREY);
        flow(x + width - 13, y + height / 2 - 3, ICE);
    }

    void storageCell() throws IOException {
        panel(196, 196, ICE);
        slot(21, 42, ICE);
        slot(159, 42, JADE);
        bar(44, 47, 30, 6, ICE);
        arrowOverlay();
        pipe(116, 50, 39);
        flow(132, 48, JADE);
        // Glass electrolysis bath, collector plates and terminals.
        bevel(78, 32, 40, 34, SILVER, STEEL, BLACK);
        bevel(81, 34, 34, 29, BLACK, 0x0e263a, GREY);
        box(83, 43, 30, 18, 0x174565);
        box(83, 43, 30, 1, 0x4e9dbc);
        for (int x : new int[] {85, 105}) {
            int color = x == 85 ? FIRE : BLUE;
            bevel(x, 26, 6, 7, SILVER, color, BLACK);
            bevel(x + 1, 34, 4, 23, SILVER, GREY, SLATE);
            box(x + 2, 37, 2, 16, color);
        }
        for (int y : new int[] {31, 63}) bevel(76, y, 44, 4, SILVER, STEEL, BLACK);
        box(96, 28, 5, 1, FIRE);
        box(98, 26, 1, 5, FIRE);
        box(115, 28, 5, 1, BLUE);
        bubbles(91, 49, 0x447994);
        bubbles(204, 68, ICE);
        stamp(
                94,
                37,
                HONEY,
                "....####",
                "...####.",
                "..####..",
                ".####...",
                ".#######",
                "...####.",
                "..####..",
                ".###....",
                ".##.....",
                ".#......");
        stamp(
                31, 68, HONEY, "...###", "..###.", ".###..", "######", "..###.", "..##..", ".##...",
                ".#....");
        bar(44, 70, 108, 5, HONEY, 224);
        modeKey(16, 81, 70, 18);
        bevel(89, 81, 91, 18, BLACK, 0x0f1b23, SLATE);
        save("guiclassicelectrolyzer");
    }

    void boiler() throws IOException {
        // This machine has no inventory. Leave the full area for its instruments.
        instrument(196, 146, 138, HONEY);
        pipe(32, 60, 31);
        pipe(129, 40, 35);
        tank(17, 34, 58, BLUE);
        tank(163, 34, 58, ICE);
        flow(42, 58, BLUE);
        flow(146, 38, ICE);
        // Cutaway of the steam drum, with feedwater below the vapor space.
        bevel(60, 32, 76, 38, SILVER, GREY, BLACK);
        bevel(63, 35, 70, 32, SLATE, INK, WHITE);
        for (int x : new int[] {57, 131}) {
            bevel(x, 38, 8, 26, SILVER, STEEL, BLACK);
            box(x + 2, 42, 3, 16, GREY);
        }
        box(66, 53, 64, 12, 0x1b4c7e);
        box(66, 53, 64, 1, BLUE);
        for (int x = 70; x < 128; x += 12) box(x, 56, 6, 1, 0x3275a5);
        for (int x : new int[] {70, 121}) {
            bevel(x, 30, 5, 42, SILVER, STEEL, SLATE);
            box(x + 1, 34, 2, 2, WHITE);
            box(x + 1, 66, 2, 2, GREY);
        }
        bevel(84, 28, 28, 6, WHITE, STEEL, BLACK);
        for (int x = 81; x <= 109; x += 14) {
            vapor(x, 39, STEEL);
            vapor(200 + x - 81, 68, ICE);
        }
        for (int x = 78; x <= 108; x += 10) {
            box(x, 61, 7, 2, FIRE);
            box(x + 1, 61, 5, 1, HONEY);
        }
        bar(48, 78, 100, 7, FIRE);
        bevel(43, 88, 110, 15, BLACK, 0x0f1b23, SLATE);
        box(14, 105, 168, 1, SLATE);
        modeKey(14, 110, 111, 20);
        bevel(129, 108, 54, 24, BLACK, 0x0f1b23, SLATE);
        bar(133, 123, 46, 4, HONEY, 224);
        save("guisteamgenerator");
    }

    void vapor(int x, int y, int color) {
        stamp(
                x, y, color, "..##.", ".##..", "##...", "##...", ".##..", "..##.", "...##", "...##",
                "..##.", ".##..", "##...");
    }

    void steamTurbine() throws IOException {
        panel(196, 210, ICE);
        pipe(37, 52, 122);
        for (int x : new int[] {41, 66, 124, 149}) {
            bevel(x, 45, 6, 14, SILVER, STEEL, BLACK);
            box(x + 1, 48, 4, 2, GREY);
        }
        flow(53, 50, HONEY);
        flow(136, 50, ICE);
        vapor(54, 34, HONEY);
        vapor(138, 34, ICE);
        tank(22, 45, 58, HONEY);
        tank(158, 45, 58, ICE);

        // Bolted circular housing around the removable turbine.
        bevel(93, 75, 10, 9, GREY, STEEL, BLACK);
        for (int y = 0; y < 54; y++) {
            for (int x = 0; x < 54; x++) {
                double radius = Math.hypot(x - 26.5, y - 26.5);
                if (radius > 27) continue;
                boolean lit = x + y < 52;
                int c = BLACK;
                if (radius < 26) c = lit ? WHITE : SLATE;
                if (radius < 25) c = lit ? GREY : STEEL;
                if (radius < 22) c = lit ? SLATE : SILVER;
                if (radius < 21) c = BLACK;
                box(71 + x, 25 + y, 1, 1, c);
            }
        }
        for (int x : new int[] {80, 113}) {
            for (int y : new int[] {34, 67}) bevel(x, y, 3, 3, WHITE, SLATE, BLACK);
        }
        blades(77, 31, 0, false);
        for (int frame = 0; frame < 4; frame++) blades(200, 64 + 42 * frame, frame, true);
        slot(90, 44, ICE);

        // The lower glass is the separate distilled water drain.
        bevel(55, 82, 86, 14, GREY, BLACK, STEEL);
        for (int i = 0; i < 10; i += 2) box(57, 84 + i, 82, 1, 0x14212e);
        for (int i = 0; i <= 10; i++) {
            int h = i % 5 == 0 ? 5 : 3;
            box(i * 8, 234 - h, 1, h, SILVER);
            box(i * 8 + 1, 234 - h, 1, h, SLATE);
        }
        stamp(
                45, 84, BLUE, "...#...", "...#...", "..###..", ".#####.", ".#####.", "#######",
                "#######", ".#####.", "..###..");
        box(46, 89, 1, 2, WHITE);
        stamp(
                144, 85, BLUE, "...#...", "...#...", "...#...", "#..#..#", ".#.#.#.", "..###..",
                "...#...");
        bevel(44, 99, 108, 17, BLACK, 0x0f1b23, SLATE);
        for (int x : new int[] {47, 147}) box(x, 104, 2, 7, ICE);
        save("guisteamkineticgenerator");
    }

    // Sweep eight blades over the annulus while leaving the 24 px slot surround untouched.
    void blades(int u, int v, int frame, boolean running) {
        for (int y = 0; y < 42; y++) {
            for (int x = 0; x < 42; x++) {
                double dx = x - 20.5, dy = y - 20.5;
                double r = Math.hypot(dx, dy);
                if (r > 20.5 || Math.max(Math.abs(dx), Math.abs(dy)) < 12) continue;
                double phase = Math.atan2(dy, dx) * 4 / Math.PI + (r - 13) * 0.04 - frame * 0.25;
                phase -= Math.floor(phase);
                int c = BLACK;
                if (phase < 0.72) c = running ? 0x1c6685 : SLATE;
                if (phase < 0.53) c = running ? 0x3298b8 : STEEL;
                if (phase < 0.32) c = running ? ICE : GREY;
                if (phase < 0.11) c = running ? WHITE : SILVER;
                box(u + x, v + y, 1, 1, c);
            }
        }
    }

    void disc(int cx, int cy, int r, int color) {
        for (int y = -r; y <= r; y++) {
            int x = (int) Math.sqrt(r * (r + 0.5) - y * y);
            box(cx - x, cy + y, 2 * x + 1, 1, color);
        }
    }

    void hub(int cx, int cy, int accent) {
        disc(cx, cy, 5, BLACK);
        disc(cx, cy, 4, STEEL);
        disc(cx, cy - 1, 3, SILVER);
        disc(cx, cy, 2, INK);
        disc(cx, cy, 1, accent);
    }

    // Each frame restores the scene behind the moving part, including sky and waves.
    void frame(int x, int y, int w, int h, int v) {
        for (int dy = 0; dy < h; dy++)
            for (int dx = 0; dx < w; dx++)
                atlas.setRGB(200 + dx, v + dy, atlas.getRGB(x + dx, y + dy));
    }

    void rotorPanel(boolean wind) throws IOException {
        int accent = wind ? JADE : ICE;
        panel(196, 196, accent);
        bevel(13, 26, 66, 75, STEEL, BLACK, 0x091018);
        bevel(15, 28, 62, 71, BLACK, INK, GREY);
        if (wind) windScene();
        else waterScene();
        int top = wind ? 33 : 40;
        int spokes = wind ? 3 : 6;
        for (int i = 0; i < 6; i++) {
            frame(25, top, 42, 42, 42 * i);
            wheel(221, 42 * i + 21, spokes, i * 2 * Math.PI / (6 * spokes), true);
        }
        wheel(46, top + 21, spokes, 0, false);

        slot(90, 33, accent);
        stamp(
                93,
                36,
                0x414d5b,
                ".....##..",
                "....##...",
                "....##...",
                "##..#....",
                ".####....",
                "....###..",
                "....#.###",
                "...##....",
                "...#.....");
        bar(118, 46, 60, 5, accent);
        box(83, 57, 100, 1, STEEL);
        bevel(82, 62, 102, 17, BLACK, 0x0f1b23, SLATE);
        bevel(82, 82, 102, 17, BLACK, 0x0f1b23, SLATE);
        save(wind ? "guiwindkineticgenerator" : "guiwaterkineticgenerator");
    }

    void windScene() {
        // Sky, wind streaks and two ridges behind the tapered tower.
        for (int i = 0; i < 8; i++) box(16, 29 + i * 8, 60, 8, 0x193147 + 0x030504 * i);
        for (int x : new int[] {18, 53}) {
            int y = x == 18 ? 40 : 64;
            box(x, y, 20, 2, 0x6697ad);
            box(x + 4, y - 2, 12, 2, 0x6697ad);
            box(x + 6, y - 4, 7, 2, 0x6697ad);
            box(x + 7, y - 4, 5, 1, SILVER);
            box(x + 2, y + 4, 9, 1, 0x436881);
        }
        for (int i = 0; i < 3; i++) {
            box(18, 54 + 3 * i, 8 + i * 3, 1, i == 1 ? ICE : 0x5492aa);
            box(55 + i * 3, 37 + 3 * i, 16 - 3 * i, 1, i == 1 ? ICE : 0x5492aa);
        }
        for (int x = 16; x < 76; x++) {
            int h = 9 + Math.abs(15 - (x + 16) % 30) * 2 / 3;
            box(x, 98 - h, 1, h, 0x365f66);
            int ridge = 4 + (int) (4 * (1 + Math.cos(x * 0.14)));
            box(x, 98 - ridge, 1, ridge, 0x204849);
            box(x, 98 - ridge, 1, 1, 0x5d9d88);
        }
        for (int i = 0; i < 3; i++) {
            box(44 - i, 55 + i * 12, 5 + 2 * i, 13, STEEL);
            box(44 - i, 55 + i * 12, 3 + i, 13, SILVER);
            box(44 - i, 55 + i * 12, 1, 12, WHITE);
        }
        bevel(39, 91, 15, 5, SILVER, STEEL, BLACK);
    }

    void waterScene() {
        box(16, 29, 60, 69, 0x0e304a);
        for (int i = 0; i < 5; i++) box(16, 33 + 12 * i, 60, 12, 0x195784 - i * 0x02090c);
        for (int x = 16; x < 76; x += 10) {
            box(x, 33, 5, 2, ICE);
            box(x + 5, 35, 5, 2, BLUE);
            box(x, 35, 5, 2, 0x24799d);
        }
        for (int i = 0; i < 6; i++) {
            int y = 41 + 9 * i;
            int x = i % 2 == 0 ? 18 : 56;
            box(x, y, 16, 1, 0x4b9bce);
            box(x + 3, y + 3, 9, 1, 0x347ba7);
            flow(x + 4, y - 2, ICE);
        }
        for (int x : new int[] {21, 26, 65, 71}) {
            int y = x % 2 == 0 ? 83 : 70;
            stamp(x, y, 0x83cef0, ".##.", "#..#", "#..#", ".##.");
            box(x + 1, y - 5, 1, 2, ICE);
        }
        for (int x = 16; x < 76; x += 5) {
            int h = 3 + x % 4;
            bevel(x, 98 - h, 5, h, 0x437297, 0x224362, INK);
        }
        bevel(36, 83, 21, 5, GREY, STEEL, BLACK);
        bevel(41, 61, 11, 24, SILVER, STEEL, BLACK);
    }

    // Narrow, swept wind blades and broad, shrouded underwater paddles have distinct profiles.
    void wheel(int cx, int cy, int spokes, double angle, boolean moving) {
        boolean wind = spokes == 3;
        for (int dy = -20; dy <= 20; dy++) {
            for (int dx = -20; dx <= 20; dx++) {
                double r = Math.hypot(dx, dy);
                if (r > 20.5 || r < 3) continue;
                double pitch = 2 * Math.PI / spokes;
                double phase = Math.IEEEremainder(Math.atan2(dy, dx) + 1.3 - angle, pitch);
                double offset = Math.sin(phase) * r;
                int c;
                if (wind) {
                    double breadth = 3.5 - r * .12;
                    offset += 1 - r * .1;
                    if (Math.abs(offset) > breadth + .6) continue;
                    c =
                            offset < -breadth
                                    ? INK
                                    : offset < 0 ? WHITE : offset < breadth ? GREY : SLATE;
                    if (r > 15 && r < 18.5 && Math.abs(offset) <= breadth) c = moving ? JADE : FIRE;
                } else if (r >= 18) {
                    c = r < 19 ? BLACK : r < 20 ? (dy + dx < 0 ? ICE : STEEL) : INK;
                } else {
                    if (r < 11 && Math.abs(offset) > 2) continue;
                    if (r >= 11 && Math.abs(offset) > 4.8) continue;
                    c = offset < 0 ? SILVER : STEEL;
                    if (r >= 11) {
                        c = offset < -3 ? WHITE : offset < 0 ? (moving ? ICE : 0x74aacf) : 0x337598;
                        if (Math.abs(offset) > 4 || r < 12) c = SLATE;
                    }
                }
                box(cx + dx, cy + dy, 1, 1, c);
            }
        }
        hub(cx, cy, moving ? JADE : HONEY);
    }

    void rod(int x0, int y0, int x1, int y1, int width, int color) {
        int n = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
        for (int i = 0; i <= n; i++) {
            int x = x0 + (x1 - x0) * i / n;
            int y = y0 + (y1 - y0) * i / n;
            box(x - width / 2, y - width / 2, width, width, color);
        }
    }

    void handCrank() throws IOException {
        panel(196, 184, HONEY);
        // Cast flywheel with brass teeth, an offset crank and a wooden grip.
        bevel(27, 76, 29, 10, SILVER, STEEL, BLACK);
        bevel(19, 83, 45, 5, GREY, STEEL, BLACK);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            int x = 41 + (int) Math.round(22 * Math.cos(a));
            int y = 59 + (int) Math.round(22 * Math.sin(a));
            bevel(x - 3, y - 3, 7, 7, 0xffdc83, 0xb97338, BLACK);
        }
        disc(41, 59, 23, BLACK);
        disc(41, 59, 22, 0x97502c);
        disc(41, 58, 21, HONEY);
        disc(41, 59, 19, 0xbf7332);
        disc(41, 59, 17, INK);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            int x = 41 + (int) Math.round(17 * Math.cos(a));
            int y = 59 + (int) Math.round(17 * Math.sin(a));
            rod(41, 59, x, y, 5, 0x924c2a);
            rod(41, 58, x, y - 1, 3, 0xe89948);
        }
        rod(41, 59, 56, 36, 9, BLACK);
        rod(41, 59, 56, 36, 7, SILVER);
        rod(43, 59, 58, 36, 3, STEEL);
        hub(41, 59, HONEY);
        bevel(52, 32, 21, 10, SILVER, STEEL, BLACK);
        bevel(56, 31, 15, 12, 0xffcd82, 0xb9693d, 0x5c3023);
        box(57, 33, 12, 2, 0xffaa60);
        box(57, 39, 12, 2, 0x85422a);
        bevel(69, 32, 4, 10, WHITE, STEEL, BLACK);
        stamp(
                24,
                26,
                HONEY,
                "......#######..#",
                "...#############",
                ".####........###",
                "###.........####",
                "##.........#####");
        bevel(78, 28, 106, 17, BLACK, 0x0f1b23, SLATE);
        bevel(78, 69, 106, 17, BLACK, 0x0f1b23, SLATE);
        for (int i = 0; i < 3; i++) {
            int x = 86 + 30 * i;
            bevel(x - 2, 50, 30, 14, STEEL, BLACK, GREY);
            box(x, 52, 27, 10, SLATE);
            box(i * 30, 236, 27, 10, 0xb86635);
            box(i * 30, 236, 27, 7, HONEY);
            box(i * 30, 236, 27, 1, 0xffefba);
            for (int j = 0; j < 4; j++) box(3 + i * 30 + 6 * j, 243, 2, 3, 0xef9142);
        }
        save("guimanualkineticgenerator");
    }

    void dynamo() throws IOException {
        panel(196, 196, HONEY);
        // A keyed shaft and a pair of copper windings surround a six-pole rotor.
        pipe(12, 48, 22);
        bevel(17, 42, 15, 13, SILVER, GREY, BLACK);
        for (int x : new int[] {16, 23}) bevel(x, 39, 4, 19, WHITE, STEEL, BLACK);
        flow(13, 31, ICE);
        bevel(28, 28, 39, 40, SILVER, SLATE, BLACK);
        for (int x : new int[] {26, 57}) {
            for (int y = 34; y < 63; y += 4) {
                bevel(x, y, 12, 4, 0xffbc73, 0xbf6331, 0x663621);
                box(x + 2, y + 1, 3, 2, HONEY);
            }
        }
        for (int y : new int[] {27, 63}) {
            bevel(26, y, 43, 6, SILVER, STEEL, BLACK);
            for (int x : new int[] {29, 63}) box(x, y + 2, 3, 2, GREY);
        }
        disc(47, 48, 16, BLACK);
        disc(47, 48, 14, GREY);
        disc(47, 48, 13, INK);
        for (int i = 0; i < 6; i++) {
            frame(33, 34, 28, 28, i * 28);
            dynamoRotor(214, 14 + i * 28, i * Math.PI / 18, true);
        }
        dynamoRotor(47, 48, 0, false);
        pipe(69, 37, 14);
        flow(72, 35, ICE);
        stamp(
                72, 53, HONEY, "...###", "..###.", ".###..", "######", "..###.", "..##..", ".##...",
                ".#....");
        for (int y : new int[] {29, 50}) {
            bevel(82, y, 102, 17, BLACK, 0x0f1b23, SLATE);
            box(83, y + 4, 2, 8, y == 29 ? ICE : HONEY);
        }
        bevel(16, 71, 164, 16, BLACK, 0x0f1b23, SLATE);
        bar(20, 91, 156, 7, HONEY);
        save("guikineticgenerator");
    }

    void dynamoRotor(int x, int y, double angle, boolean running) {
        for (int i = 0; i < 6; i++) {
            double a = angle + Math.PI * i / 3;
            int dx = (int) Math.round(9 * Math.cos(a));
            int dy = (int) Math.round(9 * Math.sin(a));
            rod(x, y, x + dx, y + dy, 5, STEEL);
            bevel(x + dx - 2, y + dy - 2, 5, 5, WHITE, running ? ICE : GREY, SLATE);
        }
        hub(x, y, running ? HONEY : GREY);
    }

    void motorBank() throws IOException {
        panel(196, 210, HONEY);
        power(22, 39, 18, 84);
        for (int y : new int[] {33, 51, 69}) pipe(34, y, 124);
        bevel(44, 28, 98, 46, GREY, INK, BLACK);
        for (int col = 0; col < 5; col++) {
            int x = 49 + 18 * col;
            for (int y : new int[] {34, 52}) {
                well(x, y);
                stamp(
                        x + 3,
                        y + 4,
                        0x4a5867,
                        "..######..",
                        ".#....#.#.",
                        "##.##.#.##",
                        "##.##.#.##",
                        "##.##.#.##",
                        ".#....#.#.",
                        "..######..");
            }
            box(x + 3, 30, 10, 1, HONEY);
            box(x + 3, 71, 10, 1, HONEY);
        }
        // Stator windings stay fixed as the armature turns inside the housing.
        bevel(148, 29, 32, 44, GREY, SLATE, BLACK);
        for (int x : new int[] {146, 174}) {
            for (int y = 38; y < 66; y += 4) {
                bevel(x, y, 8, 4, 0xffb76a, 0xbf6235, 0x6b3529);
            }
        }
        for (int y : new int[] {31, 65}) {
            bevel(146, y, 36, 6, SILVER, STEEL, BLACK);
            for (int x : new int[] {149, 176}) box(x, y + 2, 3, 2, GREY);
        }
        disc(164, 51, 13, BLACK);
        for (int i = 0; i < 6; i++) {
            frame(152, 39, 24, 24, 48 + i * 24);
            armature(212, 60 + i * 24, i * Math.PI / 12, true);
        }
        armature(164, 51, 0, false);
        bevel(45, 78, 138, 17, BLACK, 0x0f1b23, SLATE);
        bevel(45, 98, 138, 17, BLACK, 0x0f1b23, SLATE);
        for (int x : new int[] {48, 178}) {
            box(x, 83, 2, 7, HONEY);
            box(x, 103, 2, 7, ICE);
        }
        save("guielectrickineticgenerator");
    }

    void armature(int x, int y, double a, boolean active) {
        disc(x, y, 11, STEEL);
        disc(x, y, 10, INK);
        for (int i = 0; i < 4; i++) {
            double angle = a + i * Math.PI / 2;
            int dx = (int) Math.round(Math.cos(angle) * 7);
            int dy = (int) Math.round(Math.sin(angle) * 7);
            rod(x, y, x + dx, y + dy, 5, active ? FIRE : 0x935534);
            rod(x, y, x + dx, y + dy, 3, active ? HONEY : 0xdc9a63);
        }
        hub(x, y, active ? ICE : GREY);
    }

    void stirlingEngine() throws IOException {
        panel(196, 196, FIRE);
        pipe(34, 48, 127);
        tank(20, 42, 54, BLUE);
        tank(160, 42, 54, FIRE);
        for (int x : new int[] {49, 125}) {
            int accent = x == 49 ? BLUE : FIRE;
            bevel(x, 36, 22, 24, SILVER, STEEL, BLACK);
            for (int rib = 0; rib < 4; rib++) {
                bevel(x + 2 + rib * 5, 34, 4, 28, SILVER, SLATE, BLACK);
                box(x + 3 + rib * 5, 38, 2, 20, accent);
            }
            flow(x == 49 ? 41 : 148, 46, accent);
            box(x, 46, 22, 4, BLACK);
            box(x, 47, 22, 2, accent);
        }
        bevel(67, 37, 62, 22, SILVER, STEEL, BLACK);
        bevel(69, 39, 58, 18, BLACK, INK, GREY);
        box(69, 41, 15, 14, 0x1e5076);
        box(112, 41, 15, 14, 0x80382a);
        for (int i = 0; i < 6; i++) {
            frame(71, 32, 54, 32, 64 + i * 32);
            pistons(227, 80 + i * 32, i * Math.PI / 3, true);
        }
        pistons(98, 48, 0, false);
        bevel(44, 84, 108, 17, BLACK, 0x0f1b23, SLATE);
        box(47, 89, 2, 7, BLUE);
        box(147, 89, 2, 7, FIRE);
        save("guistirlingkineticgenerator");
    }

    void pistons(int x, int y, double phase, boolean running) {
        disc(x, y, 15, BLACK);
        disc(x, y, 14, SILVER);
        disc(x, y, 13, STEEL);
        disc(x, y, 11, INK);
        for (int i = 0; i < 4; i++) {
            double a = phase + i * Math.PI / 2;
            rod(
                    x,
                    y,
                    x + (int) Math.round(Math.cos(a) * 11),
                    y + (int) Math.round(Math.sin(a) * 11),
                    3,
                    GREY);
        }
        // Quarter-cycle offset between the cold and hot pistons.
        for (int side : new int[] {-1, 1}) {
            double a = phase + (side > 0 ? Math.PI / 2 : 0);
            int dx = (int) Math.round(Math.cos(a) * 4), dy = (int) Math.round(Math.sin(a) * 4);
            int px = x + 20 * side + dx;
            rod(px, y, x + dx, y + dy, 5, BLACK);
            rod(px, y, x + dx, y + dy, 3, SILVER);
            bevel(px - 2, y - 7, 5, 14, WHITE, STEEL, BLACK);
            box(px - 1, y - 6, 2, 11, side < 0 ? BLUE : FIRE);
        }
        hub(x, y, running ? HONEY : GREY);
    }

    void exchanger() throws IOException {
        panel(196, 196, FIRE);
        pipe(33, 42, 32);
        pipe(132, 63, 32);
        flow(44, 40, FIRE);
        flow(145, 61, ICE);
        tank(17, 33, 58, FIRE);
        tank(163, 33, 58, ICE);
        // Corrugated plates and a three-pass heat exchanger.
        bevel(55, 30, 86, 44, SILVER, STEEL, BLACK);
        bevel(58, 33, 80, 38, SLATE, 0x122130, GREY);
        for (int x = 62; x < 138; x += 7) {
            bevel(x, 35, 4, 34, GREY, STEEL, SLATE);
        }
        for (int y : new int[] {42, 52, 62}) pipe(62, y, 72);
        box(129, 40, 5, 14, BLACK);
        box(62, 50, 5, 14, BLACK);
        box(130, 41, 3, 12, HONEY);
        box(63, 51, 3, 13, 0x5ac0bd);
        for (int i = 0; i < 70; i++) {
            box(63 + i, 41, 1, 3, i < 36 ? FIRE : HONEY);
            box(63 + i, 51, 1, 3, i < 36 ? 0x5ac0bd : HONEY);
            box(63 + i, 61, 1, 3, i < 36 ? ICE : BLUE);
        }
        for (int x : new int[] {60, 134}) for (int y : new int[] {31, 71}) box(x, y, 2, 2, WHITE);
        for (int x : new int[] {77, 96, 115}) {
            stamp(x, 24, 0xb7694d, "..#..", ".###.", "#####", "..#..", "..#..");
            stamp(202 + x - 77, 68, HONEY, "..#..", ".###.", "#####", "..#..", "..#..");
        }
        bar(53, 78, 90, 5, HONEY);
        bevel(45, 86, 106, 15, BLACK, 0x0f1b23, SLATE);
        save("guiheatsourcefluid");
    }

    void magnetizer() throws IOException {
        panel(196, 196, BLUE);
        electricRack();
        // The center slot belongs to the player. The two poles and yoke surround the boots.
        bevel(57, 63, 78, 13, SILVER, STEEL, BLACK);
        box(61, 66, 70, 3, GREY);
        for (int x : new int[] {54, 120}) {
            boolean north = x == 54;
            bevel(x, 39, 18, 31, SILVER, STEEL, BLACK);
            bevel(
                    x - 1,
                    35,
                    20,
                    12,
                    north ? 0xffae86 : 0x98daff,
                    north ? 0xe65548 : 0x357ada,
                    BLACK);
            for (int y = 48; y < 67; y += 5) {
                bevel(x - 2, y, 22, 5, 0xe89a5a, 0xa95837, 0x623327);
                box(x + 2, y + 1, 4, 2, 0xffc188);
            }
            if (north) {
                stamp(
                        x + 6, 38, WHITE, "##...#", "###..#", "#.#..#", "#..#.#", "#..#.#",
                        "#...##", "#....#");
            } else {
                stamp(
                        x + 6, 38, WHITE, ".#####", "##....", "##....", ".####.", "....##",
                        "....##", "#####.");
            }
        }
        field(63, 26, STEEL);
        field(0, 205, ICE);
        slot(88, 43, ICE);
        stamp(
                90,
                46,
                0x414d5b,
                "####....####",
                "####....####",
                "####....####",
                "####....####",
                "####....####",
                "#####..#####",
                "#####..#####",
                "#####..#####");
        bevel(44, 81, 104, 18, BLACK, 0x0f1b23, SLATE);
        save("guimagnetizer");
    }

    void field(int x, int y, int color) {
        for (int i = 0; i < 2; i++) {
            int start = x + i * 40;
            box(start, y + 3, 27, 1, color);
            box(start, y + 7, 1, 2, color);
            for (int j = 0; j < 4; j++) box(start + j, y + 6 - j, 1, 1, color);
            stamp(start + 11, y + 1, color, "..#..", "...#.", "....#", "...#.", "..#..");
        }
        stamp(
                x + 29,
                y,
                color,
                "....#....",
                "...###...",
                "..#####..",
                ".###.###.",
                "###...###",
                ".........",
                "....#....",
                "...###...",
                "..#####..",
                ".###.###.",
                "###...###");
    }

    public static void main(String[] args) throws IOException {
        var art = new WorkshopSprites();
        art.metal();
        art.fermenter();
        art.blast();
        art.replicate();
        art.distill();
        art.kiln();
        art.kilnPlans();
        art.storageCell();
        art.boiler();
        art.steamTurbine();
        art.rotorPanel(true);
        art.rotorPanel(false);
        art.handCrank();
        art.motorBank();
        art.dynamo();
        art.stirlingEngine();
        art.exchanger();
        art.magnetizer();
    }
}
