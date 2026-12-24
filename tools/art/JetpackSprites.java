/* Original 16 px equipment icons. Run with java tools/art/JetpackSprites.java. */
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import javax.imageio.ImageIO;

class JetpackSprites {
    static void draw(String name, String... rows) throws IOException {
        var image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        if (rows.length != 16) throw new IllegalArgumentException(name);
        for (int y = 0; y < 16; y++) {
            if (rows[y].length() != 16) throw new IllegalArgumentException(rows[y]);
            for (int x = 0; x < 16; x++) {
                int rgb = switch (rows[y].charAt(x)) {
                    case '.' -> -1;
                    case '#' -> 0x101927;
                    case 's' -> 0x39475b;
                    case 'm' -> 0x74889c;
                    case 'a' -> 0xc1d4df;
                    case 'w' -> 0xf3ffff;
                    case 'g' -> 0xffb537;
                    case 'y' -> 0xffec7a;
                    case 'b' -> 0x167f9d;
                    case 'c' -> 0x49dce6;
                    case 'o' -> 0xc45a20;
                    case 'r' -> 0xff7447;
                    default -> throw new IllegalArgumentException(rows[y]);
                };
                if (rgb >= 0) image.setRGB(x, y, rgb | 0xff000000);
            }
        }
        ImageIO.write(image, "png", Path.of("assets/mhera/textures/items/armor", name + ".png").toFile());
    }

    public static void main(String[] args) throws IOException {
        draw("compressed_gas_jetpack",
                "...##......##...",
                "..#ga#....#ag#..",
                ".#wams####swam#.",
                ".#wwam#ss#awam#.",
                ".#waam#mm#waam#.",
                ".#bccb#ss#bccb#.",
                ".#cwcb#ww#cwcb#.",
                ".#cwcb#gb#cwcb#.",
                ".#bccb#ss#bccb#.",
                ".#waam#mm#waam#.",
                ".#aams#ss#aams#.",
                "..#ms######ms#..",
                "..#gs#....#gs#..",
                ".#amsm#..#amsm#.",
                ".######..######.",
                "................");
        draw("high_voltage_electric_jetpack",
                "....##....##....",
                "..##ga####ag##..",
                ".#wams#mm#smaw#.",
                ".#as#saaaasm#sa#",
                "#msy#ms##sm#ysm#",
                "#sog#s#yy#s#gos#",
                "#sog##yg####gos#",
                "#sog#yyyyyg#gos#",
                "#sog####gy##gos#",
                "#msy#s#yy#s#ysm#",
                "#as##ms##sm##sa#",
                ".#amss####ssma#.",
                ".#rgo#....#ogr#.",
                ".#ssm#....#mss#.",
                "#ammms#..#smmma#",
                "#######..#######");
    }
}
