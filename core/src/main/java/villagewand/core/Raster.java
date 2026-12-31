package villagewand.core;

import java.util.HashMap;
import java.util.Map;

/** Small orthographic ray caster used for the preview picture in the menu. */
public final class Raster {
    private Raster() {}
    public interface Source { String get(int x, int y, int z); }

    public static int[] blueprint(Blueprint b, int w, int h, double yaw, int background) { return blueprint(b, w, h, yaw, background, 0); }
    /** With a cell size, the ground shows the building grid as a checkerboard. */
    public static int[] blueprint(Blueprint b, int w, int h, double yaw, int background, int cell) {
        int[] q = b.bounds(false).clone(); if (cell > 0) { q[0] = Math.min(q[0], -4); q[1] = Math.min(q[1], -4); q[2] += 3; q[3] += 3; } return render((x, y, z) -> { String s = b.get(x, y, z); if (s != null) return s.startsWith("#plant") ? s.substring(s.indexOf(':') + 1) : s; return y == -b.raise && x >= q[0] - 1 && x <= q[2] + 1 && z >= q[1] - 1 && z <= q[3] + 1 ? (cell > 0 && (Math.floorDiv(x, cell) + Math.floorDiv(z, cell) & 1) != 0 ? "moss_block" : "grass_block") : y < 0 && y > -b.raise && b.isFoot(x, z) ? (b.stilts ? null : Blocks.id(Style.mix(b.baseMix, x, y, z))) : null; }, q[0] - 1, -b.raise, q[1] - 1, q[2] + 2, q[4] + 1, q[3] + 2, w, h, yaw, .56, background);
    }

