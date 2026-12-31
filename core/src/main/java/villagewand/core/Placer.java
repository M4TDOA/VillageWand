package villagewand.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Puts a blueprint in the world: orientation, foundations, steps and terrain blending. */
public final class Placer {
    private Placer() {}
    private static final Noise WOBBLE = new Noise(77);
    /** local offset from the anchor -> world offset for a front that looks towards f */
    static int rx(int x, int z, Dir f) { switch (f) { case EAST: return -z; case SOUTH: return -x; case WEST: return z; default: return x; } }
    static int rz(int x, int z, Dir f) { switch (f) { case EAST: return x; case SOUTH: return -z; case WEST: return -x; default: return z; } }

    /** World columns covered by the footprint; the anchor is the cell in front of the door. */
    public static List<int[]> cells(Blueprint b, int ax, int az, Dir f) {
        int ox = b.hasDoor ? b.doorX : 0, oz = b.hasDoor ? b.doorZ - 1 : 0; List<int[]> l = new ArrayList<>();
        for (Long k : b.foot) { int x = Plan.kx(k) - ox, z = Plan.kz(k) - oz; l.add(new int[]{ax + rx(x, z, f), az + rz(x, z, f)}); }
        return l;
    }

    public static int place(Plan p, Blueprint b, int ax, int ay, int az, Dir f, boolean blend, Set<Long> locked) { return place(p, b, ax, ay, az, f, blend, locked, Integer.MIN_VALUE); }

