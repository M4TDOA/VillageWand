package villagewand.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Lays out a whole village: square, streets, plots, buildings, farms, trees and an optional wall. */
public final class Village {
    public static final class Opt { public int style, radius = 40, density = 3, houseSize = 2, detail = 2; public int[] parts; public boolean shops = true, farms = true, walls, trees = true, interior = true, mixed; public long seed; }
    private final Plan p; private final Opt o; private final Rng r; private final int cx, cy, cz; private final Set<Long> taken = new HashSet<>(), road = new HashSet<>(); private final Style st; private final String mix; public int count;
    private Village(Plan p, int x, int y, int z, Opt o) { this.p = p; this.o = o; cx = x; cy = y; cz = z; r = new Rng(o.seed); st = Style.ALL[o.style].with(o.parts); mix = r.pick(st.path); }

    public static int generate(Plan p, int x, int y, int z, Opt o) { Village v = new Village(p, x, y, z, o); v.run(); return v.count; }

    private void run() {
        int g = p.ground(cx, cz, cy), sq = 5 + o.radius / 16; List<Integer> hs = new ArrayList<>();
        for (int x = -sq; x <= sq; x += 2) for (int z = -sq; z <= sq; z += 2) hs.add(p.ground(cx + x, cz + z, g)); java.util.Collections.sort(hs); int py = hs.get(hs.size() / 2);
        Noise n = new Noise(o.seed);
        for (int x = -sq - 5; x <= sq + 5; x++) for (int z = -sq - 5; z <= sq + 5; z++) { double d = Math.hypot(x, z) + n.at(x / 4.0, z / 4.0) * 1.2; int gx = cx + x, gz = cz + z, h = p.ground(gx, gz, py); if (!p.natural(gx, h, gz)) continue; if (d > sq + 5) continue; int t = (int) Math.max(0, Math.ceil(d - sq)); int to = h < py - t ? py - t : Math.min(h, py + t); if (Math.abs(to - h) < 14) Terrain.setHeight(p, gx, gz, h, to); if (d <= sq) { p.clearAbove(gx, gz, py, 8); p.set(gx, py, gz, Style.mix(mix, gx, py, gz)); road.add(Plan.key(gx, 0, gz)); } }
        // streets
        int k = 3 + (o.radius > 34 ? 1 : 0) + r.i(2); double a0 = r.d(0, 6.28); List<List<double[]>> streets = new ArrayList<>();
        for (int i = 0; i < k; i++) { double a = a0 + i * 2 * Math.PI / k + r.d(-.25, .25); List<double[]> s = walk(cx + Math.cos(a) * (sq - 1), cz + Math.sin(a) * (sq - 1), a, o.radius - sq + (o.walls ? 8 : 0), py); if (s.size() > 8) streets.add(s); }
        int main = streets.size(); if (o.radius >= 30) for (int i = 0; i < main; i++) { List<double[]> s = streets.get(i); int at = (int) (s.size() * r.d(.45, .65)); if (at < 6 || at + 2 >= s.size()) continue; double[] q = s.get(at), q2 = s.get(at + 2); double a = Math.atan2(q2[1] - q[1], q2[0] - q[0]) + (r.chance(.5) ? 1 : -1) * r.d(1.2, 1.8); List<double[]> b = walk(q[0], q[1], a, (int) (o.radius * r.d(.35, .6)), py); if (b.size() > 10) streets.add(b); }
        List<Set<Long>> cells = new ArrayList<>(); for (int i = 0; i < streets.size(); i++) { Set<Long> c = Routes.pave(p, streets.get(i), py, i < main ? 4 : 3, mix, st, false, true, o.seed + i); road.addAll(c); cells.add(c); }
        for (Long c : road) taken.add(c);
        // square: centre piece, bell and stalls
        put(new Building.Opt(o.radius > 44 || r.chance(.4) ? Kind.FOUNTAIN : Kind.WELL, o.style, o.radius > 50 ? 1 : 0, r.next()), cx, py, cz - 2, Dir.NORTH, true, true);
        for (int i = 0; i < 1 + o.radius / 20; i++) { double a = r.d(0, 6.28); int x = (int) (cx + Math.cos(a) * (sq - 1.5)), z = (int) (cz + Math.sin(a) * (sq - 1.5)); put(new Building.Opt(Kind.STALL, o.style, r.i(2), r.next()), x, py, z, Dir.of(cx - x, cz - z), true, true); }
        { int bx = cx + 4, bz = cz + 3; if (!taken2(bx, bz)) { p.set(bx, py + 1, bz, b0() ); p.set(bx, py + 2, bz, "bell[attachment=floor,facing=north]"); built.add(Plan.key(bx, 0, bz)); } }
        // buildings
        List<Kind> queue = new ArrayList<>(); if (o.radius >= 30) queue.add(Kind.TOWNHALL); if (o.shops) { queue.add(Kind.TAVERN); queue.add(Kind.BLACKSMITH); queue.add(Kind.GENERAL); if (o.radius >= 28) queue.add(Kind.CHURCH); Kind[] sh = Kind.group(1); for (int i = 0; i < o.radius / 9; i++) queue.add(r.pick(sh)); }
        List<int[]> spots = new ArrayList<>(); int step = Math.max(1, 5 - o.density);
        for (int si = 0; si < streets.size(); si++) { List<double[]> s = streets.get(si); double off = si < main ? 3.4 : 3; for (int i = 2; i < s.size() - 2; i += Math.max(2, step)) for (int side = -1; side <= 1; side += 2) { double[] a = s.get(Math.max(0, i - 2)), b = s.get(Math.min(s.size() - 1, i + 2)); double tx = b[0] - a[0], tz = b[1] - a[1], L = Math.max(1e-6, Math.hypot(tx, tz)); double nx = -tz / L * side, nz = tx / L * side; double jit = off + r.i(2); int x = (int) Math.round(s.get(i)[0] + nx * jit), z = (int) Math.round(s.get(i)[1] + nz * jit); spots.add(new int[]{x, z, Dir.of(-nx, -nz).ordinal(), (int) Math.hypot(x - cx, z - cz)}); } }
        spots.sort((a, b) -> Integer.compare(a[3], b[3])); int first = spots.size();
        for (int i = 0; i < first; i++) { int[] s = spots.get(i); Dir d = Dir.ALL[s[2]]; int back = 13 + r.i(5), side = r.in(-3, 3); int x = s[0] - d.dx * back + d.dz * side, z = s[1] - d.dz * back + d.dx * side; spots.add(new int[]{x, z, s[2], (int) Math.hypot(x - cx, z - cz)}); } /* a second row behind the street */ boolean mill = false; int tower = o.walls ? 0 : 1;
        for (int[] s : spots) {
            Kind kd; if (!queue.isEmpty()) kd = queue.get(0); else { double q = r.d(); double far = s[3] / (double) o.radius; kd = far > .7 && !mill && o.farms ? Kind.WINDMILL : far > .6 && q < .14 && o.farms ? Kind.BARN : far > .75 && tower > 0 ? Kind.WATCHTOWER : q < .22 ? Kind.COTTAGE : q < .5 ? Kind.HOUSE : q < .62 ? Kind.FARMHOUSE : q < .78 ? (far < .5 ? Kind.TOWNHOUSE : Kind.LONGHOUSE) : q < .86 && far < .7 ? Kind.MANOR : Kind.HOUSE; }
            int size = kd == Kind.TOWNHALL || kd == Kind.CHURCH ? Math.min(3, 1 + o.radius / 30) : Math.max(0, Math.min(4, o.houseSize + r.in(-1, 1))); if (kd == Kind.WATCHTOWER || kd == Kind.WINDMILL) size = r.in(0, 1);
            for (int t = 0; t < 3 && size >= 0; t++, size--) { Building.Opt q = new Building.Opt(kd, style(), size, r.next()); q.interior = o.interior; q.detail = o.detail; if (put(q, s[0], py, s[1], Dir.ALL[s[2]], false, false)) { count++; if (!queue.isEmpty()) queue.remove(0); if (kd == Kind.WINDMILL) mill = true; if (kd == Kind.WATCHTOWER) tower--; break; } }
        }
        if (o.farms) for (int i = 0, made = 0; i < 80 && made < 1 + o.radius / 12; i++) { double a = r.d(0, 6.28), d = r.d(.55, .98) * o.radius; int x = (int) (cx + Math.cos(a) * d), z = (int) (cz + Math.sin(a) * d); if (put(new Building.Opt(r.chance(.85) ? Kind.FARM : Kind.GARDEN, o.style, r.i(3), r.next()), x, py, z, Dir.of(cx - x, cz - z), false, false)) made++; }
        for (int i = 0; i < streets.size(); i++) lamps(streets.get(i), py, i < main ? 2 : 1.5);
        if (o.walls) wall(py);
        if (o.trees) for (int i = 0; i < o.radius * 7; i++) { double a = r.d(0, 6.28), d = Math.sqrt(r.d()) * (o.radius + 6); int x = (int) (cx + Math.cos(a) * d), z = (int) (cz + Math.sin(a) * d); if (!clear(x, z, 2)) continue; String t = Trees.forStyle(o.style, r); if (Trees.plant(p, x, z, py, r.chance(.2) && !t.equals("cactus") ? "bush" : t, r.i(3), r.next())) mark(x, z, 2); }
        // flowers
        String[] fl = st.flowers.split(","); for (int i = 0; i < o.radius * 14; i++) { double a = r.d(0, 6.28), d = Math.sqrt(r.d()) * o.radius; int x = (int) (cx + Math.cos(a) * d), z = (int) (cz + Math.sin(a) * d); if (taken.contains(Plan.key(x, 0, z))) continue; int h = p.ground(x, z, py); String id = p.id(x, h, z); if (p.kind(x, h + 1, z) != Blocks.EMPTY) continue; if (id.equals("grass_block")) { String f = r.chance(.5) ? "short_grass" : r.pick(fl); if (!Placer.tall(f) && !f.equals("cactus") && !f.startsWith("crimson") && !f.startsWith("warped")) p.set(x, h + 1, z, f); } else if (id.equals("sand") && r.chance(.15)) p.set(x, h + 1, z, "dead_bush"); }
    }
    private String b0() { return Style.mix(st.base[0], 0, 0, 0); }
    private int style() { return o.mixed && r.chance(.35) ? r.i(Style.ALL.length) : o.style; }

