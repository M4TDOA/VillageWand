package villagewand.core;

/** Procedural trees; every call gives a different shape. */
public final class Trees {
    private Trees() {}
    public static final String[] TYPES = {"auto", "oak", "birch", "spruce", "big_spruce", "jungle", "acacia", "dark_oak", "cherry", "mangrove", "willow", "palm", "cypress", "olive", "azalea", "pale_oak", "crimson", "warped", "dead", "cactus", "bush"};
    public static final String[] LABELS = {"Match style", "Oak", "Birch", "Spruce", "Giant spruce", "Jungle", "Acacia", "Dark oak", "Cherry", "Mangrove", "Willow", "Palm", "Cypress", "Olive", "Azalea", "Pale oak", "Crimson", "Warped", "Dead tree", "Cactus", "Bush"};
    public static final String[] ICONS = {"compass", "oak_sapling", "birch_sapling", "spruce_sapling", "spruce_log", "jungle_sapling", "acacia_sapling", "dark_oak_sapling", "cherry_sapling", "mangrove_propagule", "vine", "jungle_leaves", "spruce_leaves", "oak_leaves", "flowering_azalea", "birch_leaves", "crimson_fungus", "warped_fungus", "dead_bush", "cactus", "fern"};

    static String wood(String t) {
        switch (t) {
            case "big_spruce": case "cypress": return "spruce"; case "willow": return "mangrove"; case "palm": return "jungle"; case "olive": case "azalea": case "bush": return "oak";
            case "dead": return "dark_oak"; case "cactus": return "jungle"; default: return t;
        }
    }
    static String logOf(String t) { return t.equals("crimson") || t.equals("warped") ? t + "_stem" : wood(t) + "_log"; }
    static String leaves(String t) {
        switch (t) {
            case "crimson": return "nether_wart_block"; case "warped": return "warped_wart_block"; case "olive": return "azalea_leaves"; case "azalea": return "flowering_azalea_leaves";
            case "dead": return "dark_oak_leaves"; case "cactus": case "palm": return "jungle_leaves"; case "willow": return "mangrove_leaves"; default: return wood(t) + "_leaves";
        }
    }

