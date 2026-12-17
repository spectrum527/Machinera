import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import javax.imageio.ImageIO;

/** Original 16 px chemistry sprites. Run with java tools/art/ChemistrySprites.java from the root. */
final class ChemistrySprites {
    private static final Path OUT = Path.of("assets/mhera/textures");

    private static void save(String path, BufferedImage image) throws Exception {
        Path file = OUT.resolve(path + ".png");
        Files.createDirectories(file.getParent());
        ImageIO.write(image, "png", file.toFile());
    }

    private static void sprite(String name, int[] palette, String... rows) throws Exception {
        var image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int y = (16 - rows.length) / 2;
        for (String row : rows) {
            if (row.length() > 16) throw new IllegalArgumentException(name);
            int x = (16 - row.length()) / 2;
            for (char code : row.toCharArray()) {
                if (code != '.') image.setRGB(x, y, 0xff000000 | palette[code - '0']);
                x++;
            }
            y++;
        }
        save("items/resource/" + name, image);
    }

    private static void fluid(String name, int color, boolean gas) throws Exception {
        int[] levels = {62, 78, 96, 117, 140};
        int[] palette = new int[5];
        for (int i = 0; i < levels.length; i++) {
            int tone = gas ? (145 + i * 25) << 24 : 0xff000000;
            for (int shift = 0; shift < 24; shift += 8) {
                int value = (color >> shift) & 255;
                value = Math.min(255, value * levels[i] / 100 + (i == 4 ? 35 : 0));
                tone |= value << shift;
            }
            palette[i] = tone;
        }
        var cell = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        var bucket = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        var rng = new Random(name.hashCode());
        for (int y = 3; y <= 12; y++) {
            for (int x = 6; x <= 9; x++) {
                int step = x == 9 ? 1 : x == 6 ? 3 : 2;
                if (y == 3) step = x < 8 ? 4 : 3;
                if (y == 12) step--;
                if (gas && rng.nextInt(4) == 0) step = rng.nextBoolean() ? 1 : 4;
                if (!gas && x == 7 && (y == 5 || y == 9)) step = 4;
                cell.setRGB(x, y, palette[step]);
            }
        }
        for (int y = 3; y <= 5; y++) {
            int margin = y == 3 ? 4 : y == 4 ? 3 : 5;
            for (int x = margin; x < 16 - margin; x++) {
                int step = (x == margin || x == 15 - margin) ? 1 : 2 + rng.nextInt(2);
                if (y == 4 && (x == 5 || x == 6)) step = 4;
                if (y == 3 && x >= 9) step = 1;
                bucket.setRGB(x, y, palette[step]);
            }
        }
        save("items/bucket_contents/" + name, bucket);
        save("items/cell/" + name + "_cell", cell);
    }

    private static void gypsum(boolean paper) throws Exception {
        var rng = new Random(paper ? 452 : 157);
        var tile = new BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int v = paper ? 0xe8dec9 : 0xdbd9d1;
                v += (rng.nextInt(paper ? 7 : 15) - (paper ? 3 : 7)) * 0x010101;
                if (paper) {
                    if (x == 0 || y == 0) v = 0xf9eed7;
                    if (x == 15 || y == 15) v = 0xb7a990;
                    if ((x == 2 || x == 13) && (y == 2 || y == 13)) v = 0x8f8981;
                    if ((x == 2 || x == 13) && (y == 3 || y == 14)) v = 0xfcf5e3;
                } else {
                    int grain = Math.floorMod(x - 2 * y + (x / 4), 11);
                    if (grain < 2 && rng.nextBoolean()) v = grain == 1 ? 0xf1eee4 : 0xc9c7c2;
                    if (rng.nextInt(20) == 0) v = 0xfaf9ef;
                }
                tile.setRGB(x, y, v);
            }
        }
        save("blocks/resource/gypsum_" + (paper ? "board" : "block"), tile);
    }

    public static void main(String[] args) throws Exception {
        for (String line : Files.readAllLines(Path.of("spec/registry/industrial-fluids.tsv"))) {
            String[] fields = line.split("\t");
            switch (fields[0]) {
                case "sulfur_dioxide", "sulfur_trioxide", "sulfuric_acid", "hydrochloric_acid",
                        "sodium_silicate_solution", "hydrolysate" ->
                        fluid(fields[0], Integer.parseUnsignedInt(fields[3], 16), Integer.parseInt(fields[4]) <= 0);
            }
        }
        gypsum(false);
        gypsum(true);
        sprite("dust/gypsum", new int[]{0x564d50,0x968579,0xb9aa99,0xd6cbbc,0xefe5d7,0xfffdf3},
            "00","0440","054430","00454320","0443443320","053454342210","04434323123110",
            "03443432212110",".023322311110.","..0012111100..","000000");
        sprite("dust/sodium_sulfate", new int[]{0x344961,0x748ba3,0x9db9d0,0xc4e1ec,0xe2f6fc,0xffffff},
            ".00...","0530..","05421.00","0.054321540","0452043125310","0535542433310","03542254322210",
            "04435423211110","0232313312100","..001112100..","00000");
        sprite("dust/steel", new int[]{0x192734,0x374857,0x516474,0x788f9d,0xa7becc,0xeaf7fc},
            "00","0430","053220","04344210","0352313210","043425132110","05314321232110",
            "03432531411110","023212121110","0011131100","000000");
        sprite("precipitated_silica",new int[]{0x5c506a,0x978dab,0xb6b0cd,0xdedaf0,0xf3f4fd,0xffffff},
            "0000..","055540.","0055443300","05444345540","0554553433220","05454445543120","04434554432110",
            "0033243322100","002222110","000000");
        sprite("reinforced_rubber",new int[]{0x121a24,0x222e39,0x384857,0x586e7d,0xaab6b5,0xe9ecd9},
            "000000..","0333333000","032222233300","0321132222330","00222112212220","04500112211100","02544000110030",
            "00325443003220","04400354432200","0124440030020","001223442110","0001221110","..000000");
        sprite("kelp_extract", new int[]{0x17231d,0x263923,0x3c5327,0x60792c,0x8c9e32,0xc0ce58,
                0xfff7b5,0x4b321a,0xa86f20,0xf5bd54},
            "........00....",
            ".......060....",
            "......0540....",
            ".....06530....",
            "....0544210...",
            "..0065438320..",
            ".054349783210.",
            ".063783432210.",
            "05427833277110",
            "04332432211120",
            "03221111234210",
            ".012344332110.",
            "..0111111100..",
            "....000000....");
        sprite("boiler_descaler",new int[]{0x26323e,0x1b5273,0x2386a1,0x62cbcf,0xc1eeed,0xffffff,0xad402b,0xf38a38},
            "000000","0777760","0666660","044440","05554430","0544333320","0543333320","0322222220","0222252210",
            "0222555210","0232252110","0311111120","0433222110","022211110","0000000");
    }
}
