package villagewand.core;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** A generated structure in local space: the front looks north (-z), y=0 is the ground floor. */
public final class Blueprint {
    public final LinkedHashMap<Long, String> blocks = new LinkedHashMap<>();
    /** cells that need a foundation */
    public final Set<Long> foot = new LinkedHashSet<>();
    public String baseMix = "cobblestone", stairFamily = "cobblestone";
    public int doorX, doorZ, raise;
    /** the door itself, before porches move the entrance forward */
    public int innerZ;
    public boolean stilts, hasDoor = true, soft;
    public String stiltPost = "oak_log";
    public int beds;

    public void set(int x, int y, int z, String s) { blocks.put(Plan.key(x, y, z), s); }
    public void setIfEmpty(int x, int y, int z, String s) { String c = get(x, y, z); if (c == null || c.equals("air")) set(x, y, z, s); }
    public void setIfNone(int x, int y, int z, String s) { blocks.putIfAbsent(Plan.key(x, y, z), s); }
    public String get(int x, int y, int z) { return blocks.get(Plan.key(x, y, z)); }
    public boolean free(int x, int y, int z) { String c = get(x, y, z); return c == null || c.equals("air"); }
    public void foot(int x, int z) { foot.add(Plan.key(x, 0, z)); }
    public boolean isFoot(int x, int z) { return foot.contains(Plan.key(x, 0, z)); }

    /** minX, minZ, maxX, maxZ, maxY */
    public int[] bounds(boolean footOnly) {
        int[] b = {999, 999, -999, -999, 0};
        for (Long k : footOnly ? foot : blocks.keySet()) {
            int x = Plan.kx(k), z = Plan.kz(k);
            b[0] = Math.min(b[0], x); b[1] = Math.min(b[1], z); b[2] = Math.max(b[2], x); b[3] = Math.max(b[3], z);
        }
        for (Map.Entry<Long, String> e : blocks.entrySet()) if (!e.getValue().equals("air")) b[4] = Math.max(b[4], Plan.ky(e.getKey()));
        return b;
    }
    public long hash() {
        long h = 1;
        for (Map.Entry<Long, String> e : blocks.entrySet()) { long k = e.getKey() * 31 + e.getValue().hashCode(); k *= 0x9E3779B97F4A7C15L; h += k ^ (k >>> 29); }
        return h;
    }
}
