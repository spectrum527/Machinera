import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

import javax.imageio.ImageIO;

/** Pixel art for the paired 250 by 242 pixel reactor control panels. Run from the repo root. */
final class ReactorPanels {
    private static final Path GUI = Path.of("assets/mhera/textures/gui");
    private static final int INK = 0x293646,
            STEEL = 0x758494,
            WHITE = 0xdce5ed,
            SHADOW = 0x526071,
            BLACK = 0x0d1621,
            BLUE = 0x46b9c9,
            ORANGE = 0xe69845;
    private final BufferedImage panel = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
    private final BufferedImage standard;

    private ReactorPanels(BufferedImage standard) {
        this.standard = standard;
    }

    private void box(int x, int y, int w, int h, int color) {
        for (int i = 0; i < w; i++)
            for (int j = 0; j < h; j++) panel.setRGB(x + i, y + j, 0xff000000 | color);
    }

    private void slot(int x, int y) {
        for (int i = 0; i < 18; i++)
            for (int j = 0; j < 18; j++)
                panel.setRGB(x + i - 1, y + j - 1, standard.getRGB(103 + i, 7 + j));
    }

    private void recess(int x, int y, int w, int h) {
        box(x, y, w, h, WHITE);
        box(x, y, w - 1, h - 1, SHADOW);
        box(x + 1, y + 1, w - 2, h - 2, BLACK);
        for (int i = 2; i < h - 2; i++)
            box(x + 2, y + i, w - 4, 1, i % 3 == 0 ? 0x1d2a38 : 0x192533);
    }

    private void bolt(int x, int y) {
        box(x, y, 3, 3, WHITE);
        box(x, y, 2, 2, SHADOW);
        box(x + 1, y, 1, 1, INK);
    }

    private void warning(int left) {
        for (int i = 0; i < 24; i++)
            for (int j = 0; j < 3; j++)
                box(left + i, 10 + j, 1, 1, (i + j) % 8 < 4 ? 0xd5a445 : 0x35404c);
    }

    private void gauge(int x, int y, int h, int color) {
        recess(x - 9, y - 2, 18, h + 4);
        box(x - 7, y, 14, h, BLACK);
        box(x - 7, y, 1, h, INK);
        for (int i = 0; i <= h; i += 5) {
            int w = i % 10 == 0 ? 4 : 2;
            box(x - 11 - w, y + h - i, w, 1, SHADOW);
            box(x + 10, y + h - i, w, 1, SHADOW);
        }
        box(x - 6, y - 3, 12, 1, color);
    }

    private void side(int x, boolean right, boolean fluid) {
        int accent = right ? ORANGE : BLUE;
        if (fluid) {
            slot(x - 8, 25);
            slot(x - 8, 115);
            gauge(x, 53, 50, accent);
            for (int y : new int[] {44, 106}) {
                box(x - 1, y, 2, 3, INK);
                for (int j = 0; j < 3; j++) box(x - 3 + j, y + 2 + j, 6 - 2 * j, 1, INK);
            }
        } else if (!right) {
            // Recessed thermometer with a graduated scale.
            box(x - 3, 27, 6, 12, SHADOW);
            box(x - 2, 28, 4, 11, WHITE);
            box(x - 1, 30, 2, 10, 0xc86a38);
            box(x - 4, 37, 8, 5, INK);
            box(x - 3, 38, 6, 3, ORANGE);
            gauge(x, 51, 60, ORANGE);
        } else {
            // Rows on the chamber indicator correspond to the six expansion blocks.
            for (int j = 0; j < 6; j++) {
                int y = 45 + j * 11;
                recess(x - 10, y, 20, 9);
                box(x - 14, y + 3, 3, 2, SHADOW);
                box(x + 11, y + 3, 3, 2, SHADOW);
            }
        }
        gauge(x, 176, 40, accent);
        box(x - 13, 222, 26, 1, STEEL);
    }

    private void paint(boolean fluid) throws IOException {
        for (int y = 0; y < 242; y++)
            for (int x = 0; x < 250; x++) {
                int sx = x < 8 ? x : x >= 242 ? x - 186 : 8 + (x - 8) % 48;
                int sy = y < 8 ? y : y >= 234 ? y - 178 : 8 + (y - 8) % 48;
                panel.setRGB(x, y, standard.getRGB(16 + sx, 16 + sy));
            }
        warning(11);
        warning(215);
        for (int x : new int[] {5, 242}) for (int y : new int[] {5, 234}) bolt(x, y);
        box(9, 18, 232, 1, 0x8695a5);
        box(9, 19, 232, 1, WHITE);
        box(42, 22, 166, 112, SHADOW);
        box(43, 23, 164, 110, INK);
        for (int i = 0; i < 9; i++) {
            for (int j = 0; j < 6; j++) slot(45 + 18 * i, 25 + 18 * j);
            for (int j = 0; j < 3; j++) slot(45 + 18 * i, 161 + 18 * j);
            slot(45 + 18 * i, 219);
        }
        side(22, false, fluid);
        side(228, true, fluid);
        recess(7, 136, 116, 20);
        recess(127, 136, 116, 20);
        box(12, 151, 106, 2, BLACK);
        box(132, 151, 106, 2, BLACK);
        // Two strips of the same 18px tile fit in the footer of the atlas.
        for (int y = 0; y < 18; y++)
            for (int x = 0; x < 18; x++) {
                int col = 0x576779;
                if (x == 0 || y == 0) col = 0x728295;
                if (x == 17 || y == 17) col = 0x344457;
                if (x >= 4 && x <= 13 && y >= 6 && y <= 11) col = y % 2 == 0 ? 0x374759 : 0x67788c;
                if ((x == 2 || x == 15) && (y == 2 || y == 15)) col = 0x3f5062;
                box(x + y / 9 * 18, 244 + y % 9, 1, 1, col);
            }
        ImageIO.write(
                panel,
                "png",
                GUI.resolve("guinuclearreactor" + (fluid ? "fluid" : "") + ".png").toFile());
    }

    public static void main(String[] args) throws IOException {
        var standard = ImageIO.read(GUI.resolve("common.png").toFile());
        for (boolean fluid : new boolean[] {false, true}) new ReactorPanels(standard).paint(fluid);
    }
}
