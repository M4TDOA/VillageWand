package villagewand.core;

import java.util.HashMap;
import java.util.Map;

/** Height based terrain editing. */
public final class Terrain {
    private Terrain() {}
    public static final String[] OPS = {"Raise", "Lower", "Smooth", "Flatten", "Hills", "Mountain", "Terraces", "Valley", "Lake", "Island", "Paint", "Clear plants"};
    public static final String[] OP_ICONS = {"grass_block", "iron_shovel", "sand", "smooth_stone_slab", "moss_block", "stone", "oak_stairs", "pointed_dripstone", "water_bucket", "lily_pad", "brush", "shears"};
    public static final String[] PAINT = {"Match style", "Grass", "Forest floor", "Sand", "Red sand", "Stone", "Mossy rock", "Snow", "Gravel", "Mud", "Moss", "Badlands", "Nether", "Deepslate"};
    public static final String[] PAINT_ICONS = {"compass", "grass_block", "podzol", "sand", "red_sand", "stone", "mossy_cobblestone", "snow_block", "gravel", "mud", "moss_block", "orange_terracotta", "netherrack", "deepslate"};
    private static final String[] PAINT_MIX = {"", "grass_block", "podzol,grass_block,coarse_dirt,podzol,rooted_dirt", "sand", "red_sand", "stone,stone,andesite,stone,cobblestone", "mossy_cobblestone,stone,moss_block,andesite", "snow_block",
            "gravel,gravel,stone,coarse_dirt", "mud,mud,packed_mud,clay", "moss_block,moss_block,grass_block", "red_sand,orange_terracotta,terracotta,red_sand", "netherrack,netherrack,soul_soil,blackstone", "deepslate,cobbled_deepslate,tuff"};

    static String under(String top) {
        switch (top) { case "grass_block": case "podzol": case "mycelium": case "dirt_path": case "moss_block": case "farmland": return "dirt"; case "snow_block": return "dirt";
            case "sand": return "sand"; case "red_sand": return "red_sand"; default: return top; }
    }
    static String deep(String u) { return u.equals("sand") ? "sandstone" : u.equals("red_sand") ? "red_sandstone" : u.equals("dirt") || u.equals("gravel") ? "stone" : u; }

    /** Move the ground surface of a column; returns false when the column is built on. */
    public static boolean setHeight(Plan p, int x, int z, int g, int to) {
        if (!p.natural(x, g, z)) return false; if (to == g) return true;
        String top = p.id(x, g, z); if (top.equals("dirt")) top = "grass_block"; String u = under(top);
        boolean wet = p.water(x, z, g); int ws = g; if (wet) { while (p.kind(x, ws + 1, z) == Blocks.FLUID && ws < g + 40) ws++; }
        p.clearAbove(x, z, g, 28);
        if (to > g) {
            for (int y = g; y < to; y++) p.set(x, y, z, y > to - 4 ? u : deep(u));
            p.set(x, to, z, wet && to < ws && top.equals("grass_block") ? "dirt" : wet && top.equals("gravel") && to > ws ? "grass_block" : top);
        } else {
            for (int y = to + 1; y <= g; y++) p.set(x, y, z, wet ? "water" : Blocks.AIR);
            p.set(x, to, z, wet && top.equals("grass_block") ? "dirt" : top);
            for (int y = to - 1; y > to - 3; y--) { int k = p.kind(x, y, z); if (k == Blocks.EMPTY || k == Blocks.FLUID) p.set(x, y, z, u); }
        }
        return true;
    }

