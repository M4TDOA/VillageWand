package villagewand.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/** Roads and rivers between points. */
public final class Routes {
    private Routes() {}
    public static final String[] PATHS = {"Match style", "Dirt path", "Gravel", "Cobblestone", "Stone brick", "Brick", "Sandstone", "Planks", "Coarse dirt", "Deepslate", "Mossy stone", "Quartz", "Blackstone"};
    public static final String[] PATH_ICONS = {"auto", "dirt_path", "gravel", "cobblestone", "stone_bricks", "bricks", "sandstone", "spruce_planks", "coarse_dirt", "deepslate_bricks", "mossy_cobblestone", "quartz_block", "polished_blackstone_bricks"};
    static final String[] PATH_MIX = {"", "dirt_path", "gravel,gravel,dirt_path,andesite", "cobblestone,cobblestone,andesite,gravel,stone", "stone_bricks,stone_bricks,cracked_stone_bricks,andesite,cobblestone", "bricks,bricks,granite,terracotta", "smooth_sandstone,sandstone,cut_sandstone",
            "spruce_planks,spruce_planks,oak_planks", "coarse_dirt,dirt_path,rooted_dirt,coarse_dirt", "deepslate_bricks,cobbled_deepslate,deepslate_tiles", "mossy_cobblestone,moss_block,cobblestone,mossy_stone_bricks", "smooth_quartz,calcite,polished_diorite", "polished_blackstone_bricks,blackstone,basalt"};

