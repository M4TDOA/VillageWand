package villagewand.core;

import villagewand.core.Settings.K;

/** One click of the wand. Works the same in the game and in the menu preview. */
public final class Tool {
    private Tool() {}
    public static final String[] MODES = {"Village", "House", "Shop", "Landmark", "Path", "River", "Terrain", "Trees"};

    public static Building.Opt building(Settings s) {
        int m = s.get(K.MODE), g = m - 1; Kind[] ks = Kind.group(g); int pick = s.get(g == 0 ? K.HOUSE : g == 1 ? K.SHOP : K.LANDMARK); Rng r = new Rng(s.seed() ^ 77);
        Kind k = pick == 0 || pick > ks.length ? r.pick(ks) : ks[pick - 1];
        Building.Opt o = new Building.Opt(k, s.get(K.STYLE), s.get(K.SIZE), s.seed()); o.roof = s.get(K.ROOF); o.floors = s.get(K.FLOORS); o.interior = s.on(K.INTERIOR); o.garden = s.on(K.GARDEN); o.detail = s.get(K.DETAIL); o.parts = s.parts(); return o;
    }
    public static Dir facing(Settings s, Dir look) { int f = s.get(K.FACING); return f == 0 ? look.opposite() : Dir.ALL[f - 1]; }

    /** Runs the current mode at the clicked block. Updates s (seed, path points). */
    public static void use(Plan p, Settings s, int x, int y, int z, Dir look) { use(p, s, x, y, z, look, 0, 1, 0, null); }

    public static boolean onGrid(Settings s) { int m = s.get(K.MODE); return s.on(K.GRID) && (m == 1 || m == 2); }

    /** fx, fy, fz: side of the block that was clicked. grid: pieces placed earlier in this world. */
    public static void use(Plan p, Settings s, int x, int y, int z, Dir look, int fx, int fy, int fz, Grid grid) {
        if (onGrid(s)) { (grid == null ? new Grid() : grid).click(p, s, x, y, z, fx, fy, fz, look); p.settle(); return; }
        Style st = Style.ALL[s.get(K.STYLE)]; long seed = s.seed() * 48271L + 11;
        switch (s.get(K.MODE)) {
            case 0: {
                Village.Opt o = new Village.Opt(); o.style = s.get(K.STYLE); o.radius = s.get(K.V_RADIUS); o.density = s.get(K.V_DENSITY); o.houseSize = s.get(K.V_HOUSE); o.shops = s.on(K.V_SHOPS); o.farms = s.on(K.V_FARMS); o.walls = s.on(K.V_WALLS); o.trees = s.on(K.V_TREES); o.mixed = s.on(K.V_MIX); o.detail = s.get(K.DETAIL); o.parts = s.parts(); o.seed = seed;
                int n = Village.generate(p, x, y, z, o); if (!s.on(K.V_PEOPLE)) p.villagers.clear(); p.message = st.name + " village: " + n + " buildings"; next(s); break; }
            case 1: case 2: case 3: {
                Building.Opt o = building(s); Blueprint b = Building.generate(o); Placer.place(p, b, x, y, z, facing(s, look), s.on(K.BLEND), null); p.villagers.clear(); p.message = st.name + " " + o.kind.label.toLowerCase(java.util.Locale.ROOT); next(s); break; }
            case 4: case 5: {
                boolean path = s.get(K.MODE) == 4; double d = Math.hypot(x - s.get(K.PX), z - s.get(K.PZ));
                if (!s.on(K.HAS) || d > 256) { point(s, x, y, z); p.message = (path ? "Path" : "River") + " start set. Click the next point"; break; }
                if (d < 2) { s.set(K.HAS, 0); p.message = "Start point cleared"; break; }
                line(p, s, java.util.Arrays.asList(new int[]{s.get(K.PX), s.get(K.PY), s.get(K.PZ)}, new int[]{x, y, z}));
                p.message = path ? "Path built" : "River carved"; if (s.on(K.P_CHAIN)) point(s, x, y, z); else s.set(K.HAS, 0); break; }
            case 6: { int op = s.get(K.T_OP); Terrain.brush(p, x, y, z, op, s.get(K.T_RADIUS), s.get(K.T_POWER), s.get(K.T_PAINT), s.get(K.STYLE), seed ^ (x * 73428767L ^ z * 912931L)); p.message = Terrain.OPS[op]; break; }
            default: { Rng r = new Rng(seed ^ (x * 341873128712L + z * 132897987541L)); int n = s.get(K.TREE_COUNT), done = 0, t = s.get(K.TREE); double rad = n == 1 ? 0 : s.get(K.TREE_SPREAD);
                for (int i = 0; i < n * 3 && done < n; i++) { double a = r.d(0, Math.PI * 2), q = Math.sqrt(r.d()) * rad; String type = t == 0 ? Trees.forStyle(s.get(K.STYLE), r) : Trees.TYPES[t]; if (Trees.plant(p, x + (int) Math.round(Math.cos(a) * q), z + (int) Math.round(Math.sin(a) * q), y, type, s.get(K.TREE_SIZE), r.next())) done++; }
                p.message = done == 0 ? "No room for a tree here" : done == 1 ? "Tree planted" : done + " trees planted"; if (s.on(K.REROLL)) s.reroll(); }
        }
        p.settle();
    }
    /** Builds a path or river through all points {x, y, z}. */
    public static void line(Plan p, Settings s, java.util.List<int[]> pts) {
        long seed = s.seed() * 48271L + 11; Style st = Style.ALL[s.get(K.STYLE)]; int[] a = pts.get(0); p.from = new int[]{a[0], a[2]};
        if (s.get(K.MODE) == 5) { Routes.river(p, pts, s.get(K.R_WIDTH), s.get(K.R_DEPTH), s.get(K.R_CURVE), s.on(K.R_PLANTS), seed); return; }
        int mat = s.get(K.P_MAT); String mix = mat == 0 ? new Rng(s.get(K.STYLE) * 31L + 5).pick(st.path) : Routes.PATH_MIX[mat];
        Routes.pave(p, Routes.through(p, pts, s.get(K.P_CURVE), true, seed), a[1], s.get(K.P_WIDTH), mix, st, s.on(K.P_LAMPS), s.on(K.P_SLABS), seed);
    }
    private static void next(Settings s) { if (s.on(K.REROLL)) s.reroll(); }
    private static void point(Settings s, int x, int y, int z) { s.set(K.HAS, 1); s.set(K.PX, x); s.set(K.PY, y); s.set(K.PZ, z); }
}