    public static void brush(Plan p, int cx, int cy, int cz, int op, int rad, int strength, int paint, int style, long seed) {
        Noise n = new Noise(seed); Rng r = new Rng(seed); int R = rad + 3, W = 2 * R + 1;
        int[][] h = new int[W][W]; for (int i = 0; i < W; i++) for (int j = 0; j < W; j++) h[i][j] = p.ground(cx + i - R, cz + j - R, cy);
        int c = h[R][R]; Map<Long, Integer> out = new HashMap<>();
        for (int i = 2; i < W - 2; i++) for (int j = 2; j < W - 2; j++) {
            int dx = i - R, dz = j - R; double d = Math.sqrt(dx * dx + dz * dz) / (rad + .5); if (d > 1) continue;
            double f = Math.pow(Math.cos(d * Math.PI / 2), 1.2), wob = n.fbm((cx + dx) / 14.0, (cz + dz) / 14.0, 4); int g = h[i][j]; double t = g; int x = cx + dx, z = cz + dz;
            switch (op) {
                case 0: t = g + strength * f; break;
                case 1: t = g - strength * f; break;
                case 2: { double s = 0; int q = 0; for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) { s += h[i + a][j + b]; q++; } t = g + (s / q - g) * Math.min(1, .35 + strength * .1); break; }
                case 3: t = d < .7 ? c : g + (c - g) * (1 - (d - .7) / .3); break;
                case 4: t = g + strength * 1.6 * f * (wob * 1.3 + .35); break;
                case 5: { double ridge = 1 - Math.abs(n.fbm((cx + dx) / (rad * 1.1), (cz + dz) / (rad * 1.1), 5)) * 2.4; double cone = Math.pow(1 - d, 1.35); t = g + strength * 5.5 * cone * (.55 + .55 * Math.max(0, ridge)) + wob * 3 * (1 - d); break; }
                case 6: { int step = 3; double hh = g + strength * 2.2 * f + wob * 3 * f; t = d > .97 ? g : Math.round(hh / step) * step; break; }
                case 7: { double line = Math.abs(dx * Math.cos(seed % 7) + dz * Math.sin(seed % 7) + wob * 9) / (rad * .55); t = g - strength * 1.5 * f * Math.max(0, 1 - line * line); break; }
                case 8: case 9: break;
                case 10: { if (!p.natural(x, g, z) || d > .75 + wob * .5) continue; String mix = paint == 0 ? Style.ALL[style].ground.equals("sand") ? "sand" : Style.ALL[style].snow ? "snow_block" : Style.ALL[style].name.equals("Nether") ? PAINT_MIX[12] : Style.ALL[style].name.equals("Swamp") ? "grass_block,mud,grass_block,podzol" : "grass_block" : PAINT_MIX[paint];
                    String m = Style.mix(mix, x, 0, z); p.clearAbove(x, z, g, 1); p.set(x, g, z, m); String u = under(m); for (int y = g - 1; y > g - 3; y--) if (p.natural(x, y, z)) p.set(x, y, z, u.equals("sand") ? "sandstone" : u); continue; }
                case 11: p.clearAbove(x, z, g, 32); continue;
                default:
            }
            if (op != 8 && op != 9) out.put(Plan.key(x, 0, z), (int) Math.round(t));
        }
        if (op == 8) { lake(p, cx, cy, cz, rad, 1 + strength / 2, seed); return; }
        if (op == 9) { island(p, cx, cy, cz, rad, strength, seed); return; }
        for (Map.Entry<Long, Integer> e : out.entrySet()) {
            int x = Plan.kx(e.getKey()), z = Plan.kz(e.getKey()), g = h[x - cx + R][z - cz + R], to = e.getValue(); if (to == g) continue;
            if (to < g && !p.water(x, z, g)) { boolean wet = false; for (Dir d : Dir.ALL) if (p.kind(x + d.dx, to + 1, z + d.dz) == Blocks.FLUID) wet = true; if (wet) { int l = to + 1; while (l <= g && touches(p, x, l, z)) l++; if (setHeight(p, x, z, g, to)) for (int y = to + 1; y < l; y++) p.set(x, y, z, "water"); continue; } }
            if (!setHeight(p, x, z, g, to)) continue;
            if (op == 5) { double alt = to - c; double slope = 0; for (Dir d : Dir.ALL) { Integer q = out.get(Plan.key(x + d.dx, 0, z + d.dz)); if (q != null) slope = Math.max(slope, Math.abs(q - to)); }
                boolean rock = slope >= 2 || alt > strength * 3.2 + r.i(3); if (rock) for (int y = to; y > to - 3; y--) p.set(x, y, z, Style.mix("stone,stone,andesite,stone,cobblestone", x, y, z)); if (alt > strength * 3.9 + r.i(3) && slope < 4) p.set(x, to, z, "snow_block"); }
            if (op == 6) for (int y = to; y > g && y > to - 3; y--) { boolean open = false; for (Dir d : Dir.ALL) { Integer q = out.get(Plan.key(x + d.dx, 0, z + d.dz)); if (q == null || q < y) open = true; } if (open && y < to) p.set(x, y, z, Style.mix("stone,andesite,cobblestone,mossy_cobblestone", x, y, z)); }
        }
    }
    private static boolean touches(Plan p, int x, int y, int z) { for (Dir d : Dir.ALL) if (p.kind(x + d.dx, y, z + d.dz) == Blocks.FLUID) return true; return false; }

    static void lake(Plan p, int cx, int cy, int cz, int rad, int depth, long seed) {
        Noise n = new Noise(seed); int R = rad + 3; int lvl = Integer.MAX_VALUE; double[][] m = new double[2 * R + 1][2 * R + 1]; int[][] h = new int[2 * R + 1][2 * R + 1];
        for (int i = 0; i <= 2 * R; i++) for (int j = 0; j <= 2 * R; j++) { int dx = i - R, dz = j - R; m[i][j] = Math.sqrt(dx * dx + dz * dz) / rad + n.fbm((cx + dx) / 9.0, (cz + dz) / 9.0, 3) * .55; h[i][j] = p.ground(cx + dx, cz + dz, cy); if (m[i][j] < 1.05 && p.natural(cx + dx, h[i][j], cz + dz)) lvl = Math.min(lvl, h[i][j]); }
        if (lvl == Integer.MAX_VALUE) return; lvl = Math.max(lvl, h[R][R] - 4);
        for (int i = 1; i < 2 * R; i++) for (int j = 1; j < 2 * R; j++) {
            int x = cx + i - R, z = cz + j - R, g = h[i][j]; if (!p.natural(x, g, z)) continue; double d = m[i][j]; if (d > 1.35) continue;
            if (d < .92) { int bed = lvl - 1 - (int) Math.round(depth * Math.sqrt(Math.max(0, 1 - d / .92))); if (bed > lvl - 1) bed = lvl - 1; basin(p, x, z, g, bed, lvl); }
            else { int to = Math.max(lvl, Math.min(g, lvl + (int) Math.round((d - .92) * 8))); setHeight(p, x, z, g, to); if (d < 1.1) p.set(x, to, z, Style.mix("sand,grass_block,gravel,grass_block", x, 0, z)); shore(p, x, to, z, n, lvl); }
        }
    }
    /** Dig a column to a bed and fill it with water up to lvl. */
    static void basin(Plan p, int x, int z, int g, int bed, int lvl) {
        p.clearAbove(x, z, g, 28);
        for (int y = Math.max(g, lvl); y > bed; y--) p.set(x, y, z, y <= lvl ? "water" : Blocks.AIR);
        for (int y = bed; y > bed - 3; y--) { int k = p.kind(x, y, z); if (y == bed || k == Blocks.EMPTY || k == Blocks.FLUID) p.set(x, y, z, y == bed ? Style.mix("gravel,sand,clay,gravel,dirt,sand", x / 2, 0, z / 2) : "stone"); }
        long hh = x * 7349L ^ z * 9151L; hh = (hh ^ hh >>> 7) * 0x9E3779B9L; int q = (int) (hh >>> 20 & 63);
        if (q < 9 && lvl - bed >= 1) p.set(x, bed + 1, z, "seagrass"); else if (q < 11 && lvl - bed <= 2) p.set(x, lvl + 1, z, "lily_pad");
    }
    static void shore(Plan p, int x, int y, int z, Noise n, int lvl) {
        if (y != lvl) return; boolean w = false; for (Dir d : Dir.ALL) if (p.id(x + d.dx, y, z + d.dz).equals("water")) w = true;
        if (w && n.at(x / 4.0, z / 4.0) > .22 && p.kind(x, y + 1, z) == Blocks.EMPTY) { int k = 1 + Math.floorMod(x * 31 + z * 17, 3); for (int i = 1; i <= k; i++) p.set(x, y + i, z, "sugar_cane"); }
    }
    static void island(Plan p, int cx, int cy, int cz, int rad, int strength, long seed) {
        Noise n = new Noise(seed); int g0 = p.ground(cx, cz, cy), s = g0; while (p.kind(cx, s + 1, cz) == Blocks.FLUID) s++;
        for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
            int x = cx + dx, z = cz + dz; double d = Math.sqrt(dx * dx + dz * dz) / rad + n.fbm(x / 10.0, z / 10.0, 3) * .4; if (d > 1.1) continue; int g = p.ground(x, z, cy); if (!p.natural(x, g, z)) continue;
            int to = s + (int) Math.round((strength + 2) * (.8 - d) + n.fbm(x / 7.0, z / 7.0, 2) * 2); if (to <= g) continue; setHeight(p, x, z, g, to);
            p.set(x, to, z, to <= s + 1 ? "sand" : "grass_block"); for (int y = to - 1; y > to - 3; y--) p.set(x, y, z, to <= s + 1 ? "sand" : "dirt");
        }
    }
}