    /** A* over the ground, then smoothed and wobbled into a natural curve. */
    static List<double[]> route(Plan p, int x0, int y0, int z0, int x1, int y1, int z1, double curve, boolean avoidWater, long seed) {
        int pad = 14, minX = Math.min(x0, x1) - pad, minZ = Math.min(z0, z1) - pad, w = Math.abs(x1 - x0) + 2 * pad + 1, d = Math.abs(z1 - z0) + 2 * pad + 1; List<double[]> raw = new ArrayList<>();
        if ((long) w * d <= 60000) {
            int[] h = new int[w * d]; java.util.Arrays.fill(h, Integer.MIN_VALUE); byte[] bad = new byte[w * d]; double[] g = new double[w * d]; java.util.Arrays.fill(g, 1e18); int[] from = new int[w * d]; java.util.Arrays.fill(from, -1); boolean[] closed = new boolean[w * d];
            PriorityQueue<double[]> pq = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0])); int s = (z0 - minZ) * w + x0 - minX, t = (z1 - minZ) * w + x1 - minX; g[s] = 0; pq.add(new double[]{0, s}); height(p, h, bad, w, minX, minZ, s, y0); int left = 30000;
            while (!pq.isEmpty() && left-- > 0) {
                int c = (int) pq.poll()[1]; if (closed[c]) continue; closed[c] = true; if (c == t) break; int cx = c % w, cz = c / w;
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) { if (a == 0 && b == 0) continue; int nx = cx + a, nz = cz + b; if (nx < 0 || nz < 0 || nx >= w || nz >= d) continue; int n = nz * w + nx; if (closed[n]) continue; height(p, h, bad, w, minX, minZ, n, h[c]);
                    if (bad[n] == 2 && n != t) continue; int dh = Math.abs(h[n] - h[c]); double cost = (a != 0 && b != 0 ? 1.41 : 1) + dh * dh * 1.6 + (bad[n] == 1 && avoidWater ? 5 : 0); double q = g[c] + cost; if (q < g[n]) { g[n] = q; from[n] = c; pq.add(new double[]{q + Math.hypot(nx - (x1 - minX), nz - (z1 - minZ)), n}); } }
            }
            if (from[t] >= 0) { for (int c = t; c >= 0; c = from[c]) raw.add(0, new double[]{minX + c % w, minZ + c / w}); }
        }
        if (raw.isEmpty()) { int n = (int) Math.max(1, Math.hypot(x1 - x0, z1 - z0)); for (int i = 0; i <= n; i++) raw.add(new double[]{x0 + (x1 - x0) * (double) i / n, z0 + (z1 - z0) * (double) i / n}); }
        Noise nz = new Noise(seed); int n = raw.size(); List<double[]> out = new ArrayList<>(); int win = 4; double off = (seed & 1023) * .37;
        for (int i = 0; i < n; i++) { double sx = 0, sz = 0; int k = 0; int ww = Math.min(win, Math.min(i, n - 1 - i)); for (int j = i - ww; j <= i + ww; j++) { sx += raw.get(j)[0]; sz += raw.get(j)[1]; k++; } double px = sx / k, pz = sz / k;
            double[] a = raw.get(Math.max(0, i - 3)), b = raw.get(Math.min(n - 1, i + 3)); double tx = b[0] - a[0], tz = b[1] - a[1], L = Math.max(1e-6, Math.hypot(tx, tz)), fade = Math.min(1, Math.min(i, n - 1 - i) / 10.0), wob = nz.fbm(i / 22.0 + off, off, 2) * curve * 2.2 * fade; out.add(new double[]{px - tz / L * wob, pz + tx / L * wob}); }
        return out;
    }
    /** A center line through all points: long gaps find their own way over the land, close points are followed as drawn. */
    static List<double[]> through(Plan p, List<int[]> pts, double curve, boolean avoidWater, long seed) {
        List<double[]> all = new ArrayList<>(); boolean clicked = false;
        for (int i = 1; i < pts.size(); i++) {
            int[] a = pts.get(i - 1), b = pts.get(i); double len = Math.hypot(b[0] - a[0], b[2] - a[2]); List<double[]> part;
            if (len > 14) clicked = true; if (len > 14) part = route(p, a[0], a[1], a[2], b[0], b[1], b[2], curve, avoidWater, seed + b[0] * 31L + b[2]);
            else { part = new ArrayList<>(); int n = (int) Math.max(1, Math.ceil(len)); for (int k = 0; k <= n; k++) part.add(new double[]{a[0] + (b[0] - a[0]) * (double) k / n, a[2] + (b[2] - a[2]) * (double) k / n}); }
            for (int k = all.isEmpty() ? 0 : 1; k < part.size(); k++) all.add(part.get(k));
        }
        if (pts.size() == 2) return all; int n = all.size(), win = clicked ? 5 + (int) (curve * 2) : 4; List<double[]> out = new ArrayList<>(); // rounds the corners where parts meet
        for (int i = 0; i < n; i++) { int w = Math.min(win, Math.min(i, n - 1 - i)); double x = 0, z = 0; for (int j = i - w; j <= i + w; j++) { x += all.get(j)[0]; z += all.get(j)[1]; } out.add(new double[]{x / (2 * w + 1), z / (2 * w + 1)}); }
        return out;
    }
    private static void height(Plan p, int[] h, byte[] bad, int w, int minX, int minZ, int n, int hint) { if (h[n] != Integer.MIN_VALUE) return; int x = minX + n % w, z = minZ + n / w; int g = p.ground(x, z, hint); if (p.water(x, z, g)) { bad[n] = 1; while (p.kind(x, g + 1, z) == Blocks.FLUID) g++; } else if (!p.natural(x, g, z)) bad[n] = 2; h[n] = g; }

    /** Pave a road along the points. Returns the columns it covers. */
    static Set<Long> pave(Plan p, List<double[]> pts, int hint, double width, String mix, Style st, boolean lamps, boolean slabs, long seed) {
        int n = pts.size(); int[] g = new int[n]; boolean[] wet = new boolean[n]; int last = hint; Rng r = new Rng(seed); String trim = r.pick(st.trim), fence = r.pick(st.fence);
        for (int i = 0; i < n; i++) { int x = (int) Math.round(pts.get(i)[0]), z = (int) Math.round(pts.get(i)[1]); int y = p.ground(x, z, last); if (p.water(x, z, y)) { wet[i] = true; while (p.kind(x, y + 1, z) == Blocks.FLUID) y++; y++; } g[i] = y; last = y; }
        int[] s = new int[n]; for (int i = 0; i < n; i++) { double a = 0; int k = 0; for (int j = Math.max(0, i - 4); j <= Math.min(n - 1, i + 4); j++) { a += g[j]; k++; } s[i] = (int) Math.round(a / k); if (wet[i]) s[i] = Math.max(s[i], g[i]); }
        for (int i = 1; i < n; i++) s[i] = Math.max(s[i - 1] - 1, Math.min(s[i - 1] + 1, s[i])); // walkable
        double half = width / 2; int R = (int) Math.ceil(half) + 3; Map<Long, double[]> near = new HashMap<>();
        for (int i = 0; i < n; i++) { double px = pts.get(i)[0], pz = pts.get(i)[1]; for (int x = (int) Math.floor(px) - R; x <= px + R; x++) for (int z = (int) Math.floor(pz) - R; z <= pz + R; z++) { double d = Math.hypot(x - px, z - pz); long k = Plan.key(x, 0, z); double[] c = near.get(k); if (c == null || d < c[0]) near.put(k, new double[]{d, i}); } }
        Set<Long> road = new HashSet<>(); Noise nz = new Noise(seed);
        for (Map.Entry<Long, double[]> e : near.entrySet()) {
            int x = Plan.kx(e.getKey()), z = Plan.kz(e.getKey()), i = (int) e.getValue()[1], lv = s[i]; double d = e.getValue()[0] + (width > 2 ? nz.at(x / 2.3, z / 2.3) * .55 : 0); int y = p.ground(x, z, lv); boolean w = p.water(x, z, y); int surf = y; if (w) while (p.kind(x, surf + 1, z) == Blocks.FLUID) surf++;
            if (e.getValue()[0] <= half + .1 && w && surf + 1 >= lv - 2) { int dk = Math.max(lv, surf + 1); p.set(x, dk, z, Style.full(trim)); road.add(e.getKey()); if (e.getValue()[0] > half - .9) p.set(x, dk + 1, z, fence + "_fence"); if (Math.floorMod(x + z, 5) == 0 && e.getValue()[0] > half - .9) for (int yy = dk - 1; yy > y; yy--) p.set(x, yy, z, fence + "_fence"); continue; }
            if (w || !p.natural(x, y, z)) continue;
            if (d <= half) { if (Math.abs(y - lv) <= 8) Terrain.setHeight(p, x, z, y, lv); else continue; p.clearAbove(x, z, lv, 6); p.set(x, lv, z, Style.mix(mix, x, lv, z)); road.add(e.getKey()); for (int yy = lv - 1; yy > lv - 3; yy--) if (p.kind(x, yy, z) == Blocks.EMPTY) p.set(x, yy, z, "dirt"); }
            else { int t = (int) Math.ceil(d - half); int to = y < lv - t ? lv - t : Math.min(y, lv + t); if (to != y && Math.abs(to - y) < 9) Terrain.setHeight(p, x, z, y, to); }
        }
        if (slabs) { String fam = Building.stairFamily(mix.split(",")[0], mix.contains("sand") ? "sandstone" : mix.contains("planks") ? "spruce" : "cobblestone"); for (Long k : road) { int x = Plan.kx(k), z = Plan.kz(k); double[] c = near.get(k); int lv = s[(int) c[1]]; if (!p.natural(x, lv, z) && p.kind(x, lv, z) != Blocks.SOLID || p.kind(x, lv + 1, z) != Blocks.EMPTY) continue; boolean up = false; for (Dir d : Dir.ALL) { double[] q = near.get(Plan.key(x + d.dx, 0, z + d.dz)); if (q != null && road.contains(Plan.key(x + d.dx, 0, z + d.dz)) && s[(int) q[1]] == lv + 1) up = true; } if (up) { p.set(x, lv + 1, z, fam + "_slab[type=bottom]"); if (p.id(x, lv, z).equals("dirt_path")) p.set(x, lv, z, "dirt"); } } }
        if (lamps) lamps(p, pts, s, half, st, seed, road);
        return road;
    }
    static void lamps(Plan p, List<double[]> pts, int[] s, double half, Style st, long seed, Set<Long> road) {
        int side = 1; for (int i = 6; i < pts.size() - 4; i += 12) { double[] a = pts.get(i - 2), b = pts.get(i + 2); double tx = b[0] - a[0], tz = b[1] - a[1], L = Math.max(1e-6, Math.hypot(tx, tz)); int x = (int) Math.round(pts.get(i)[0] - tz / L * (half + 1.4) * side), z = (int) Math.round(pts.get(i)[1] + tx / L * (half + 1.4) * side); side = -side;
            int g = p.ground(x, z, s[i]); if (Math.abs(g - s[i]) > 3 || p.water(x, z, g) || !p.natural(x, g, z) || road.contains(Plan.key(x, 0, z))) continue; Building.Opt o = new Building.Opt(Kind.LAMP, index(st), 1, seed); Placer.place(p, Building.generate(o), x, g, z, Dir.of(tz * side, -tx * side), false, null); }
    }
    static int index(Style s) { for (int i = 0; i < Style.ALL.length; i++) if (Style.ALL[i] == s) return i; return 0; }

    /** Carve a river from one point to another; water only ever steps down. */
    static void river(Plan p, List<int[]> line, double width, int depth, double curve, boolean plants, long seed) {
        int[] s0 = line.get(0), s1 = line.get(line.size() - 1); if (p.ground(s1[0], s1[2], s1[1]) > p.ground(s0[0], s0[2], s0[1])) { line = new ArrayList<>(line); java.util.Collections.reverse(line); } int y0 = line.get(0)[1];
        List<double[]> pts = through(p, line, curve, false, seed); int n = pts.size(); Noise nz = new Noise(seed); int[] lv = new int[n]; int run = Integer.MAX_VALUE, last = y0; double half = width / 2;
        for (int i = 0; i < n; i++) { double[] c = pts.get(i); int lo = Integer.MAX_VALUE; for (int k = -1; k <= 1; k++) for (int j = -1; j <= 1; j++) { int x = (int) Math.round(c[0] + k * half * .8), z = (int) Math.round(c[1] + j * half * .8); int g = p.ground(x, z, last); if (p.water(x, z, g)) while (p.kind(x, g + 1, z) == Blocks.FLUID) g++; lo = Math.min(lo, g); } last = lo; run = Math.min(run, lo); lv[i] = run; }
        int R = (int) Math.ceil(half * 1.4) + 6; Map<Long, double[]> near = new HashMap<>();
        for (int i = 0; i < n; i++) { double px = pts.get(i)[0], pz = pts.get(i)[1], wv = 1 + nz.at(i / 9.0, 3.3) * .35; for (int x = (int) Math.floor(px) - R; x <= px + R; x++) for (int z = (int) Math.floor(pz) - R; z <= pz + R; z++) { double d = Math.hypot(x - px, z - pz) / wv; long k = Plan.key(x, 0, z); double[] c = near.get(k); if (c == null || d < c[0]) near.put(k, new double[]{d, i}); } }
        for (int pass = 0; pass < 2; pass++) for (Map.Entry<Long, double[]> e : near.entrySet()) {
            int x = Plan.kx(e.getKey()), z = Plan.kz(e.getKey()); double d = e.getValue()[0]; int l = lv[(int) e.getValue()[1]]; boolean ch = d <= half; if (ch != (pass == 0)) continue; int g = p.ground(x, z, l); if (!p.natural(x, g, z)) continue;
            if (ch) { int bed = l - 1 - (int) Math.round((depth - 1) * Math.sqrt(Math.max(0, 1 - (d / half) * (d / half)))); if (p.water(x, z, g) && g <= bed) continue; Terrain.basin(p, x, z, g, bed, l); if (!plants) { if (!p.id(x, l + 1, z).equals("air")) p.set(x, l + 1, z, "air"); if (p.id(x, bed + 1, z).equals("seagrass")) p.set(x, bed + 1, z, "water"); } }
            else { double t = d - half; if (t > 6) continue; if (p.water(x, z, g)) { if (g < l && !p.id(x, l, z).equals("water")) Terrain.setHeight(p, x, z, g, l); continue; } int hi = l + (int) Math.round(t * 1.1 + nz.at(x / 5.0, z / 5.0)); int to = Math.max(l, Math.min(g, Math.max(l, hi))); if (Math.abs(to - g) > 30) continue; Terrain.setHeight(p, x, z, g, to); if (t < 1.6 && nz.at(x / 3.0, z / 3.0) > -.1) p.set(x, to, z, Style.mix("sand,gravel,coarse_dirt,sand", x / 2, 0, z / 2)); if (plants) Terrain.shore(p, x, to, z, nz, l); }
        }
    }
}
