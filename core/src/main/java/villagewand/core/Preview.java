package villagewand.core;

import java.util.HashMap;
import java.util.Map;
import villagewand.core.Settings.K;

/** Draws what the current settings would build, on a small imaginary landscape. */
public final class Preview {
    private Preview() {}
    private static final class Land implements WorldView {
        final Map<Long, String> m = new HashMap<>(); final Noise n = new Noise(42); final double amp; final String top; final int sea;
        Land(double a, String t, int sea) { amp = a; top = t; this.sea = sea; }
        int h(int x, int z) { return (int) Math.round(64 + n.fbm(x / 38.0 + 3, z / 38.0, 3) * amp); }
        String get(int x, int y, int z) { String s = m.get(Plan.key(x, y, z)); if (s != null) return s; int h = h(x, z); return y > h ? (y <= sea ? "water" : "air") : y == h ? (h < sea ? "sand" : top) : y > h - 3 ? Terrain.under(top) : "stone"; }
        @Override public String id(int x, int y, int z) { return Blocks.id(get(x, y, z)); }
        @Override public int minY() { return -64; } @Override public int maxY() { return 320; }
    }
    /** ARGB pixels, transparent where there is nothing. */
    public static int[] draw(Settings in, int w, int h, double yaw) {
        Settings s = Settings.parse(in.toString()); int m = s.get(K.MODE); if (Tool.onGrid(s)) return Raster.blueprint(Grid.sample(s), w, h, yaw, 0, s.get(K.G_SIZE)); if (m >= 1 && m <= 3) return Raster.blueprint(Building.generate(Tool.building(s)), w, h, yaw, 0);
        Style st = Style.ALL[s.get(K.STYLE)]; int op = s.get(K.T_OP); boolean isle = m == 6 && op == 9; String top = m == 0 || m == 7 ? st.ground : "grass_block";
        if (m == 7) { String t = Trees.TYPES[s.get(K.TREE)]; if (t.equals("cactus") || t.equals("palm")) top = "sand"; }
        Land l = new Land(m == 0 ? 7 : m == 6 ? 12 : m == 7 ? 1 : 12, top, isle ? 70 : -99); Plan p = new Plan(l); int r = m == 0 ? s.get(K.V_RADIUS) + 8 : m == 6 ? s.get(K.T_RADIUS) + 5 : m == 7 ? (s.get(K.TREE_COUNT) == 1 ? 6 : s.get(K.TREE_SPREAD) + 5) : 26;
        if (m == 4 || m == 5) { s.set(K.HAS, 1); s.set(K.PX, -r + 3); s.set(K.PY, 64); s.set(K.PZ, -r / 2); if (m == 5) r = Math.max(r, s.get(K.R_WIDTH) + 14); Tool.use(p, s, r - 3, 64, r / 2, Dir.NORTH); }
        else Tool.use(p, s, 0, l.h(0, 0), 0, Dir.SOUTH);
        for (Map.Entry<Long, String> e : p.edits.entrySet()) l.m.put(e.getKey(), e.getValue());
        int lo = 999, hi = 0; for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) lo = Math.min(lo, l.h(x, z)); for (Long k : p.edits.keySet()) if (!l.m.get(k).equals("air") && Math.abs(Plan.kx(k)) <= r && Math.abs(Plan.kz(k)) <= r) { hi = Math.max(hi, Plan.ky(k)); lo = Math.min(lo, Math.max(Plan.ky(k), lo - 6)); }
        hi = Math.max(hi, lo + 8); return Raster.render((x, y, z) -> { String q = l.get(x, y, z); return q.equals("air") ? null : q; }, -r, lo - 3, -r, r + 1, hi + 2, r + 1, w, h, yaw, m == 0 ? .75 : .56, 0);
    }
}
