package villagewand.core;

/** Small deterministic random (SplitMix64), identical on client and server. */
public final class Rng {
    private long s;
    public Rng(long seed) { s = seed * 0x9E3779B97F4A7C15L ^ 0x5DEECE66DL; next(); }
    public long next() {
        long z = (s += 0x9E3779B97F4A7C15L);
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
    public int i(int n) { return n <= 1 ? 0 : (int) ((next() >>> 1) % n); }
    /** inclusive range */
    public int in(int a, int b) { return b <= a ? a : a + i(b - a + 1); }
    public double d() { return (next() >>> 11) * 0x1.0p-53; }
    public double d(double a, double b) { return a + (b - a) * d(); }
    public boolean chance(double p) { return d() < p; }
    @SafeVarargs public final <T> T pick(T... a) { return a[i(a.length)]; }
    public Rng fork(long salt) { return new Rng(next() ^ salt * 0xD6E8FEB86659FD93L); }
}
