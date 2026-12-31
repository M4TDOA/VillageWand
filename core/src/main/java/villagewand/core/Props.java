package villagewand.core;

/** Small structures: wells, fountains, farms, stalls, lamps, gardens, watchtowers and gates. */
final class Props {
    private Props() {}
    private static String log(String id, String a) { return Building.log(id, a); }

    static void well(Blueprint b, Style st, Rng r, String base, String post, String roof, String fence, int size) {
        int n = 1 + (size >= 3 ? 1 : 0); b.hasDoor = false; b.raise = 0; int h = r.in(3, 4); boolean tiled = r.chance(.5);
        for (int x = -n - 1; x <= n + 1; x++) for (int z = -n - 1; z <= n + 1; z++) {
            boolean rim = Math.max(Math.abs(x), Math.abs(z)) == n + 1; b.foot(x, z + n + 1); int zz = z + n + 1;
            b.set(x, 0, zz, rim ? Style.mix(base, x, 0, z) : "water");
            if (!rim) for (int y = 1; y <= 4; y++) { b.set(x, -y, zz, y == 4 ? Style.mix(base, x, y, z) : "water"); }
            else for (int y = 1; y <= 4; y++) b.set(x, -y, zz, Style.mix(base, x, y, z));
            boolean corner = Math.abs(x) == n + 1 && Math.abs(z) == n + 1;
            if (rim) b.set(x, 1, zz, corner || tiled ? Style.mix(base, x, 1, z) : b.stairFamily + "_slab[type=bottom]");
            if (corner) for (int y = 2; y <= h; y++) b.set(x, y, zz, r.chance(1) && size % 2 == 0 ? fence + "_fence" : log(post, "y"));
        }
        int k = 0;
        for (int m = n + 2; m >= 0; m--, k++) for (int x = -m; x <= m; x++) for (int z = -m; z <= m; z++) if (Math.max(Math.abs(x), Math.abs(z)) == m) {
            Dir d = z == -m ? Dir.SOUTH : z == m ? Dir.NORTH : x == -m ? Dir.EAST : Dir.WEST;
            b.set(x, h + 1 + k, z + n + 1, m == 0 ? roof + "_slab[type=bottom]" : roof + "_stairs[facing=" + d.id() + "]");
        }
        b.set(0, h, n + 1, st.light.equals("sea_lantern") ? "sea_lantern" : st.light + "[hanging=true]");
        for (int y = h + 1; y <= h + n + 1; y++) b.setIfNone(0, y, n + 1, "iron_chain[axis=y]");
    }

