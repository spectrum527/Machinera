/* Original 16 px battery icons. Run with java tools/art/BatterySprites.java. */
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import javax.imageio.ImageIO;

class BatterySprites {
    static void draw(String name, int dark, int mid, int light, String... rows) throws IOException {
        var image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < rows.length; y++) {
            String row = rows[y];
            if (row.length() != 16) throw new IllegalArgumentException(row);
            for (int x = 0; x < 16; x++) {
                char c = row.charAt(x);
                if (c == '.') continue;
                int rgb = switch (c) {
                    case '#' -> 0x14202f;
                    case 's' -> 0x435469;
                    case 'm' -> 0x8296aa;
                    case 'a' -> 0xc6d5de;
                    case 'w' -> 0xf3ffff;
                    case 'r' -> 0xf65c49;
                    case 'g' -> 0xffc466;
                    case '1' -> dark;
                    case '2' -> mid;
                    case '3' -> light;
                    default -> throw new IllegalArgumentException(row);
                };
                image.setRGB(x, y, rgb | 0xff000000);
            }
        }
        ImageIO.write(image, "png", Path.of("assets/mhera/textures/items/battery", name + ".png").toFile());
    }

    public static void main(String[] args) throws IOException {
        draw("lead_acid_battery", 0x80522e, 0xe39636, 0xffe195,
                "................",
                "................",
                "..####....####..",
                "..#wa#....#gr#..",
                ".##############.",
                "#maaaaaaaaaaaas#",
                "#s############s#",
                "#amssssssssssms#",
                "#am1111111111ms#",
                "#am3232323231ms#",
                "#am2222222221ms#",
                "#am1111111111ms#",
                "#smssssssssssms#",
                ".##############.",
                "................",
                "................");
        draw("lithium_iron_phosphate_battery", 0x126054, 0x28b28b, 0xa2fbb4,
                ".....######.....",
                ".....#wggs#.....",
                "...##########...",
                "..#waaaaaaams#..",
                "..#amssssssms#..",
                "..#s########s#..",
                "..#3322222221#..",
                "..#32222ww221#..",
                "..#3222ww2221#..",
                "..#322wwww221#..",
                "..#32222w2221#..",
                "..#3222w22221#..",
                "..#1111111111#..",
                "..#maaaaaaams#..",
                "...##########...",
                "................");
        draw("ternary_lithium_battery", 0x492678, 0x9552cd, 0xe6affe,
                "...###....###...",
                "..#aga#..#aga#..",
                "..############..",
                ".#waaaa##waaaa#.",
                ".#amssm##amssm#.",
                ".#s####ss####s#.",
                ".#332211112231#.",
                ".#3221sggs1221#.",
                ".#3221sgs11221#.",
                ".#3221sggg1221#.",
                ".#322111gs1221#.",
                ".#32211gs11221#.",
                ".#111111111111#.",
                ".#maams##maams#.",
                "..############..",
                "................");
    }
}