    public static int[] render(Source s, int x0, int y0, int z0, int x1, int y1, int z1, int w, int h, double yaw, double pitch, int bg) {
        int[] px = new int[w * h]; java.util.Arrays.fill(px, bg); double cy = Math.cos(yaw), sy = Math.sin(yaw), cp = Math.cos(pitch), sp = Math.sin(pitch);
        // view direction (into the scene), right and up vectors
        double dx = sy * cp, dy = -sp, dz = cy * cp, rx = -cy, rz = sy, ux = sy * sp, uy = cp, uz = cy * sp; double mx = (x0 + x1) / 2.0, my = (y0 + y1) / 2.0, mz = (z0 + z1) / 2.0, hw = 0, hh = 0;
        for (int i = 0; i < 8; i++) { double a = ((i & 1) == 0 ? x0 : x1) - mx, b = ((i & 2) == 0 ? y0 : y1) - my, c = ((i & 4) == 0 ? z0 : z1) - mz; hw = Math.max(hw, Math.abs(a * rx + c * rz)); hh = Math.max(hh, Math.abs(a * ux + b * uy + c * uz)); }
        double scale = Math.max(2 * hw / (w - 2), 2 * hh / (h - 2)); double far = (x1 - x0) + (y1 - y0) + (z1 - z0); double[] hit = new double[4]; Map<String, double[][]> shapes = new HashMap<>();
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
            double a = (i + .5 - w / 2.0) * scale, b = (h / 2.0 - j - .5) * scale; double ox = mx + rx * a + ux * b - dx * far, oy = my + uy * b - dy * far, oz = mz + rz * a + uz * b - dz * far;
            double t0 = 0, t1 = 1e9; double[] o = {ox, oy, oz}, d = {dx, dy, dz}, lo = {x0, y0, z0}, hi = {x1, y1, z1}; for (int k = 0; k < 3; k++) { if (Math.abs(d[k]) < 1e-9) { if (o[k] < lo[k] || o[k] > hi[k]) t0 = 1e18; continue; } double p = (lo[k] - o[k]) / d[k], q = (hi[k] - o[k]) / d[k]; t0 = Math.max(t0, Math.min(p, q)); t1 = Math.min(t1, Math.max(p, q)); } if (t0 >= t1) continue;
            double t = t0 + 1e-6; int x = (int) Math.floor(ox + dx * t), y = (int) Math.floor(oy + dy * t), z = (int) Math.floor(oz + dz * t); int sx = dx > 0 ? 1 : -1, syy = dy > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1;
            double tx = dx == 0 ? 1e18 : ((dx > 0 ? x + 1 : x) - ox) / dx, ty = dy == 0 ? 1e18 : ((dy > 0 ? y + 1 : y) - oy) / dy, tz = dz == 0 ? 1e18 : ((dz > 0 ? z + 1 : z) - oz) / dz; double ex = Math.abs(1 / dx), ey = Math.abs(1 / dy), ez = Math.abs(1 / dz); int tint = 0; double tw = 0;
            while (t < t1) {
                String id = s.get(x, y, z);
                if (id != null && !id.equals("air")) {
                    final String key = id; double[][] bx = shapes.computeIfAbsent(key, Raster::shape); double bt = 1e18; int bf = 0;
                    for (double[] q : bx) { if (cast(ox - x, oy - y, oz - z, dx, dy, dz, q, hit) && hit[0] < bt) { bt = hit[0]; bf = (int) hit[1]; } }
                    if (bt < 1e17) { int c = color(id, bf, y); double ux2 = ox + dx * bt, uy2 = oy + dy * bt, uz2 = oz + dz * bt; double l = bf == 1 ? 1 : bf == 0 ? (dx > 0 ? .62 : .72) : .84; if (bf == 1 && dy > 0) l = .5; int qx = (int) Math.floor(ux2 * 8 + 1e-6), qy = (int) Math.floor(uy2 * 8 + 1e-6), qz = (int) Math.floor(uz2 * 8 + 1e-6); int hs = (qx * 7349 ^ qy * 9151 ^ qz * 3571) * 0x9E3779B1 >>> 28; l *= .94 + hs * .008; l *= grain(id, bf, ux2, uy2, uz2); boolean glass = id.contains("glass"); c = mul(c, l);
                        if (glass && tw == 0) { tint = c; tw = .55; } else { px[j * w + i] = 0xFF000000 | (tw > 0 ? lerp(c, tint, tw) : c); tw = -1; break; } }
                }
                if (tx < ty && tx < tz) { t = tx; tx += ex; x += sx; } else if (ty < tz) { t = ty; ty += ey; y += syy; } else { t = tz; tz += ez; z += sz; }
            }
            if (tw > 0) px[j * w + i] = 0xFF000000 | tint;
        }
        return px;
    }
    private static double grain(String id, int f, double x, double y, double z) {
        double v = y - Math.floor(y), u = f == 0 ? z : x; if (f == 1) v = z - Math.floor(z);
        if (id.contains("brick") || id.contains("tile")) { int row = (int) (v * 4); double q = u * 2 + (row & 1) * .5; q -= Math.floor(q); return v * 4 - row < .22 || q < .12 ? .82 : 1; }
        if (id.contains("planks") || id.endsWith("_slab[type=bottom]") || id.contains("stairs")) return v * 4 - Math.floor(v * 4) < .2 ? .86 : 1;
        if (id.contains("_log") || id.contains("_stem")) { double q = u * 4; return q - Math.floor(q) < .3 ? .85 : 1; }
        return 1;
    }
    private static boolean cast(double ox, double oy, double oz, double dx, double dy, double dz, double[] b, double[] out) {
        double t0 = -1e18, t1 = 1e18; int f = 0; double[] o = {ox, oy, oz}, d = {dx, dy, dz}; for (int k = 0; k < 3; k++) { if (Math.abs(d[k]) < 1e-9) { if (o[k] < b[k] || o[k] > b[k + 3]) return false; continue; } double p = (b[k] - o[k]) / d[k], q = (b[k + 3] - o[k]) / d[k]; if (p > q) { double t = p; p = q; q = t; } if (p > t0) { t0 = p; f = k; } t1 = Math.min(t1, q); } if (t0 > t1) return false; out[0] = t0; out[1] = f; return true;
    }
    private static double[] bx(double a, double b, double c, double d, double e, double f) { return new double[]{a, b, c, d, e, f}; }
    private static double[] side(String facing, double t) { switch (facing) { case "north": return bx(0, 0, 0, 1, 1, t); case "south": return bx(0, 0, 1 - t, 1, 1, 1); case "west": return bx(0, 0, 0, t, 1, 1); default: return bx(1 - t, 0, 0, 1, 1, 1); } }
    private static String prop(String s, String k, String d) { int i = s.indexOf(k + "="); if (i < 0) return d; int e = i + k.length() + 1, j = e; while (j < s.length() && s.charAt(j) != ',' && s.charAt(j) != ']') j++; return s.substring(e, j); }
    private static String opp(String f) { for (Dir d : Dir.ALL) if (d.id().equals(f)) return d.opposite().id(); return f; }
    private static double[][] shape(String s) {
        String id = Blocks.id(s), f = prop(s, "facing", "north");
        if (id.endsWith("_slab")) return new double[][]{prop(s, "type", "bottom").equals("top") ? bx(0, .5, 0, 1, 1, 1) : prop(s, "type", "bottom").equals("double") ? bx(0, 0, 0, 1, 1, 1) : bx(0, 0, 0, 1, .5, 1)};
        if (id.endsWith("_stairs")) { boolean top = prop(s, "half", "bottom").equals("top"); return new double[][]{top ? bx(0, .5, 0, 1, 1, 1) : bx(0, 0, 0, 1, .5, 1), side(f, .5)}; }
        if (id.endsWith("_fence_gate")) return new double[][]{f.equals("north") || f.equals("south") ? bx(0, .3, .43, 1, .95, .57) : bx(.43, .3, 0, .57, .95, 1)};
        if (id.endsWith("_fence")) return new double[][]{bx(.375, 0, .375, .625, 1, .625), bx(0, .7, .44, 1, .85, .56), bx(.44, .7, 0, .56, .85, 1)};
        if (id.endsWith("_wall")) return new double[][]{bx(.25, 0, .25, .75, 1, .75)};
        if (id.endsWith("torch")) return new double[][]{bx(.42, .1, .42, .58, .7, .58)}; if (id.endsWith("lantern") && !id.equals("sea_lantern")) return new double[][]{bx(.32, .05, .32, .68, .6, .68)};
        if (id.endsWith("carpet") || id.equals("snow") || id.equals("pink_petals") || id.equals("lily_pad")) return new double[][]{bx(0, 0, 0, 1, .08, 1)}; if (id.endsWith("_door")) return new double[][]{side(opp(f), .19)};
        if (id.endsWith("trapdoor")) return new double[][]{prop(s, "open", "false").equals("true") ? side(opp(f), .19) : prop(s, "half", "bottom").equals("top") ? bx(0, .81, 0, 1, 1, 1) : bx(0, 0, 0, 1, .19, 1)}; if (id.equals("ladder") || id.endsWith("wall_banner")) return new double[][]{side(opp(f), .08)};
        if (id.endsWith("_bed")) return new double[][]{bx(0, 0, 0, 1, .56, 1)}; if (id.equals("iron_chain") || id.equals("lightning_rod")) return new double[][]{bx(.4, 0, .4, .6, 1, .6)}; if (id.startsWith("potted")) return new double[][]{bx(.3, 0, .3, .7, .4, .7), bx(.35, .4, .35, .65, .9, .65)};
        if (id.equals("campfire")) return new double[][]{bx(0, 0, 0, 1, .4, 1)}; if (Blocks.kind(s) == Blocks.PLANT && !id.equals("cactus") || id.equals("wheat") || id.equals("carrots") || id.equals("potatoes") || id.equals("beetroots") || id.equals("bell") || id.equals("vine")) return new double[][]{bx(.25, 0, .25, .75, .7, .75)};
        if (id.equals("water")) return new double[][]{bx(0, 0, 0, 1, .88, 1)}; return new double[][]{bx(0, 0, 0, 1, 1, 1)};
    }

    private static final Map<String, Integer> CACHE = new java.util.concurrent.ConcurrentHashMap<>(); private static final String[] MAT; private static final int[] RGB;
    static {
        String t = "grass_block 6FA04A;short_grass 6FA04A;fern 5C8A45;dirt_path 94793F;coarse_dirt 77553B;rooted_dirt 90674C;dirt 866043;podzol 5B3F18;mud_brick 89674F;packed_mud 8E6A4F;mud 3C393C;farmland 5A3A22;moss 596D2D;"
            + "smooth_red_sandstone B5621F;red_sandstone B5621F;red_sand BE6621;sandstone DCCF9F;sand DBCFA3;water 3F63C4;lava D8641A;white_stained BFD3DA;light_blue_stained 7FB8D8;orange_stained D88738;purple_stained 8148A8;magenta_stained B65CC0;red_stained A03A3A;green_stained 5E7A33;lime_stained 80B030;cyan_stained 4C8596;blue_stained 3A50A0;brown_stained 6B4A30;light_gray_stained 9AA6A8;gray_stained 505A60;black_stained 24262A;glass A8CCD6;"
            + "white_concrete CFD5D6;light_gray_concrete 7D7D73;gray_concrete 373A3E;black_concrete 0F1014;white_terracotta D2B2A1;light_gray_terracotta 876B62;orange_terracotta A2542A;yellow_terracotta BA8523;brown_terracotta 4D3324;red_terracotta 8F3D2F;pink_terracotta A24E4F;terracotta 985E44;"
            + "mossy_cobblestone 6E775E;cobblestone 807F80;mossy_stone_brick 737A69;cracked_stone_brick 767676;stone_brick 7B7A7B;chiseled_stone 787778;smooth_stone 9F9F9F;stonecutter 7B7670;blackstone 2A242A;polished_blackstone 312E36;gilded_blackstone 4A3A2A;red_nether_brick 460709;nether_brick 2D171B;netherrack 622626;nether_wart 730302;warped_wart 167879;soul_soil 4C3A2F;soul_sand 513E32;shroomlight F09347;"
            + "dark_prismarine 345C4C;prismarine 63A095;purpur AA7EAA;deepslate_tile 373738;deepslate_brick 474748;cobbled_deepslate 4D4D51;polished_deepslate 484849;deepslate 505053;tuff 6D6E66;calcite DFE0DC;diorite BDBCBD;granite 956756;andesite 888989;basalt 504F55;quartz ECE6DF;bricks 97614F;brick_ 97614F;gravel 84807F;clay A1A6B3;"
            + "oxidized_cut_copper 529E83;weathered_cut_copper 6D9170;exposed_cut_copper 9B7A65;cut_copper BF6B50;copper C16C50;pale_oak_log 584D49;stripped_pale_oak E9D9D4;pale_oak_leaves 747A70;pale_oak E4D9D5;stripped_dark_oak 49391F;dark_oak_log 3C2F1A;dark_oak_leaves 4E7A2C;dark_oak 432B14;stripped_spruce 74593A;spruce_log 3B2611;spruce_leaves 3F6240;spruce 735531;stripped_birch C5B076;birch_log D9D7D2;birch_leaves 6F9449;birch C0AF79;"
            + "stripped_jungle AC8553;jungle_log 554419;jungle_leaves 4E9A20;jungle A07351;stripped_acacia AF5D3C;acacia_log 676157;acacia_leaves 6A9A35;acacia A85A32;stripped_mangrove 773630;mangrove_log 544329;mangrove_roots 4B3C27;mangrove_leaves 5F8F2A;mangrove 763631;stripped_cherry D79A9A;cherry_log 37212C;cherry_leaves E5ADC2;cherry E3B3AD;flowering_azalea B08A9A;azalea 657C30;stripped_bamboo C2AF4F;bamboo_block 7E8F39;bamboo_mosaic BEAB4B;bamboo C1AD50;"
            + "stripped_crimson 893A5B;crimson_stem 5C1A22;crimson 653147;stripped_warped 3A9794;warped_stem 3B3B4E;warped 2B6963;stripped_oak B1905A;oak_log 6D5533;oak_leaves 5C8F33;oak A2834F;mushroom_stem CBC5BA;red_mushroom C82E2D;brown_mushroom 957052;snow F4FBFB;packed_ice 8DB4FA;blue_ice 74A7FD;ice 91B7FD;"
            + "white_ E9ECEC;orange_ F07613;magenta_ BD44B3;light_blue_ 3AAFD9;yellow_ F8C627;lime_ 70B919;pink_ ED8DAC;light_gray_ 8E8E86;gray_ 3E4447;cyan_ 158991;purple_ 792AAC;blue_ 35399D;brown_ 724728;green_ 546D1B;red_ A12722;black_ 141519;"
            + "sea_lantern ACC7BE;soul_lantern 4FB6C0;soul 4FB6C0;lantern F0B050;torch FFD870;campfire E08830;glowstone AB8354;hay_block A68B0C;pumpkin C57718;melon 719120;bookshelf 755E3A;crafting 7F643C;furnace 6E6E6E;smoker 58534A;barrel 86643B;chest A07728;anvil 444444;cauldron 494849;composter 704623;loom 8E775C;iron_ D0D0D0;ladder 7C6137;bell FCE36B;lightning C16C50;cactus 55802A;dead_bush 6B4E28;sugar_cane 94C065;wheat A6972D;carrots 5D8A2B;potatoes 5D8A2B;beetroots 5D8A2B;target E3AAA0;dried_kelp 323A26;smithing 39383E;grindstone 8E8E8E;fletching C5B485;cartography 67564C;"
            + "poppy C8362B;tulip D06040;allium B878D8;cornflower 466AEB;orchid 2AA2E8;dandelion FFD93A;bluet E0E8D0;daisy E0E4D8;peony E0A8D8;lilac B890C0;lily 4E8A30;wither 24281C;roots 8A2434;fungus A02C2C;vine 4C7A28;stone 7E7E7E";
        String[] e = t.split(";"); MAT = new String[e.length]; RGB = new int[e.length]; for (int i = 0; i < e.length; i++) { int k = e[i].lastIndexOf(' '); MAT[i] = e[i].substring(0, k); RGB[i] = Integer.parseInt(e[i].substring(k + 1), 16); }
    }
    static int color(String s, int face, int y) {
        String id = Blocks.id(s); if (id.equals("grass_block") && face != 1) id = "dirt"; if (id.endsWith("_log") && face == 1 && s.contains("axis=y")) id = "stripped_" + (id.startsWith("stripped_") ? id.substring(9) : id);
        return CACHE.computeIfAbsent(id, k -> { for (int pass = 0; pass < 2; pass++) for (int i = 0; i < MAT.length; i++) if (pass == 0 ? k.startsWith(MAT[i]) : k.contains(MAT[i])) return RGB[i]; return 0x9A8F80; });
    }
    private static int mul(int c, double l) { return (int) Math.min(255, (c >> 16 & 255) * l) << 16 | (int) Math.min(255, (c >> 8 & 255) * l) << 8 | (int) Math.min(255, (c & 255) * l); }
    private static int lerp(int a, int b, double t) { int r = 0; for (int s = 0; s <= 16; s += 8) r |= (int) ((a >> s & 255) * (1 - t) + (b >> s & 255) * t) << s; return r; }
}
