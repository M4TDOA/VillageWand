package villagewand.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import villagewand.core.Settings.K;

/**
 * Grid building. Pieces snap to a world grid; touching pieces become one building that is generated again as a whole,
 * so walls open up, roofs run into each other and storeys stack.
 */
public final class Grid {
    static final int MAX_FLOORS = 10, REACH = 60;

    /** One merged building. Never changed after it is made, so undo can keep old copies. */
    static final class Site {
        int size, baseY, ox, oz, raise; Dir front; String cfg; Map<Long, Integer> cells = new LinkedHashMap<>(); Set<Long> placed = new HashSet<>();
        /** the land as it was: position to {block before, block after} */
        Map<Long, String[]> land = new LinkedHashMap<>();
        Site copy() { Site s = new Site(); s.size = size; s.baseY = baseY; s.ox = ox; s.oz = oz; s.raise = raise; s.front = front; s.cfg = cfg; s.cells = new LinkedHashMap<>(cells); s.placed = placed; s.land = land; return s; }
        boolean has(int cx, int cz) { return cells.containsKey(key(cx, cz)); }
        int top(int cx, int cz) { return baseY + cells.get(key(cx, cz)) * Building.H; }
    }
    private List<Site> sites = new ArrayList<>();

    static long key(int a, int b) { return Plan.key(a, 0, b); }
    public List<Object> snapshot() { return new ArrayList<>(sites); }
    public void restore(List<Object> l) { List<Site> n = new ArrayList<>(); for (Object o : l) n.add((Site) o); sites = n; }

    /** Cells a piece covers when its first cell is at the click: away from the player and to the right. */
    public static List<int[]> piece(Settings s, int cx, int cz, Dir look) {
        List<int[]> l = new ArrayList<>(); Dir r = look.turn(1); for (int i = 0; i < s.get(K.G_WIDTH); i++) for (int j = 0; j < s.get(K.G_DEPTH); j++) l.add(new int[]{cx + r.dx * i + look.dx * j, cz + r.dz * i + look.dz * j}); return l;
    }

