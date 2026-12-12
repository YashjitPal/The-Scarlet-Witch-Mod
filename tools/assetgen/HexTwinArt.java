import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** The twins' period suits and the six sets of frames fitted to Speed's animated head item. */
final class HexTwinArt {
    private static final String[] ERAS = {"1950s", "1960s", "1970s", "1980s", "2000s", "present"};

    private static final PeopleArt.Outfit[] BILLY = {
        new PeopleArt.Outfit(PeopleArt.Top.SHIRT, 0xe9e7dd, 0xbfc6c3, PeopleArt.Sleeves.LONG, PeopleArt.Pattern.NONE, 0, 0x45505a, PeopleArt.Extra.TIE, 0x865658, PeopleArt.Bottom.TROUSERS, 0x3d424c, 0x302c2c),
        new PeopleArt.Outfit(PeopleArt.Top.TURTLENECK, 0x324962, 0x26344b, PeopleArt.Sleeves.LONG, PeopleArt.Pattern.NONE, 0, 0, PeopleArt.Extra.SCARF, 0xba594e, PeopleArt.Bottom.TROUSERS, 0x514f57, 0x362d31),
        new PeopleArt.Outfit(PeopleArt.Top.SHIRT, 0xe5c8a0, 0xd9ad75, PeopleArt.Sleeves.LONG, PeopleArt.Pattern.CHECKS, 0x9a5243, 0x51687a, PeopleArt.Extra.BELT, 0x604431, PeopleArt.Bottom.FLARES, 0x4b6179, 0x533c30),
        new PeopleArt.Outfit(PeopleArt.Top.TEE, 0x3171ac, 0x20355f, PeopleArt.Sleeves.LONG, PeopleArt.Pattern.NONE, 0, 0, PeopleArt.Extra.SCARF, 0xd54c4c, PeopleArt.Bottom.LEGGINGS, 0x28385c, 0xa94249),
        new PeopleArt.Outfit(PeopleArt.Top.HOODIE, 0x444f6b, 0x212d43, PeopleArt.Sleeves.LONG, PeopleArt.Pattern.NONE, 0, 0x7b414b, PeopleArt.Extra.NONE, 0, PeopleArt.Bottom.JEANS, 0x42506a, 0x292d35),
        new PeopleArt.Outfit(PeopleArt.Top.SWEATER, 0x243447, 0x516a8d, PeopleArt.Sleeves.LONG, PeopleArt.Pattern.STRIPES, 0x394e68, 0, PeopleArt.Extra.SCARF, 0x933c50, PeopleArt.Bottom.JEANS, 0x2e323d, 0x464958)
    };
    private static final PeopleArt.Outfit[] TOMMY = {
        new PeopleArt.Outfit(PeopleArt.Top.TEE, 0xe4e4d8, 0xb4b6a8, PeopleArt.Sleeves.LONG, PeopleArt.Pattern.NONE, 0, 0x465954, PeopleArt.Extra.BELT, 0x483d38, PeopleArt.Bottom.JEANS, 0x505761, 0x332e2d),
        new PeopleArt.Outfit(PeopleArt.Top.POLO, 0x4f9275, 0xdbdfc8, PeopleArt.Sleeves.SHORT, PeopleArt.Pattern.STRIPES, 0xaac6ac, 0, PeopleArt.Extra.NONE, 0, PeopleArt.Bottom.TROUSERS, 0x495657, 0xe2ddca),
        new PeopleArt.Outfit(PeopleArt.Top.TEE, 0xddac56, 0xa96c31, PeopleArt.Sleeves.LONG, PeopleArt.Pattern.STRIPES, 0xaa6537, 0x687346, PeopleArt.Extra.BELT, 0x61412c, PeopleArt.Bottom.FLARES, 0x576879, 0x664634),
        new PeopleArt.Outfit(PeopleArt.Top.SWEATER, 0x3e9668, 0x255746, PeopleArt.Sleeves.LONG, PeopleArt.Pattern.NONE, 0, 0, PeopleArt.Extra.NONE, 0, PeopleArt.Bottom.LEGGINGS, 0x286849, 0xe4e6ce),
        new PeopleArt.Outfit(PeopleArt.Top.HOODIE, 0x626958, 0xa3af84, PeopleArt.Sleeves.LONG, PeopleArt.Pattern.BLOCKS, 0x373f3b, 0, PeopleArt.Extra.NONE, 0, PeopleArt.Bottom.JEANS, 0x536171, 0xd3d5c4),
        new PeopleArt.Outfit(PeopleArt.Top.TURTLENECK, 0x295b4c, 0x153c36, PeopleArt.Sleeves.LONG, PeopleArt.Pattern.BLOCKS, 0x478d61, 0, PeopleArt.Extra.NONE, 0, PeopleArt.Bottom.LEGGINGS, 0x293e3d, 0xd1dfca)
    };