    /** fixedY: height of the ground floor, or MIN_VALUE to follow the ground. With a fixed height, the anchor is the blueprint's origin. */
    static int place(Plan p, Blueprint b, int ax, int ay, int az, Dir f, boolean blend, Set<Long> locked, int fixedY) {
        boolean fixed = fixedY != Integer.MIN_VALUE; int ox = b.hasDoor && !fixed ? b.doorX : 0, oz = b.hasDoor && !fixed ? b.doorZ - 1 : 0, rot = f.ordinal(), dx = fixed ? b.doorX : 0, dz = fixed ? b.doorZ - 1 : 0;
        List<int[]> cells = new ArrayList<>(); for (Long k : b.foot) { int x = Plan.kx(k) - ox, z = Plan.kz(k) - oz; cells.add(new int[]{ax + rx(x, z, f), az + rz(x, z, f)}); } Set<Long> foot = new HashSet<>(); List<Integer> hs = new ArrayList<>(); int water = Integer.MIN_VALUE;
        for (int[] c : cells) { foot.add(Plan.key(c[0], 0, c[1])); int g = p.ground(c[0], c[1], ay); hs.add(g); int w = g; while (w < g + 30 && p.kind(c[0], w + 1, c[1]) == Blocks.FLUID) w++; if (w > g) water = Math.max(water, w); }
        if (hs.isEmpty()) return ay; Collections.sort(hs);
        int q = hs.get((int) ((hs.size() - 1) * .55)); if (water > q) q = water; if (fixed) q = fixedY - b.raise; int fy = q + b.raise;
        int minX = 1 << 30, minZ = 1 << 30, maxX = -(1 << 30), maxZ = -(1 << 30); for (int[] c : cells) { minX = Math.min(minX, c[0]); maxX = Math.max(maxX, c[0]); minZ = Math.min(minZ, c[1]); maxZ = Math.max(maxZ, c[1]); }
        // blend the ground around the building
        if (blend) { int M = 5; for (int x = minX - M; x <= maxX + M; x++) for (int z = minZ - M; z <= maxZ + M; z++) {
            if (foot.contains(Plan.key(x, 0, z)) || locked != null && locked.contains(Plan.key(x, 0, z))) continue; double d = 99;
            for (int i = -M; i <= M; i++) for (int j = -M; j <= M; j++) if (foot.contains(Plan.key(x + i, 0, z + j))) d = Math.min(d, Math.sqrt(i * i + j * j)); if (d > M + .5) continue;
            int g = p.ground(x, z, ay), t = (int) Math.floor(d - .5); if (d >= 2) t = Math.max(1, (int) Math.floor(d - .5 + WOBBLE.fbm(x / 7.0, z / 7.0, 2) * 3)); if (p.water(x, z, g) || !p.natural(x, g, z)) continue; int lo = q - t, hi = q + t; int to = g < lo ? lo : Math.min(g, hi); if (Math.abs(to - g) > 12) continue; Terrain.setHeight(p, x, z, g, to);
        } }
        int[] bb = b.bounds(false);
        // clear the volume
        for (int[] c : cells) for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            int x = c[0] + i, z = c[1] + j; boolean in = foot.contains(Plan.key(x, 0, z)); if ((i != 0 || j != 0) && in) continue; if (!in && locked != null && locked.contains(Plan.key(x, 0, z))) continue;
            for (int y = in ? fy + 1 : fy + 2; y <= fy + bb[4] + 1; y++) { int k = p.kind(x, y, z); if (k == Blocks.PLANT || k == Blocks.TREE || k == Blocks.NATURAL && in) p.set(x, y, z, Blocks.AIR); }
        }
        // foundation
        if (fixed) p.record = new HashSet<>();
        for (int[] c : cells) {
            int g = Math.min(fixed ? p.land(c[0], c[1], ay) : p.ground(c[0], c[1], ay), fy); boolean post = !b.stilts || Math.floorMod(c[0] - minX, 3) == 0 && Math.floorMod(c[1] - minZ, 3) == 0 || c[0] == maxX && c[1] == maxZ;
            for (int y = fy - 1; y >= g && y > fy - 24; y--) { int k = p.kind(c[0], y, c[1]); if (k == Blocks.NATURAL && y <= g) break; if (post) p.set(c[0], y, c[1], b.stilts ? Building.log(b.stiltPost, "y") : Style.mix(b.baseMix, c[0], y, c[1])); else if (k == Blocks.PLANT || k == Blocks.TREE) p.set(c[0], y, c[1], Blocks.AIR); }
        }
        for (Map.Entry<Long, String> e : b.blocks.entrySet()) {
            int x = Plan.kx(e.getKey()) - ox, y = Plan.ky(e.getKey()), z = Plan.kz(e.getKey()) - oz, wx = ax + rx(x, z, f), wz = az + rz(x, z, f); String s = e.getValue();
            if (s.startsWith("#plant2:")) { int g = p.ground(wx, wz, fy + 3); if (p.id(wx, g, wz).endsWith("_fence") && Math.abs(g - q) < 5) p.setIfFree(wx, g + 1, wz, s.substring(8)); continue; }
            if (s.startsWith("#plant:")) {
                if (locked != null && locked.contains(Plan.key(wx, 0, wz))) continue; s = Blocks.rotate(s.substring(7), rot); int g = p.ground(wx, wz, fy); if (Math.abs(g - q) > 3 || !p.natural(wx, g, wz)) continue; String gid = p.id(wx, g, wz);
                if (Blocks.kind(s) == Blocks.PLANT) { boolean dirt = gid.equals("grass_block") || gid.equals("dirt") || gid.equals("podzol") || gid.equals("moss_block") || gid.equals("mud") || gid.equals("coarse_dirt"); boolean sand = gid.contains("sand"); String id = Blocks.id(s);
                    if (id.equals("cactus") ? !sand || crowded(p, wx, g + 1, wz) : id.equals("dead_bush") ? !(sand || dirt) : id.startsWith("crimson") || id.startsWith("warped") ? !dirt : !dirt) continue; }
                if (tall(s)) { if (p.kind(wx, g + 2, wz) != Blocks.EMPTY) continue; p.set(wx, g + 1, wz, s + "[half=lower]"); p.set(wx, g + 2, wz, s + "[half=upper]"); } else p.setIfFree(wx, g + 1, wz, s); continue;
            }
            if (s.equals("air") && y < 0) continue; s = Blocks.rotate(s, rot);
            if (tall(s) && s.indexOf('[') < 0) { p.set(wx, fy + y, wz, s + "[half=lower]"); p.set(wx, fy + y + 1, wz, s + "[half=upper]"); continue; }
            p.set(wx, fy + y, wz, s);
        }
        if (b.hasDoor) { // steps down to the ground
            int w = 1; for (int i = 0; i < 9; i++) { int lz = -i + dz, yy = fy - i; boolean done = false; for (int k = -w; k <= w; k++) { int wx = ax + rx(k + dx, lz, f), wz = az + rz(k + dx, lz, f); if (foot.contains(Plan.key(wx, 0, wz))) continue; int g = p.ground(wx, wz, fy); int kd = p.kind(wx, g, wz);
                    if (g >= yy) { if (k == 0) { done = true; for (int y = yy + 1; y <= g && y < yy + 4; y++) if (kd == Blocks.NATURAL) p.set(wx, y, wz, Blocks.AIR); } continue; }
                    p.set(wx, yy, wz, b.stairFamily + "_stairs[facing=" + f.opposite().id() + "]"); for (int y = yy - 1; y > g && y > yy - 12; y--) p.set(wx, y, wz, Style.mix(b.baseMix, wx, y, wz)); for (int y = yy + 1; y < yy + 3; y++) if (p.kind(wx, y, wz) == Blocks.PLANT) p.set(wx, y, wz, Blocks.AIR); }
                if (done) break; }
        }
        if (b.beds > 0) p.villagers.add(new int[]{ax + rx(0, 2, f), fy + 1, az + rz(0, 2, f), b.beds});
        return fy;
    }
    static boolean tall(String s) { String i = Blocks.id(s); return i.equals("lilac") || i.equals("rose_bush") || i.equals("peony") || i.equals("sunflower"); }
    private static boolean crowded(Plan p, int x, int y, int z) { for (Dir d : Dir.ALL) { int k = p.kind(x + d.dx, y, z + d.dz); if (k != Blocks.EMPTY && k != Blocks.PLANT) return true; } return false; }
}
