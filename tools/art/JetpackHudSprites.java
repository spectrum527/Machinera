/* Machinera flight instruments. Regenerate with java tools/art/JetpackHudSprites.java. */
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

import javax.imageio.ImageIO;

class JetpackHudSprites {
    private static final BufferedImage SHEET =
            new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
    // Outer glow, shadow, lamp, bright edge. The last row also marks the reserve.
    private static final int[][] LAMPS = {
        {0x133c50, 0x127eaa, 0x23d8f5, 0xb3f6ff},
        {0x123d38, 0x1b957b, 0x47e7af, 0xbfffe1},
        {0x4d3116, 0xbd6014, 0xffaf30, 0xffec94},
        {0x4a2023, 0xb33622, 0xff6440, 0xffc393}
    };

    private static void box(int x, int y, int w, int h, int color) {
        for (int j = y; j < y + h; j++)
            for (int i = x; i < x + w; i++) SHEET.setRGB(i, j, 0xff000000 | color);
    }

    private static void shell(int y) {
        // Three-pixel steel rim and chamfered corners.
        box(2, y, 112, 32, 0x161e2a);
        box(1, y + 1, 114, 30, 0x161e2a);
        box(0, y + 2, 116, 28, 0x161e2a);
        box(2, y + 1, 112, 30, 0x536172);
        box(1, y + 2, 114, 28, 0x536172);
        box(2, y + 1, 111, 1, 0xe0ebf4);
        box(1, y + 2, 1, 27, 0xd0deec);
        for (int i = 2; i < 30; i++) box(2, y + i, 112, 1, i % 3 == 0 ? 0x9aa9bc : 0xacb9c8);
        for (int x : new int[] {2, 112}) {
            for (int h : new int[] {2, 28}) {
                box(x, y + h, 2, 2, 0x414e5d);
                box(x, y + h, 1, 1, 0xe1edf6);
                box(x + 1, y + h + 1, 1, 1, 0x1d2733);
            }
        }
        for (int x : new int[] {4, 28}) {
            int w = x == 4 ? 23 : 84;
            box(x, y + 4, w, 25, 0xe1e9f5);
            box(x, y + 3, w, 25, 0x566577);
            box(x, y + 4, w - 1, 24, 0x080e17);
            box(x + 1, y + 5, w - 2, 22, 0x152331);
            for (int i = 6; i < 27; i += 2) box(x + 1, y + i, w - 2, 1, 0x111d29);
        }
        box(30, y + 16, 79, 1, 0x233746);
        box(31, y + 18, 51, 8, 0x040a11);
        for (int i = 0; i < 10; i++) {
            box(32 + i * 5, y + 19, 4, 6, 0x263644);
            box(32 + i * 5, y + 19, 4, 1, 0x354856);
        }
    }

    private static void badge(int x, int y, int[] lamp, String... rows) {
        for (int j = 0; j < rows.length; j++) {
            for (int i = 0; i < rows[j].length(); i++) {
                int color =
                        switch (rows[j].charAt(i)) {
                            case '.' -> -1;
                            case '#' -> 0x060d18;
                            case 's' -> 0x455469;
                            case 'm' -> 0x8596a9;
                            case 'w' -> 0xe5f5ff;
                            case '0', '1', '2', '3' -> lamp[rows[j].charAt(i) - '0'];
                            default -> throw new IllegalArgumentException(rows[j]);
                        };
                if (color != -1) box(x + i, y + j, 1, 1, color);
            }
        }
    }

    private static void paint(int mode) {
        int y = mode * 32;
        int[] lamp = LAMPS[mode];
        shell(y);
        // Top-row status lights leave space for the live speed in jet mode.
        if (mode != 2) {
            for (int i = 0; i < 3; i++) {
                int x = 97 + i * 4;
                box(x, y + 9, 3, 4, lamp[0]);
                box(x, y + 9, 2, 3, lamp[mode == 3 || i == 2 ? 2 : 1]);
                box(x, y + 9, 2, 1, lamp[3]);
            }
        }
        if (mode < 2) {
            badge(
                    7,
                    y + 7,
                    lamp,
                    "...##.......##...",
                    "..#wm#.....#wm#..",
                    ".#wwwm#####wwwm#.",
                    ".#mssm#msm#mssm#.",
                    ".#m32s#mwm#m32s#.",
                    ".#m32s#sss#m32s#.",
                    ".#m32s#222#m32s#.",
                    ".#m21s#111#m21s#.",
                    ".#wmmm#####wmmm#.",
                    "..#sm#.....#sm#..",
                    ".#mmms#...#mmms#.");
            if (mode == 0)
                badge(
                        7,
                        y + 18,
                        lamp,
                        "..1221.....1221..",
                        "..2332.....2332..",
                        "..1221.....1221..",
                        "...22.......22...",
                        "...11.......11...",
                        "...00.......00...");
            else
                badge(
                        7,
                        y + 18,
                        lamp,
                        "..1221.....1221..",
                        "...22.......22...",
                        ".................",
                        "01233321012333210",
                        "..01110...01110..");
        } else if (mode == 2) {
            badge(
                    6,
                    y + 8,
                    lamp,
                    ".....33....33......",
                    ".....323...323.....",
                    "......323...323....",
                    ".......323...323...",
                    "..111...323...323..",
                    ".02222...323...323.",
                    "..........323...323",
                    "0333333...3221..322",
                    "..........321...321",
                    ".02222...321...321.",
                    "..111...321...321..",
                    ".......321...321...",
                    "......321...321....",
                    ".....321...321.....",
                    ".....21....21......");
        } else {
            badge(
                    6,
                    y + 8,
                    lamp,
                    "........030........",
                    ".......03230.......",
                    ".......32#23.......",
                    "......32###23......",
                    ".....032#w#230.....",
                    ".....32##w##23.....",
                    "....32###w###23....",
                    "...032###w###230...",
                    "...32####w####23...",
                    "..32###########23..",
                    ".032#####w#####230.",
                    ".32#############23.",
                    "0322222222222222230",
                    ".11111111111111111.");
        }
        // Clip this strip to the remaining charge. Leave the gaps transparent.
        for (int i = 0; i < 10; i++) {
            int x = 5 * i, v = 128 + 8 * mode;
            box(x, v, 4, 6, lamp[2]);
            box(x, v, 4, 1, lamp[3]);
            box(x, v + 4, 4, 2, lamp[1]);
            box(x, v + 5, 4, 1, lamp[0]);
        }
    }

    public static void main(String[] args) throws IOException {
        for (int i = 0; i < 4; i++) paint(i);
        ImageIO.write(SHEET, "png", Path.of("assets/mhera/textures/gui/jetpack_hud.png").toFile());
    }
}
