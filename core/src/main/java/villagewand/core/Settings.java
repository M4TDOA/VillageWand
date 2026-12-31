package villagewand.core;

/** All tool options as a compact list of numbers, stored on the item. */
public final class Settings {
    public enum K {
        MODE(0, 7, 1), STYLE(0, Style.ALL.length - 1, 0), HOUSE(0, 7, 0), SHOP(0, 14, 0), LANDMARK(0, 14, 0),
        SIZE(0, 4, 2), DETAIL(0, 4, 2), ROOF(0, 8, 0), FLOORS(0, 5, 0), FACING(0, 4, 0), INTERIOR(0, 1, 1), GARDEN(0, 1, 1), BLEND(0, 1, 1), REROLL(0, 1, 1),
        P_WIDTH(1, 9, 3), P_MAT(0, Routes.PATHS.length - 1, 0), P_CURVE(0, 5, 2), P_LAMPS(0, 1, 1), P_SLABS(0, 1, 1), P_CHAIN(0, 1, 1),
        R_WIDTH(3, 25, 7), R_DEPTH(1, 8, 3), R_CURVE(0, 5, 3), R_PLANTS(0, 1, 1),
        T_OP(0, Terrain.OPS.length - 1, 0), T_RADIUS(2, 32, 8), T_POWER(1, 10, 4), T_PAINT(0, Terrain.PAINT.length - 1, 0),
        TREE(0, Trees.TYPES.length - 1, 0), TREE_SIZE(0, 4, 1), TREE_COUNT(1, 30, 1), TREE_SPREAD(1, 24, 8),
        V_RADIUS(24, 80, 40), V_DENSITY(1, 5, 3), V_HOUSE(0, 4, 2), V_SHOPS(0, 1, 1), V_FARMS(0, 1, 1), V_WALLS(0, 1, 0), V_TREES(0, 1, 1), V_MIX(0, 1, 0), V_PEOPLE(0, 1, 0),
        C_WALL(0, Part.WALL), C_ROOF(0, Part.ROOF), C_FRAME(0, Part.FRAME), C_TRIM(0, Part.TRIM), C_DOOR(0, Part.DOOR), C_GLASS(0, Part.GLASS), C_BASE(0, Part.BASE), C_CLOTH(0, Part.CLOTH),
        GRID(0, 1, 0), G_SIZE(5, 9, 7), G_WIDTH(1, 4, 1), G_DEPTH(1, 4, 1), G_ACTION(0, 2, 0), ANIM(0, 3, 2),
        SEED(0, 9999999, 1234567), HAS(0, 1, 0), PX(-30000000, 30000000, 0), PY(-2048, 2048, 0), PZ(-30000000, 30000000, 0);
        public final int min, max, def; K(int a, int b, int d) { min = a; max = b; def = d; part = null; }
        /** set for the material choices */
        public final Part part; K(int d, Part p) { min = 0; max = p.ids.length - 1; def = d; part = p; }
    }
    private final int[] v = new int[K.values().length];
    public Settings() { for (K k : K.values()) v[k.ordinal()] = k.def; }
    /** Never trusts its input: every value is clamped. */
    public static Settings parse(String s) {
        Settings o = new Settings(); if (s == null || s.isEmpty()) return o; String[] p = s.split(",");
        for (K k : K.values()) if (k.ordinal() < p.length) try { o.set(k, Integer.parseInt(p[k.ordinal()].trim())); } catch (NumberFormatException e) { /* keep default */ }
        return o;
    }
    public int get(K k) { return v[k.ordinal()]; }
    public boolean on(K k) { return get(k) != 0; }
    public void set(K k, int x) { v[k.ordinal()] = Math.max(k.min, Math.min(k.max, x)); }
    @Override public String toString() { StringBuilder b = new StringBuilder(); for (int i = 0; i < v.length; i++) { if (i > 0) b.append(','); b.append(v[i]); } return b.toString(); }
    public int[] parts() { int[] p = new int[Part.values().length]; for (K k : K.values()) if (k.part != null) p[k.part.ordinal()] = get(k); return p; }
    public long seed() { return get(K.SEED); }
    public void reroll() { set(K.SEED, new Rng(System.nanoTime() ^ seed()).i(10000000)); }
}