    private Site at(int cx, int cz, int size, int y) { for (Site t : sites) if (t.size == size && t.has(cx, cz) && y > t.baseY - 12 && y < t.top(cx, cz) + 40) return t; return null; }
    /** The piece under a block, also for eaves and trim that stick out a little. */
    private Object[] find(int x, int y, int z, int reach) {
        for (Site t : sites) if (t.placed.contains(Plan.key(x, y, z))) { // porches, awnings and steps belong to the closest piece
            long best = 0; double d = 1e9; for (Long k : t.cells.keySet()) { double c = Math.hypot(Plan.kx(k) * t.size + (t.size - 1) / 2.0 - x, Plan.kz(k) * t.size + (t.size - 1) / 2.0 - z); if (c < d) { d = c; best = k; } }
            return new Object[]{t, Plan.kx(best), Plan.kz(best)};
        }
        for (int r = 0; r <= reach; r++) for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) if (Math.max(Math.abs(i), Math.abs(j)) == r) for (Site t : sites) { int cx = Math.floorDiv(x + i, t.size), cz = Math.floorDiv(z + j, t.size); if (t.has(cx, cz) && y > t.baseY - 4 && y < t.top(cx, cz) + 40 && (r == 0 || y >= t.baseY + 3)) return new Object[]{t, cx, cz}; }
        return null;
    }

    void click(Plan p, Settings s, int x, int y, int z, int fx, int fy, int fz, Dir look) {
        int action = s.get(K.G_ACTION); Object[] hit = find(x, y, z, 3);
        if (action != 0) {
            if (hit == null) { p.message = action == 1 ? "Aim at a grid building to remove a piece" : "Aim at a grid building to change its look"; return; }
            Site old = (Site) hit[0], n = old.copy(); if (action == 1) { long k = key((Integer) hit[1], (Integer) hit[2]); int f = n.cells.get(k) - 1; if (f > 0) n.cells.put(k, f); else n.cells.remove(k); p.message = "Piece removed"; } else { n.cfg = s.toString(); p.message = "New look"; if (s.on(K.REROLL)) s.reroll(); }
            build(p, one(old), n); return;
        }
        // side of a block: the piece next to it. Top of a building: stack.
        boolean solid = Blocks.kind(p.id(x, y, z)) == Blocks.SOLID; Site t = null; int cx, cz, size = s.get(K.G_SIZE);
        if (hit != null) size = ((Site) hit[0]).size;
        if (hit != null && (fy > 0 && y > ((Site) hit[0]).baseY || y >= ((Site) hit[0]).top((Integer) hit[1], (Integer) hit[2]) && solid)) { t = (Site) hit[0]; cx = (Integer) hit[1]; cz = (Integer) hit[2]; }
        else { cx = Math.floorDiv(x + fx, size); cz = Math.floorDiv(z + fz, size); t = at(cx, cz, size, y); }
        if (t != null) { // stack
            Site n = t.copy(); int up = 0; for (int[] c : piece(s, cx, cz, look)) { Integer f = n.cells.get(key(c[0], c[1])); if (f != null && f < MAX_FLOORS) { n.cells.put(key(c[0], c[1]), f + 1); up++; } }
            if (up == 0) { p.message = "This building is at its highest"; return; } build(p, one(t), n); p.message = "Storey added"; return;
        }
        List<int[]> cells = piece(s, cx, cz, look); List<Site> near = new ArrayList<>(); int floors = Math.max(1, s.get(K.FLOORS)); List<Integer> hs = new ArrayList<>();
        for (int[] c : cells) for (int i = 1; i < size; i += 2) for (int j = 1; j < size; j += 2) { int g = p.land(c[0] * size + i, c[1] * size + j, y); while (p.kind(c[0] * size + i, g + 1, c[1] * size + j) == Blocks.FLUID) g++; hs.add(g); }
        java.util.Collections.sort(hs); int ground = hs.get(hs.size() / 2);
        for (Site q : sites) if (q.size == size && Math.abs(q.baseY - ground) <= 6) { boolean touch = false; for (int[] c : cells) for (Dir d : Dir.ALL) if (q.has(c[0] + d.dx, c[1] + d.dz)) touch = true; if (touch) near.add(q); }
        Site n; if (near.isEmpty()) { n = new Site(); n.size = size; n.front = Tool.facing(s, look); n.cfg = s.toString(); n.baseY = Integer.MIN_VALUE; n.ox = cells.get(0)[0]; n.oz = cells.get(0)[1]; } else n = near.get(0).copy();
        for (Site q : near) for (Map.Entry<Long, Integer> e : q.cells.entrySet()) n.cells.putIfAbsent(e.getKey(), e.getValue());
        for (int[] c : cells) n.cells.putIfAbsent(key(c[0], c[1]), floors);
        for (Long k : n.cells.keySet()) if (Math.abs(Plan.kx(k) - n.ox) * size > REACH || Math.abs(Plan.kz(k) - n.oz) * size > REACH) { p.message = "This building can't get any longer"; return; }
        if (n.baseY == Integer.MIN_VALUE) { n.raise = blueprint(n).raise; n.baseY = ground + n.raise; }
        build(p, near, n); p.message = near.isEmpty() ? "First piece placed. Click its side or top to add more" : near.size() > 1 ? "Buildings joined" : "Piece joined";
        if (near.isEmpty() && s.on(K.REROLL)) s.reroll();
    }
    private static List<Site> one(Site s) { List<Site> l = new ArrayList<>(); l.add(s); return l; }

    /** Replace the old buildings with the new one. */
    private void build(Plan p, List<Site> old, Site n) {
        Set<Long> before = new HashSet<>(); for (Site o : old) before.addAll(o.placed); p.owned = before;
        // give the land back, the building made last first
        List<Site> order = new ArrayList<>(old); order.sort((a, b) -> sites.indexOf(b) - sites.indexOf(a));
        for (Site o : order) {
            for (Long k : o.placed) p.set(Plan.kx(k), Plan.ky(k), Plan.kz(k), before(o.land.get(k)));
            for (Map.Entry<Long, String[]> e : o.land.entrySet()) { long k = e.getKey(); if (o.placed.contains(k)) continue; int x = Plan.kx(k), y = Plan.ky(k), z = Plan.kz(k); String now = p.id(x, y, z), put = e.getValue()[1]; if (now.equals(put) || Blocks.kind(now) == Blocks.NATURAL && Blocks.kind(put) == Blocks.NATURAL) p.set(x, y, z, before(e.getValue())); }
        }
        List<Site> l = new ArrayList<>(sites); l.removeAll(old); n.placed = new HashSet<>(); n.land = new LinkedHashMap<>();
        if (!n.cells.isEmpty()) {
            Settings s = Settings.parse(n.cfg); Blueprint b = blueprint(n); int[] a = origin(n); p.trace = new LinkedHashMap<>(); Placer.place(p, b, a[0], n.baseY, a[1], n.front, s.on(K.BLEND), null, n.baseY); n.placed = p.record; p.record = null; p.settle(); for (Map.Entry<Long, String> e : p.trace.entrySet()) { String put = Blocks.id(p.edits.get(e.getKey())); if (!put.equals(e.getValue()) || n.placed.contains(e.getKey())) n.land.put(e.getKey(), new String[]{e.getValue(), put}); } p.trace = null; p.villagers.clear(); l.add(n);
        }
        sites = l;
    }

    private static String before(String[] c) { int k = c == null ? Blocks.EMPTY : Blocks.kind(c[0]); return k == Blocks.NATURAL || k == Blocks.FLUID ? c[0] : Blocks.AIR; }

    /** World position of the building's local origin: the first cell's front corner. */
    private static int[] origin(Site n) { int[] r = local(n, n.ox, n.oz, 0, 0); return new int[]{Placer.rx(r[0], r[1], n.front), Placer.rz(r[0], r[1], n.front)}; }
    private static int[] local(Site n, int cx, int cz, int ox, int oz) {
        Dir inv = Dir.ALL[4 - n.front.ordinal() & 3]; int x0 = cx * n.size, z0 = cz * n.size, x1 = x0 + n.size - 1, z1 = z0 + n.size - 1; int ax = Placer.rx(x0, z0, inv), az = Placer.rz(x0, z0, inv), bx = Placer.rx(x1, z1, inv), bz = Placer.rz(x1, z1, inv);
        return new int[]{Math.min(ax, bx) - ox, Math.min(az, bz) - oz, Math.max(ax, bx) - ox, Math.max(az, bz) - oz};
    }

    private static Blueprint blueprint(Site n) {
        int[] o = local(n, n.ox, n.oz, 0, 0); Settings s = Settings.parse(n.cfg); Building.Opt q = Tool.building(s); q.cells = new ArrayList<>(); Map<Long, Integer> left = new LinkedHashMap<>();
        for (Map.Entry<Long, Integer> e : n.cells.entrySet()) { int[] r = local(n, Plan.kx(e.getKey()), Plan.kz(e.getKey()), o[0], o[1]); left.put(key(Math.floorDiv(r[0], n.size), Math.floorDiv(r[1], n.size)), e.getValue()); }
        while (!left.isEmpty()) { // biggest rectangle of equal height first
            int[] best = null; for (Map.Entry<Long, Integer> e : left.entrySet()) { int cx = Plan.kx(e.getKey()), cz = Plan.kz(e.getKey()), f = e.getValue(), maxW = 99; for (int d = 0; d < 99; d++) { int w = 0; while (w < maxW && Integer.valueOf(f).equals(left.get(key(cx + w, cz + d)))) w++; if (w == 0) break; maxW = w; int[] c = {cx, cz, w, d + 1, f}; if (best == null || w * (d + 1) > best[2] * best[3] || w * (d + 1) == best[2] * best[3] && (cz < best[1] || cz == best[1] && cx < best[0])) best = c; } }
            for (int i = 0; i < best[2]; i++) for (int j = 0; j < best[3]; j++) left.remove(key(best[0] + i, best[1] + j));
            q.cells.add(new int[]{best[0] * n.size, best[1] * n.size, (best[0] + best[2]) * n.size - 1, (best[1] + best[3]) * n.size - 1, best[4]});
        }
        return Building.generate(q);
    }
    /** What a single piece looks like, for the menu. */
    static Blueprint sample(Settings s) { Site n = new Site(); n.size = s.get(K.G_SIZE); n.front = Dir.NORTH; n.cfg = s.toString(); for (int[] c : piece(s, 0, 0, Dir.SOUTH)) n.cells.put(key(-c[0], c[1]), Math.max(1, s.get(K.FLOORS))); return blueprint(n); }

    // ---------------------------------------------------------------- saving
    public String save() {
        StringBuilder b = new StringBuilder("villagewand-grid 2\n");
        for (Site t : sites) { b.append(t.size).append(' ').append(t.baseY).append(' ').append(t.ox).append(' ').append(t.oz).append(' ').append(t.front.ordinal()).append(' ').append(t.cfg).append(' ').append(t.raise).append('|'); for (Map.Entry<Long, Integer> e : t.cells.entrySet()) b.append(Long.toString(e.getKey(), 36)).append(':').append(e.getValue()).append(' '); b.append('|'); for (Long k : t.placed) b.append(Long.toString(k, 36)).append(' '); b.append('|'); List<String> names = new ArrayList<>(); StringBuilder m = new StringBuilder(); for (Map.Entry<Long, String[]> e : t.land.entrySet()) { m.append(Long.toString(e.getKey(), 36)); for (String q : e.getValue()) { int i = names.indexOf(q); if (i < 0) { i = names.size(); names.add(q); } m.append(':').append(i); } m.append(' '); } b.append(String.join(" ", names)).append('|').append(m).append('\n'); }
        return b.toString();
    }
    public static Grid load(String text) {
        Grid g = new Grid(); String[] ls = text.split("\n"); if (ls.length == 0 || !ls[0].startsWith("villagewand-grid 2")) return g;
        for (int i = 1; i < ls.length; i++) try { String[] p = ls[i].split("\\|", -1), h = p[0].split(" "); Site t = new Site(); t.size = Math.max(5, Math.min(9, Integer.parseInt(h[0]))); t.baseY = Integer.parseInt(h[1]); t.ox = Integer.parseInt(h[2]); t.oz = Integer.parseInt(h[3]); t.front = Dir.ALL[Integer.parseInt(h[4]) & 3]; t.cfg = Settings.parse(h[5]).toString(); t.raise = h.length > 6 ? Integer.parseInt(h[6]) : 0;
            for (String c : p[1].trim().split(" ")) { String[] kv = c.split(":"); t.cells.put(Long.parseLong(kv[0], 36), Math.max(1, Math.min(MAX_FLOORS, Integer.parseInt(kv[1])))); } for (String c : p[2].trim().split(" ")) if (!c.isEmpty()) t.placed.add(Long.parseLong(c, 36)); String[] names = p[3].split(" "); for (String c : p[4].trim().split(" ")) if (!c.isEmpty()) { String[] q = c.split(":"); t.land.put(Long.parseLong(q[0], 36), new String[]{names[Integer.parseInt(q[1])], names[Integer.parseInt(q[2])]}); } g.sites.add(t); } catch (RuntimeException e) { /* skip a damaged line */ }
        return g;
    }
}