    static void fountain(Blueprint b, Style st, Rng r, String base, String trim, int size) {
        int n = 2 + size; b.hasDoor = false; b.raise = 0; String fam = b.stairFamily; int tiers = 1 + size / 2;
        for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) {
            double d = Math.sqrt(x * x + z * z); if (d > n + .4) continue; int zz = z + n; b.foot(x, zz);
            boolean rim = Math.sqrt((Math.abs(x) + 1) * (Math.abs(x) + 1) + z * z) > n + .4 || Math.sqrt(x * x + (Math.abs(z) + 1) * (Math.abs(z) + 1)) > n + .4;
            b.set(x, 0, zz, Style.mix(base, x, 0, z));
            b.set(x, 1, zz, rim ? Style.mix(base, x, 1, z) : "water");
        }
        for (int y = 1; y <= 2 + tiers; y++) b.set(0, y, n, Style.mix(base, 0, y, 0));
        for (Dir d : Dir.ALL) { b.set(d.dx, 2 + tiers, n + d.dz, fam + "_stairs[facing=" + d.opposite().id() + ",half=top]"); }
        b.set(0, 3 + tiers, n, r.chance(.5) ? "water" : st.light.equals("sea_lantern") ? "sea_lantern" : st.light);
        if (size > 1) for (int s = 0; s < 4; s++) { int x = (s & 1) == 0 ? -1 : 1, z = s < 2 ? -1 : 1; b.set(x, 1, n + z, "sea_lantern"); }
    }

    static void farm(Blueprint b, Style st, Rng r, String post, String fence, int size) {
        int w = 7 + size * 2, d = 5 + size * 2; b.hasDoor = false; b.raise = 0; b.soft = true;
        String[] crops = {"wheat[age=7]", "carrots[age=7]", "potatoes[age=7]", "beetroots[age=3]", "wheat[age=5]"}; String c = r.pick(crops), c2 = r.pick(crops); boolean border = r.chance(.6);
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            boolean e = x == 0 || z == 0 || x == w - 1 || z == d - 1, corner = (x == 0 || x == w - 1) && (z == 0 || z == d - 1); b.foot(x - w / 2, z);
            boolean water = !e && x % 4 == 2; int X = x - w / 2;
            b.set(X, 0, z, e ? log(post, z == 0 || z == d - 1 ? "x" : "z") : water ? "water" : "farmland[moisture=7]");
            if (e && border) b.set(X, 1, z, x == w / 2 && z == 0 ? fence + "_fence_gate[facing=north]" : fence + "_fence");
            else if (!e && !water) b.set(X, 1, z, x % 8 < 4 ? c : c2);
            if (corner && !st.light.equals("sea_lantern")) b.set(X, border ? 2 : 1, z, st.light.startsWith("soul") ? "soul_torch" : "torch");
        }
        if (r.chance(.7)) { int X = w / 2 - 2; b.set(X, 0, d / 2, "dirt"); b.set(X, 1, d / 2, fence + "_fence"); b.set(X, 2, d / 2, "hay_block[axis=y]"); b.set(X, 3, d / 2, "carved_pumpkin[facing=north]"); }
    }

    static void stall(Blueprint b, Style st, Rng r, String post, String trim, String fence, int size) {
        int w = 3 + size, d = 3; b.hasDoor = false; b.raise = 0; String[] c = st.colors.split(","); String c1 = r.pick(c), c2 = c1.equals("white") ? c[0].equals("white") ? c[1] : c[0] : "white";
        String[] g = Interior.goods(r.pick(Kind.group(1))); int shape = r.i(3);
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            int X = x - w / 2; b.foot(X, z); b.set(X, 0, z, r.chance(.8) ? Style.mix(b.baseMix, X, 0, z) : "gravel"); boolean corner = (x == 0 || x == w - 1) && z != 1;
            for (int y = 1; y <= 3; y++) b.set(X, y, z, corner ? fence + "_fence" : "air");
            if (z == 0 && !corner) b.set(X, 1, z, r.chance(.5) ? r.pick(g) : trim + "_slab[type=top]");
            if (z == 2 && !corner && r.chance(.5)) b.set(X, 1, z, r.pick(g));
        }
        for (int x = -1; x <= w; x++) for (int z = -1; z <= d; z++) {
            int y = shape == 0 ? 4 : shape == 1 ? (z <= 0 ? 3 : z >= 2 ? 4 : 4) : (z == 1 ? 5 : z == 0 || z == 2 ? 4 : 3);
            if (shape != 2 && (z < (shape == 1 ? -1 : 0) || z >= d || x < 0 || x >= w)) continue; if (x < 0 || x >= w) continue;
            b.set(x - w / 2, y, z, ((x & 1) == 0 ? c1 : c2) + "_wool");
        }
        if (!st.light.equals("sea_lantern")) b.set(0, shape == 2 ? 4 : 3, 1, st.light + "[hanging=true]");
    }

    static void lamp(Blueprint b, Style st, Rng r, String base, String fence, String post) {
        b.hasDoor = false; b.raise = 0; b.foot(0, 0); int t = r.pick(0, 2, 2, 3, 4), h = r.in(3, 4); String l = st.light; boolean sea = l.equals("sea_lantern");
        b.set(0, 0, 0, Style.mix(base, 0, 0, 0)); b.set(0, 1, 0, t == 1 ? log(post, "y") : Style.mix(base, 0, 1, 0)); 
        for (int y = 2; y <= h; y++) b.set(0, y, 0, t == 1 ? log(post, "y") : fence + "_fence");
        if (sea) { b.set(0, h + 1, 0, l); return; }
        if (t == 0) b.set(0, h + 1, 0, l);
        else { b.set(0, h + 1, 0, fence + "_fence"); for (Dir d : t == 2 ? Dir.ALL : t == 3 ? new Dir[]{Dir.EAST, Dir.WEST} : new Dir[]{Dir.NORTH}) { b.set(d.dx, h + 1, d.dz, fence + "_fence"); b.set(d.dx, h, d.dz, l + "[hanging=true]"); } }
    }

    static void garden(Blueprint b, Style st, Rng r, String base, String fence, String trim, int size) {
        int n = 3 + size; b.hasDoor = false; b.raise = 0; b.soft = true; String[] f = st.flowers.split(","); String path = r.pick(st.path); String tree = r.pick(st.tree); int type = r.i(3);
        for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) {
            int zz = z + n; b.foot(x, zz); boolean e = Math.max(Math.abs(x), Math.abs(z)) == n, walk = x == 0 || z == 0 || type == 1 && Math.abs(Math.sqrt(x * x + z * z) - n * .6) < .6;
            boolean sand = st.ground.equals("sand");
            b.set(x, 0, zz, walk ? Style.mix(path, x, 0, z) : sand ? "sand" : "grass_block");
            if (e) { if (!walk) b.set(x, 1, zz, type == 2 ? fence + "_fence" : Trees.leaves(tree) + "[persistent=true]"); }
            else if (!walk && r.chance(.4)) { String p = r.pick(f); if (!sand || p.equals("dead_bush")) b.set(x, 1, zz, p); }
        }
        b.set(0, 0, n, Style.mix(base, 0, 0, 0)); b.set(0, 1, n, b.stairFamily + "_slab[type=bottom]");
        for (int s : new int[]{-1, 1}) { b.set(s * 2, 1, n + 1, trim + "_stairs[facing=" + (s < 0 ? "west" : "east") + "]"); b.set(s * 2, 1, n + 2, st.light.equals("sea_lantern") ? "sea_lantern" : st.light); }
    }

    static void watchtower(Blueprint b, Style st, Rng r, String base, String wall, String post, String roof, String trim, String fence, int size) {
        int n = 2 + (size > 2 ? 1 : 0), h = 8 + size * 3 + r.i(4); boolean open = r.chance(.45); b.doorX = 0; b.doorZ = 0; int c = n;
        for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) {
            int zz = z + c; b.foot(x, zz); boolean cor = Math.abs(x) == n && Math.abs(z) == n, e = Math.max(Math.abs(x), Math.abs(z)) == n;
            b.set(x, 0, zz, Style.mix(base, x, 0, z));
            for (int y = 1; y < h; y++) {
                if (cor) b.set(x, y, zz, log(post, "y"));
                else if (e) { boolean brace = open && y > 4 && ((y + x + z) % 4 != 0); if (!brace) b.set(x, y, zz, y < 4 ? Style.mix(base, x, y, z) : Style.mix(wall, x, y, z)); if (!open && y % 5 == 3 && (x == 0 || z == 0) && y > 3) b.set(x, y, zz, "iron_bars"); }
                else b.set(x, y, zz, "air");
            }
        }
        b.set(0, 1, 0, "air"); b.set(0, 2, 0, "air");
        for (int x = -n - 1; x <= n + 1; x++) for (int z = -n - 1; z <= n + 1; z++) {
            boolean e = Math.max(Math.abs(x), Math.abs(z)) == n + 1, cor = Math.abs(x) == n + 1 && Math.abs(z) == n + 1; int zz = z + c;
            b.set(x, h, zz, e ? trim + "_slab[type=top]" : Style.full(trim));
            if (e) { b.set(x, h + 1, zz, st.name.equals("Castle") || size > 3 ? Style.mix(base, x, 1, z) : fence + "_fence"); if (cor) for (int y = 1; y <= 3; y++) b.set(x, h + y, zz, log(post, "y")); }
        }
        for (int y = 1; y <= h; y++) b.set(0, y, 2 * n - 1, "ladder[facing=north]"); // back wall
        for (int y = 1; y < h; y++) if (b.free(0, y, 2 * n)) b.set(0, y, 2 * n, Style.mix(wall, 0, y, 0));
        int k = 0; boolean steep = r.chance(.5);
        for (int m = n + 2; m >= 0; m--, k++) for (int x = -m; x <= m; x++) for (int z = -m; z <= m; z++) if (Math.max(Math.abs(x), Math.abs(z)) == m) {
            Dir d = z == -m ? Dir.SOUTH : z == m ? Dir.NORTH : x == -m ? Dir.EAST : Dir.WEST; int y = h + 4 + (steep ? 2 * k : k);
            if (steep && m > 0 && k > 0) b.set(x, y - 1, z + c, Style.full(roof));
            b.set(x, y, z + c, m == 0 ? roof + "_slab[type=bottom]" : roof + "_stairs[facing=" + d.id() + "]");
        }
        b.set(0, h + 3 + n + (steep ? n + 1 : 0), c, Style.full(roof));
        if (st.light.equals("sea_lantern")) b.set(0, h, c, "sea_lantern"); else b.set(1, h + 1, c, st.light);
    }

    static void gate(Blueprint b, Style st, Rng r, String base, String wall, String post, String trim, String fence, String roof, int size) {
        int half = 1 + size / 2 + 1, h = 5 + size / 2; b.hasDoor = false; b.raise = 0;
        for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 3; i++) for (int z = 0; z < 3; z++) {
            int x = side * (half + 1 + i); b.foot(x, z); boolean cor = (i == 0 || i == 2) && z != 1; int H = h + 2;
            for (int y = 0; y <= H; y++) b.set(x, y, z, cor && st.walls[2] + st.walls[5] > 4 ? log(post, "y") : Style.mix(y < 3 ? base : wall, x, y, z));
            b.set(x, H + 1, z, cor || i == 1 && z != 1 ? trim + "_slab[type=bottom]" : i == 1 ? (st.light.equals("sea_lantern") ? "sea_lantern" : st.light) : trim + "_slab[type=bottom]");
        }
        for (int x = -half; x <= half; x++) for (int z = 0; z < 3; z++) {
            for (int y = 1; y < h; y++) b.set(x, y, z, "air");
            b.foot(x, z); b.set(x, 0, z, Style.mix(st.path[0], x, 0, z)); b.set(x, h, z, Style.mix(wall, x, h, z)); if (z != 1) b.set(x, h + 1, z, (x & 1) == 0 ? Style.mix(wall, x, h, z) : trim + "_slab[type=bottom]");
        }
        for (int s : new int[]{-1, 1}) for (int z = 0; z < 3; z++) b.set(s * half, h - 1, z, trim + "_stairs[facing=" + (s < 0 ? "west" : "east") + ",half=top]");
    }
}