    // Front halves, read from the nose to the temple. A stepped rim surrounds opaque colored glass.
    private static final String[][] FRAMES = {
        {".rrrrrr..", "rrhllldr.", "blddddlrr", ".rddddlr.", "..rrrrr.."}, // leather motoring goggles
        {"....rrrrr", ".rrrhllrr", "brlldddr.", ".rdddlr..", "..rrrr..."}, // upswept acetate
        {"..rrrrrr.", ".rhlllldr", "brllddddr", ".rdddddr.", "..rdldr..", "...rrr..."}, // amber aviators
        {"rrrrrrrrr", "hlllllhhr", "lllddhllr", "bdddlllr.", ".rrrrrr.."}, // one-piece ski shield
        {".....rrrr", "..rrrhllr", "brllhllr.", ".rlldlr..", "..rrrr..."}, // swept sport glasses
        {"...rrrrrr", ".rrhllllr", "blllllddr", ".rdddddr.", "..rrrrr.."} // low-profile racing frame
    };
    // Strap, rim, dark glass, lens, glint.
    private static final int[][] GLASS = {
        {0x493b33, 0x947d62, 0x485253, 0x778784, 0xc8ccc0},
        {0x2e3632, 0xe2dbc1, 0x28514c, 0x447e70, 0xa6cfc0},
        {0x624530, 0xd7ae62, 0x83512d, 0xb17a3e, 0xf0cd83},
        {0x41405a, 0xdb396a, 0x344c83, 0x558bb0, 0x9ce5dd},
        {0x333939, 0x808d85, 0x384d38, 0x698255, 0xb6cba2},
        {0x183c34, 0x354f47, 0x356a62, 0x65a69b, 0xc1ebd8}
    };

    public static void main(String[] args) throws IOException {
        generate(Path.of("common/src/main/resources/assets/scarlet"));
    }

    static void generate(Path assets) throws IOException {
        BufferedImage hair = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        SpeedArt.hair(hair);
        for (int i = 0; i < ERAS.length; i++) {
            for (boolean slim : new boolean[]{false, true}) {
                String file = ERAS[i] + (slim ? "_slim" : "") + ".png";
                BufferedImage jacket = PeopleArt.outfit(BILLY[i], slim);
                BufferedImage runner = PeopleArt.outfit(TOMMY[i], slim);
                int scale = runner.getWidth() / 64;
                Graphics2D g = runner.createGraphics();
                g.drawImage(hair, 0, 0, 64 * scale, 16 * scale, 0, 0, 64, 16, null);
                g.dispose();
                // On the breast of early jackets, then full-chest graphics on the sportswear.
                stitch(runner, i < 3 ? 25 : 20, i < 3 ? 22 : 20, i < 3 ? 1 : 2, 0xe2e5ca,
                        "..##", ".##.", "###.", ".#..", "#...");
                stitch(jacket, 25, 22, 1, i == 0 ? 0xbbbdba : 0xa9d2e3, ".#.", "###", ".#.");
                AssetGen.writePng(jacket, assets.resolve("textures/entity/outfit/billy/" + file));
                AssetGen.writePng(runner, assets.resolve("textures/entity/outfit/tommy/" + file));
            }
            writeFrame(assets, i);
        }
    }

    private static void stitch(BufferedImage skin, int u, int v, int size, int rgb, String... rows) {
        // Place the embroidery on the outer chest so jackets and seams never cover it.
        int scale = skin.getWidth() / 64;
        for (int y = 0; y < rows.length; y++) for (int x = 0; x < rows[y].length(); x++) {
            if (rows[y].charAt(x) != '#') continue;
            for (int dy = 0; dy < size; dy++) for (int dx = 0; dx < size; dx++) {
                skin.setRGB(u * scale + x * size + dx, (v + 16) * scale + y * size + dy, 0xff000000 | rgb);
            }
        }
    }

    private static void writeFrame(Path assets, int era) throws IOException {
        String name = "goggles/" + ERAS[era];
        BufferedImage palette = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            palette.setRGB(x, y, 0xff000000 | GLASS[era][Math.min(4, x / 2)]);
        }
        AssetGen.writePng(palette, assets.resolve("textures/item/" + name + ".png"));
        List<String> pieces = new ArrayList<>();
        for (int dir : new int[]{-1, 1}) {
            String[] art = FRAMES[era];
            for (int row = 0; row < art.length; row++) {
                String line = art[row];
                for (int start = 0; start < line.length();) {
                    char mark = line.charAt(start);
                    int end = start + 1;
                    while (end < line.length() && line.charAt(end) == mark) end++;
                    if (mark != '.') {
                        int ink = "brdlh".indexOf(mark);
                        double top = 3.45 - row * 0.51;
                        double depth = ink <= 1 ? -5.20 : -5.11;
                        SpeedArt.box(pieces, dir > 0 ? start * .52 : -end * .52, top - .51, depth,
                                dir > 0 ? end * .52 : -start * .52, top, -4.73, ink);
                    }
                    start = end;
                }
            }
            double x = dir > 0 ? 4.47 : -4.72;
            SpeedArt.box(pieces, x, 2.00, -4.86, x + .25, 2.87, 4.56, 0);
            SpeedArt.box(pieces, x - .04, 2.10, -4.12, x + .29, 2.72, -2.74, 1);
        }
        SpeedArt.box(pieces, -4.68, 2.00, 4.40, 4.68, 2.87, 4.65, 0);
        String model = """
                {"textures":{"metal":"scarlet:item/%s","particle":"#metal"},
                 "display":{"head":{"rotation":[0,0,0],"translation":[0,0,0],"scale":[1,1,1]}},
                 "elements":[%s]}
                """.formatted(name, String.join(",\n", pieces));
        AssetGen.writeText(model, assets.resolve("models/item/" + name + ".json"));
        AssetGen.writeText("{\"model\":{\"type\":\"minecraft:model\",\"model\":\"scarlet:item/" + name + "\"}}\n",
                assets.resolve("items/" + name + ".json"));
    }
}
