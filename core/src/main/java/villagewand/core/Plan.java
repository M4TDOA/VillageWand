package villagewand.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A set of edits on top of a world; reads see the pending edits. */
public final class Plan implements WorldView {
    public final WorldView world;
    public final LinkedHashMap<Long, String> edits = new LinkedHashMap<>();
    public final List<int[]> villagers = new ArrayList<>();
    public String message = "";
    /** when set, every edit is also recorded here */
    public java.util.Set<Long> record;
    /** when set, remembers what was at each changed position before */
    public Map<Long, String> trace;
    /** positions this tool built earlier, which it may replace even if they hold a container */
    public java.util.Set<Long> owned = java.util.Collections.emptySet();
    /** how the edits appear: layer by layer, or spreading from a point */
    public int[] from;
    public Plan(WorldView w) { world = w; }

    public static long key(int x, int y, int z) { return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF); }
    public static int kx(long k) { return (int) (k >> 38); }
    public static int kz(long k) { return (int) (k << 26 >> 38); }
    public static int ky(long k) { return (int) (k << 52 >> 52); }

    @Override public String id(int x, int y, int z) {
        String s = edits.get(key(x, y, z));
        return s != null ? Blocks.id(s) : world.id(x, y, z);
    }
    @Override public int minY() { return world.minY(); }
    @Override public int maxY() { return world.maxY(); }
    public int kind(int x, int y, int z) { return Blocks.kind(id(x, y, z)); }
    public String planned(int x, int y, int z) { return edits.get(key(x, y, z)); }

    public void set(int x, int y, int z, String s) {
        if (y <= world.minY() || y >= world.maxY()) return;
        long k = key(x, y, z);
        if (!edits.containsKey(k) && Blocks.kind(world.id(x, y, z)) == Blocks.PROTECTED && !(owned.contains(k) && !world.id(x, y, z).equals("bedrock"))) return;
        if (trace != null) trace.putIfAbsent(k, id(x, y, z)); edits.put(k, s); if (record != null && !s.equals(Blocks.AIR)) record.add(k);
    }
    public void setIfFree(int x, int y, int z, String s) {
        int k = kind(x, y, z);
        if (k == Blocks.EMPTY || k == Blocks.PLANT) set(x, y, z, s);
    }

    /** Y of the highest ground block in the column, searching from around y. Skips trees and plants. */
    public int ground(int x, int z, int y) {
        int top = Math.min(maxY() - 1, y + 40), c = top;
        // climb out of the ground if we start inside it
        while (c < maxY() - 1 && hard(x, c, z)) c++;
        while (c > minY() && !hard(x, c, z)) c--;
        return c;
    }
    /** Like ground, but looks through roofs and other buildings to the land below. */
    public int land(int x, int z, int y) { int g = ground(x, z, y), c = g; while (c > g - 48 && c > minY() + 2 && !(natural(x, c, z) && natural(x, c - 1, z) && natural(x, c - 2, z))) c--; return natural(x, c, z) ? c : g; }
    private boolean hard(int x, int y, int z) {
        int k = kind(x, y, z);
        return k == Blocks.NATURAL || k == Blocks.SOLID || k == Blocks.PROTECTED;
    }
    public boolean natural(int x, int y, int z) { return kind(x, y, z) == Blocks.NATURAL; }
    public boolean water(int x, int z, int groundY) { return kind(x, groundY + 1, z) == Blocks.FLUID; }

    /** Remove plants and trees above a column. */
    public void clearAbove(int x, int z, int groundY, int height) {
        for (int y = groundY + 1; y <= groundY + height; y++) {
            int k = kind(x, y, z);
            if (k == Blocks.PLANT || k == Blocks.TREE) set(x, y, z, Blocks.AIR);
        }
    }

    /** Give sand and gravel something to rest on. */
    public void settle() {
        for (Map.Entry<Long, String> e : new ArrayList<>(edits.entrySet())) {
            String id = Blocks.id(e.getValue()); boolean red = id.equals("red_sand"); if (!red && !id.equals("sand") && !id.equals("gravel")) continue;
            int x = kx(e.getKey()), y = ky(e.getKey()) - 1, z = kz(e.getKey()), k = kind(x, y, z);
            if (k == Blocks.EMPTY || k == Blocks.FLUID || k == Blocks.PLANT) set(x, y, z, red ? "red_sandstone" : id.equals("sand") ? "sandstone" : "stone");
        }
    }

    /** Edits ordered so that supports exist before what hangs on them. */
    public List<Map.Entry<Long, String>> ordered() {
        List<Map.Entry<Long, String>> a = new ArrayList<>(edits.size()), b = new ArrayList<>();
        for (Map.Entry<Long, String> e : edits.entrySet()) (Blocks.attached(e.getValue()) ? b : a).add(e);
        a.sort((p, q) -> Integer.compare(ky(p.getKey()), ky(q.getKey())));
        b.sort((p, q) -> Integer.compare(ky(p.getKey()), ky(q.getKey())));
        a.addAll(b);
        return a;
    }
}
