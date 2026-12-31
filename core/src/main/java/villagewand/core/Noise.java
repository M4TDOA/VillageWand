package villagewand.core;

/** Improved Perlin noise with octaves, the same family vanilla terrain uses. */
public final class Noise {
    private final int[] p = new int[512];
    public Noise(long seed) {
        Rng r = new Rng(seed);
        int[] a = new int[256];
        for (int i = 0; i < 256; i++) a[i] = i;
        for (int i = 255; i > 0; i--) { int j = r.i(i + 1); int t = a[i]; a[i] = a[j]; a[j] = t; }
        for (int i = 0; i < 512; i++) p[i] = a[i & 255];
    }
    private static double fade(double t) { return t * t * t * (t * (t * 6 - 15) + 10); }
    private static double lerp(double t, double a, double b) { return a + t * (b - a); }
    private static double grad(int h, double x, double y) {
        switch (h & 7) {
            case 0: return x + y; case 1: return -x + y; case 2: return x - y; case 3: return -x - y;
            case 4: return x * 1.4; case 5: return -x * 1.4; case 6: return y * 1.4; default: return -y * 1.4;
        }
    }
    public double at(double x, double y) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        double xf = x - xi, yf = y - yi; xi &= 255; yi &= 255;
        double u = fade(xf), v = fade(yf);
        int a = p[xi] + yi, b = p[xi + 1] + yi;
        return lerp(v, lerp(u, grad(p[a], xf, yf), grad(p[b], xf - 1, yf)),
                lerp(u, grad(p[a + 1], xf, yf - 1), grad(p[b + 1], xf - 1, yf - 1)));
    }
    public double fbm(double x, double y, int oct) {
        double s = 0, amp = 1, n = 0;
        for (int i = 0; i < oct; i++) { s += at(x, y) * amp; n += amp; x = x * 2 + 17.3; y = y * 2 - 9.1; amp *= .5; }
        return s / n;
    }
}