    /** Street that picks the gentlest heading at every step. */
    private List<double[]> walk(double x, double z, double a, int len, int y) {
        List<double[]> l = new ArrayList<>(); double want = a; int g = p.ground((int) Math.round(x), (int) Math.round(z), y); int wet = 0; Noise n = new Noise(o.seed ^ Double.doubleToLongBits(a));
        for (int i = 0; i < len; i++) { l.add(new double[]{x, z}); double best = 1e9, ba = a; int bg = g; boolean bw = false;
            for (int q = -3; q <= 3; q++) { double t = a + q * .13; int nx = (int) Math.round(x + Math.cos(t) * 4), nz = (int) Math.round(z + Math.sin(t) * 4), h = p.ground(nx, nz, g); boolean w = p.water(nx, nz, h); double c = Math.abs(h - g) * 1.1 + (w ? 6 : 0) + (p.natural(nx, h, nz) ? 0 : 30) + Math.abs(t - want - n.at(i / 12.0, 1.7) * 1.1) * 1.6; if (c < best) { best = c; ba = t; bg = h; bw = w; } }
            if (best > 25) break; a = ba; x += Math.cos(a); z += Math.sin(a); int h = p.ground((int) Math.round(x), (int) Math.round(z), g); if (p.water((int) Math.round(x), (int) Math.round(z), h)) { if (++wet > 14) { while (wet-- > 0 && !l.isEmpty()) l.remove(l.size() - 1); break; } } else { wet = 0; g = h; } }
        return l;
    }
    private final Set<Long> built = new HashSet<>();
    private boolean taken2(int x, int z) { return built.contains(Plan.key(x, 0, z)); }
    private void mark(int x, int z, int m) { for (int i = -m; i <= m; i++) for (int j = -m; j <= m; j++) taken.add(Plan.key(x + i, 0, z + j)); }
    private boolean clear(int x, int z, int m) { for (int i = -m; i <= m; i++) for (int j = -m; j <= m; j++) if (taken.contains(Plan.key(x + i, 0, z + j)) || built.contains(Plan.key(x + i, 0, z + j))) return false; return true; }