    public static boolean plant(Plan p, int x, int z, int yHint, String type, int size, long seed) {
        Rng r = new Rng(seed ^ x * 341873128712L ^ z * 132897987541L);
        int g = p.ground(x, z, yHint); if (!p.natural(x, g, z)) return false;
        if (p.water(x, z, g) && !type.equals("mangrove") && !type.equals("willow")) return false;
        int k = p.kind(x, g + 1, z); if (k != Blocks.EMPTY && k != Blocks.PLANT && k != Blocks.FLUID) return false;
        int y = g + 1; String log = logOf(type), lf = leaves(type); boolean nether = type.equals("crimson") || type.equals("warped"); String leaf = nether ? lf : lf + "[persistent=true]";
        double s = .75 + size * .2 + r.d(-.1, .15);
        String gid = p.id(x, g, z); boolean sandy = gid.contains("sand");
        if (!type.equals("cactus") && !type.equals("palm") && !type.equals("dead") && !nether) p.set(x, g, z, sandy ? "sand".equals(gid) ? "dirt" : "dirt" : "dirt");
        if (nether) p.set(x, g, z, "netherrack");
        switch (type) {
            case "cactus": { if (!gid.contains("sand")) p.set(x, g, z, "sand"); for (Dir d : Dir.ALL) { int q = p.kind(x + d.dx, y, z + d.dz); if (q != Blocks.EMPTY && q != Blocks.PLANT) return false; } int h = r.in(1, 3); for (int i = 0; i < h; i++) p.setIfFree(x, y + i, z, "cactus"); return true; }
            case "bush": { p.setIfFree(x, y, z, log + "[axis=y]"); blob(p, r, x, y, z, 1.4 + size * .3, .8 + size * .15, leaf); return true; }
            case "spruce": { int h = (int) (r.in(7, 10) * s); trunk(p, x, y, z, h, log); double rad = 0; int cut = r.in(1, 2);
                for (int i = h + 1; i > cut; i--) { rad = i >= h ? .5 : (h - i) % 2 == 0 ? 1 + (h - i) * .28 : (h - i) * .22 + .3; disc(p, r, x, y + i, z, Math.min(rad, 3.6), leaf, .08); } return true; }
            case "big_spruce": { int h = (int) (r.in(16, 24) * s); for (int a = 0; a < 2; a++) for (int c = 0; c < 2; c++) { column(p, x + a, z + c, y, h - a - c, log); } double max = 3 + size * .5; int start = h / 4;
                for (int i = start; i <= h + 2; i++) { double t = (double) (h + 2 - i) / (h + 2 - start); double q = max * t * ((i % 3) * .22 + .62) + .4; disc(p, r, x + .5, y + i, z + .5, q, leaf, .12); } return true; }
            case "cypress": { int h = (int) (r.in(8, 13) * s); trunk(p, x, y, z, h - 1, log); for (int i = 1; i <= h; i++) { double t = (double) i / h; disc(p, r, x, y + i, z, 1.45 * Math.sin(Math.PI * Math.min(1, t * .85 + .12)) + .2, leaf, .05); } return true; }
            case "birch": { int h = (int) (r.in(6, 8) * s); trunk(p, x, y, z, h, log); blob(p, r, x, y + h - 1, z, 2.1 + size * .2, 2.4 + size * .25, leaf); return true; }
            case "palm": { int h = (int) (r.in(6, 9) * s); double lx = r.d(-.35, .35), lz = r.d(-.35, .35), px = x, pz = z; for (int i = 0; i < h; i++) { p.setIfFree((int) Math.round(px), y + i, (int) Math.round(pz), log + "[axis=y]"); px += lx * i / h; pz += lz * i / h; }
                int tx = (int) Math.round(px), tz = (int) Math.round(pz), ty = y + h; p.setIfFree(tx, ty, tz, leaf); int len = 3 + size / 3;
                for (int a = 0; a < 8; a++) { int dx = new int[]{1, 1, 0, -1, -1, -1, 0, 1}[a], dz = new int[]{0, 1, 1, 1, 0, -1, -1, -1}[a], L = (a & 1) == 0 ? len : len - 1; for (int i = 1; i <= L; i++) { int yy = ty - (i >= L ? 2 : i >= L - 1 ? 1 : 0) + (i == 1 ? 0 : 0); p.setIfFree(tx + dx * i, yy, tz + dz * i, leaf); if (i == L - 1) p.setIfFree(tx + dx * i, yy + 1, tz + dz * i, leaf); } } return true; }
            case "acacia": { int h = (int) (r.in(4, 6) * s); int n = r.in(1, 3); trunk(p, x, y, z, h, log); for (int b = 0; b < n; b++) { Dir d = r.pick(Dir.ALL); int cx = x, cz = z, cy = y + h - 1 - b, L = r.in(2, 3 + size / 2); for (int i = 0; i < L; i++) { cx += d.dx; cz += d.dz; cy++; p.setIfFree(cx, cy, cz, log + "[axis=y]"); } double q = 2.6 + size * .35; disc(p, r, cx, cy + 1, cz, q, leaf, .1); disc(p, r, cx, cy + 2, cz, q - 1.4, leaf, .1); } if (n == 1) disc(p, r, x, y + h, z, 2, leaf, .1); return true; }
            case "dead": { int h = (int) (r.in(4, 8) * s); trunk(p, x, y, z, h, log); for (int b = 0; b < r.in(2, 5); b++) branch(p, r, x, y + r.in(h / 2, h - 1), z, r.in(2, 4), log, null, 0); return true; }
            case "crimson": case "warped": { int h = (int) (r.in(6, 11) * s); trunk(p, x, y, z, h, log); double q = 2.3 + size * .4; for (int i = 0; i < 4; i++) { ring(p, r, x, y + h - i, z, q - (i == 0 ? .8 : 0) + i * .15, i < 1, leaf); } for (int i = 0; i < 5; i++) p.setIfFree(x + r.in(-2, 2), y + h - 1 - r.i(2), z + r.in(-2, 2), "shroomlight"); return true; }
            case "dark_oak": case "pale_oak": case "jungle": {
                int h = (int) ((type.equals("jungle") ? r.in(11, 17) : r.in(6, 9)) * s); boolean two = size >= 2; for (int a = 0; a < (two ? 2 : 1); a++) for (int c = 0; c < (two ? 2 : 1); c++) column(p, x + a, z + c, y, h, log);
                int n = r.in(3, 5); double q = 2.6 + size * .35; for (int b = 0; b < n; b++) branch(p, r, x, y + h - 2 - r.i(3), z, r.in(2, 3 + size / 2), log, leaf, q * .75); blob(p, r, x + (two ? .5 : 0), y + h, z + (two ? .5 : 0), q + .4, 1.9, leaf);
                if (type.equals("jungle")) vines(p, r, x, y + h, z, (int) q + 3, h - 3); return true; }
            case "cherry": { int h = (int) (r.in(5, 7) * s); trunk(p, x, y, z, h, log); int n = r.in(2, 4); double q = 2.8 + size * .3; for (int b = 0; b < n; b++) branch(p, r, x, y + h - 2 - r.i(2), z, r.in(3, 4 + size / 3), log, leaf, q * .8); blob(p, r, x, y + h, z, q, 1.9, leaf); drip(p, r, x, y + h, z, (int) q + 5, leaf, 2); petals(p, r, x, z, g, 6); return true; }
            case "willow": { int h = (int) (r.in(5, 7) * s); trunk(p, x, y, z, h, log); for (int b = 0; b < 3; b++) branch(p, r, x, y + h - 2, z, 3, log, leaf, 2.2); blob(p, r, x, y + h, z, 3.4 + size * .3, 2, leaf); drip(p, r, x, y + h, z, 8, leaf, Math.max(2, h - 2)); return true; }
            case "mangrove": { int h = (int) (r.in(5, 8) * s) + 2; int top = y; for (int a = 0; a < 5; a++) { int dx = a == 4 ? 0 : Dir.ALL[a].dx * 2, dz = a == 4 ? 0 : Dir.ALL[a].dz * 2; int gg = p.ground(x + dx, z + dz, y); for (int q = gg + 1; q <= y + 2 - (a == 4 ? 0 : 1); q++) if (p.kind(x + dx, q, z + dz) != Blocks.SOLID) p.set(x + dx, q, z + dz, "mangrove_roots"); if (a < 4) p.set(x + dx / 2, y + 2, z + dz / 2, "mangrove_roots"); } column(p, x, z, y + 2, h, log); for (int b = 0; b < 3; b++) branch(p, r, x, y + h, z, 3, log, leaf, 2.2); blob(p, r, x, y + h + 2, z, 3, 1.8, leaf); return true; }
            case "olive": case "azalea": { int h = (int) (r.in(3, 5) * s); trunk(p, x, y, z, h, log); for (int b = 0; b < 3; b++) branch(p, r, x, y + h - 1, z, 2, log, leaf, 1.9); blob(p, r, x, y + h, z, 2.3, 1.6, leaf); return true; }
            default: { int h = (int) (r.in(5, 8) * s); trunk(p, x, y, z, h, log); int n = size + r.i(3); for (int b = 0; b < n; b++) branch(p, r, x, y + h - 1 - r.i(Math.max(1, h / 3)), z, r.in(2, 2 + size), log, leaf, 1.8 + size * .15); blob(p, r, x, y + h, z, 2.3 + size * .3, 2 + size * .2, leaf); return true; }
        }
    }
    private static void trunk(Plan p, int x, int y, int z, int h, String log) { for (int i = 0; i < h; i++) { int k = p.kind(x, y + i, z); if (k == Blocks.EMPTY || k == Blocks.PLANT || k == Blocks.TREE || k == Blocks.FLUID) p.set(x, y + i, z, log + "[axis=y]"); } }
    private static void column(Plan p, int x, int z, int y, int h, String log) { int g = p.ground(x, z, y); for (int i = Math.max(g + 1, y - 4); i < y + h; i++) { int k = p.kind(x, i, z); if (k != Blocks.SOLID && k != Blocks.PROTECTED) p.set(x, i, z, log + "[axis=y]"); } }
    private static void branch(Plan p, Rng r, int x, int y, int z, int len, String log, String leaf, double q) {
        double a = r.d(0, Math.PI * 2), px = x, py = y, pz = z, up = r.d(.25, .7); String ax = Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? "x" : "z";
        for (int i = 0; i < len; i++) { px += Math.cos(a); pz += Math.sin(a); py += up; int k = p.kind((int) Math.round(px), (int) Math.round(py), (int) Math.round(pz)); if (k == Blocks.EMPTY || k == Blocks.TREE || k == Blocks.PLANT) p.set((int) Math.round(px), (int) Math.round(py), (int) Math.round(pz), log + "[axis=" + ax + "]"); }
        if (leaf != null) blob(p, r, px, py + 1, pz, q, q * .7, leaf);
    }
    private static void blob(Plan p, Rng r, double cx, double cy, double cz, double rx, double ry, String leaf) {
        for (int x = (int) Math.floor(cx - rx); x <= cx + rx; x++) for (int y = (int) Math.floor(cy - ry); y <= cy + ry; y++) for (int z = (int) Math.floor(cz - rx); z <= cz + rx; z++) {
            double d = (x - cx) * (x - cx) / (rx * rx) + (z - cz) * (z - cz) / (rx * rx) + (y - cy) * (y - cy) / (ry * ry);
            if (d <= 1 && (d < .7 || r.chance(.72))) p.setIfFree(x, y, z, leaf);
        }
    }
    private static void disc(Plan p, Rng r, double cx, int y, double cz, double q, String leaf, double hole) {
        for (int x = (int) Math.floor(cx - q); x <= cx + q; x++) for (int z = (int) Math.floor(cz - q); z <= cz + q; z++) { double d = (x - cx) * (x - cx) + (z - cz) * (z - cz); if (d <= q * q + .1 && (d < q * q * .5 || !r.chance(hole))) p.setIfFree(x, y, z, leaf); }
    }
    private static void ring(Plan p, Rng r, int cx, int y, int cz, double q, boolean full, String leaf) {
        int n = (int) Math.ceil(q); for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) { double d = Math.sqrt(x * x + z * z); if (d <= q && (full || d > q - 1.2 && r.chance(.8))) p.setIfFree(cx + x, y, cz + z, leaf); }
    }
    private static void drip(Plan p, Rng r, int cx, int cy, int cz, int rad, String leaf, int len) {
        String id = Blocks.id(leaf);
        for (int x = -rad; x <= rad; x++) for (int z = -rad; z <= rad; z++) for (int y = cy + 3; y > cy - 4; y--) if (p.id(cx + x, y, cz + z).equals(id) && p.kind(cx + x, y - 1, cz + z) == Blocks.EMPTY) { if (r.chance(.3) && Math.abs(x) + Math.abs(z) > 2) for (int i = 1; i <= r.in(1, len); i++) p.setIfFree(cx + x, y - i, cz + z, leaf); break; }
    }
    private static void vines(Plan p, Rng r, int cx, int cy, int cz, int rad, int len) {
        for (int i = 0; i < 40; i++) { int x = cx + r.in(-rad, rad), z = cz + r.in(-rad, rad), y = cy - r.i(3); Dir d = r.pick(Dir.ALL); if (p.kind(x, y, z) == Blocks.EMPTY && p.id(x + d.dx, y, z + d.dz).endsWith("_leaves")) for (int k = 0; k < r.in(2, Math.max(3, len / 2)); k++) p.setIfFree(x, y - k, z, "vine[" + d.id() + "=true]"); }
    }
    private static void petals(Plan p, Rng r, int cx, int cz, int g, int rad) {
        for (int i = 0; i < 30; i++) { int x = cx + r.in(-rad, rad), z = cz + r.in(-rad, rad), y = p.ground(x, z, g); if (Math.abs(y - g) < 3 && p.id(x, y, z).equals("grass_block") && p.kind(x, y + 1, z) == Blocks.EMPTY) p.set(x, y + 1, z, "pink_petals[flower_amount=" + r.in(1, 4) + "]"); }
    }
    /** What to plant on a style's ground. */
    public static String forStyle(int style, Rng r) { return r.pick(Style.ALL[Math.floorMod(style, Style.ALL.length)].tree); }
}
