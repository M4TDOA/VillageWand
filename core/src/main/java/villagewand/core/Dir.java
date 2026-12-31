package villagewand.core;

/** Horizontal directions in clockwise order. */
public enum Dir {
    NORTH(0, -1), EAST(1, 0), SOUTH(0, 1), WEST(-1, 0);
    public final int dx, dz;
    Dir(int x, int z) { dx = x; dz = z; }
    public static final Dir[] ALL = values();
    public Dir turn(int n) { return ALL[(ordinal() + n) & 3]; }
    public Dir opposite() { return turn(2); }
    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
    public static Dir of(double dx, double dz) {
        return Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? EAST : WEST) : (dz > 0 ? SOUTH : NORTH);
    }
}