    private boolean cellFits(int x, int z, int y, boolean onSquare) {
        if (built.contains(Plan.key(x, 0, z))) return false; if (onSquare) return true; if (taken.contains(Plan.key(x, 0, z)) || road.contains(Plan.key(x, 0, z)) || Math.hypot(x - cx, z - cz) > o.radius + (o.walls ? 1 : 8)) return false;
        int g = p.ground(x, z, y); return !p.water(x, z, g) && p.natural(x, g, z);
    }
    private boolean put(Building.Opt q, int x, int y, int z, Dir f, boolean onSquare, boolean force) {
        q.parts = o.parts; Blueprint b = Building.generate(q, d -> { // a porch can still move the door up to 3 blocks forward: only judge cells that are covered either way
            for (Long k : d.foot) { int lx = Plan.kx(k), lz = Plan.kz(k); boolean sure = true; for (int s = 1; s <= 3 && sure; s++) sure = d.isFoot(lx, lz - s); if (!sure) continue; int ox = lx - d.doorX, oz = lz - d.doorZ + 1; if (!cellFits(x + Placer.rx(ox, oz, f), z + Placer.rz(ox, oz, f), y, onSquare)) return false; }
            return true; }); if (b == null) return false; List<int[]> cs = Placer.cells(b, x, z, f); int lo = 1 << 30, hi = -(1 << 30);
        for (int[] c : cs) { for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) { long k = Plan.key(c[0] + i, 0, c[1] + j); if (built.contains(k) || !onSquare && taken.contains(k) && (i == 0 && j == 0 || road.contains(k) && !b.isFoot(0, 0))) return false; if (!onSquare && road.contains(k) && i == 0 && j == 0) return false; }
            if (!onSquare && Math.hypot(c[0] - cx, c[1] - cz) > o.radius + (o.walls ? 1 : 8)) return false; int g = p.ground(c[0], c[1], y); if (!onSquare && (p.water(c[0], c[1], g) || !p.natural(c[0], g, c[1]))) return false; lo = Math.min(lo, g); hi = Math.max(hi, g); }
        if (hi - lo > (b.soft ? 3 : 5 + q.size)) return false;
        int fy = Placer.place(p, b, x, y, z, f, !onSquare, road); for (int[] c : cs) { built.add(Plan.key(c[0], 0, c[1])); for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) taken.add(Plan.key(c[0] + i, 0, c[1] + j)); }
        if (b.hasDoor) for (int i = 0; i < 22; i++) { int wx = x + f.dx * i, wz = z + f.dz * i; long k = Plan.key(wx, 0, wz); if (road.contains(k) || built.contains(k)) break; taken.add(k); int g = p.ground(wx, wz, fy); if (p.natural(wx, g, wz) && !p.water(wx, wz, g)) { p.clearAbove(wx, wz, g, 3); p.set(wx, g, wz, Style.mix(mix, wx, g, wz)); } }
        return true;
    }
    private Blueprint lamp() { Building.Opt q = new Building.Opt(Kind.LAMP, o.style, 1, o.seed); q.parts = o.parts; return Building.generate(q); }
    private void lamps(List<double[]> s, int y, double half) { int side = 1; for (int i = 5; i < s.size() - 3; i += 11) { double[] a = s.get(i - 2), b = s.get(i + 2); double tx = b[0] - a[0], tz = b[1] - a[1], L = Math.max(1e-6, Math.hypot(tx, tz)); for (int t = 0; t < 2; t++) { int x = (int) Math.round(s.get(i)[0] - tz / L * (half + 1.3) * side), z = (int) Math.round(s.get(i)[1] + tx / L * (half + 1.3) * side); side = -side; int g = p.ground(x, z, y); long k = Plan.key(x, 0, z); if (built.contains(k) || road.contains(k) || p.water(x, z, g) || !p.natural(x, g, z)) continue; Placer.place(p, lamp(), x, g, z, Dir.of(tz * -side, -tx * -side), false, null); mark(x, z, 1); built.add(k); break; } } }

    private void wall(int y) {
        String base = r.pick(st.base), post = r.pick(st.post), trim = r.pick(st.trim); boolean palisade = Style.pillar(post) && !st.name.equals("Castle") && r.chance(.5); int R = o.radius + 4, h = 4 + r.i(2); int n = (int) (R * 7); Noise nz = new Noise(o.seed + 9); Set<Long> done = new HashSet<>(); double prev = y;
        int[] hs = new int[n]; int[][] pos = new int[n][]; for (int i = 0; i < n; i++) { double a = 2 * Math.PI * i / n, d = R + nz.fbm(Math.cos(a) * 2 + 5, Math.sin(a) * 2 + 5, 2) * 6; pos[i] = new int[]{(int) Math.round(cx + Math.cos(a) * d), (int) Math.round(cz + Math.sin(a) * d)}; hs[i] = p.ground(pos[i][0], pos[i][1], y); }
        for (int i = 0; i < n; i++) { double s = 0; for (int j = -12; j <= 12; j++) s += hs[Math.floorMod(i + j, n)]; int top = (int) Math.round(s / 25) + h; int x = pos[i][0], z = pos[i][1]; if (!done.add(Plan.key(x, 0, z))) continue; boolean gate = false; for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) if (road.contains(Plan.key(x + a, 0, z + b))) gate = true; if (built.contains(Plan.key(x, 0, z))) continue; int g = hs[i], w = g; if (p.water(x, z, g)) while (p.kind(x, w + 1, z) == Blocks.FLUID) w++;
            p.clearAbove(x, z, g, 12); if (gate && road.contains(Plan.key(x, 0, z))) { int gg = p.ground(x, z, y); for (int q = gg + 5; q <= Math.max(top, gg + 5); q++) p.set(x, q, z, palisade ? Building.log(post, "y") : Style.mix(base, x, q, z)); continue; }
            int t = Math.max(top + (gate ? 2 : 0), g + 3) + (palisade && ((x + z) & 1) == 0 ? 1 : 0); for (int q = g + 1; q <= t; q++) p.set(x, q, z, palisade || gate ? Building.log(post, "y") : Style.mix(base, x, q, z)); if (!palisade && ((x + z) & 1) == 0) p.set(x, t + 1, z, Style.mix(base, x, t, z)); if (gate && ((x + z) & 3) == 0 && !st.light.equals("sea_lantern")) p.set(x, t + 1, z, st.light); taken.add(Plan.key(x, 0, z)); }
    }
}
