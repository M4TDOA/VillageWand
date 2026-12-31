package villagewand.core;

import java.util.ArrayList;
import java.util.List;

/** Grammar based building generator: footprint wings, storeys, wall patterns, height-field roofs, details, furniture. */
public final class Building {
    static final int H = 4;
    /** interior masks cover OFF blocks to each side of the origin */
    static final int OFF = 80, SPAN = 2 * OFF;
    static final int GABLE = 0, HIP = 1, GAMBREL = 2, SALTBOX = 3, SHED = 4, FLAT = 5, PAGODA = 6, SPIRE = 7;
    public static final String[] ROOFS = {"Auto", "Gable", "Hip", "Gambrel", "Saltbox", "Shed", "Flat", "Pagoda", "Spire"};
    /** Names of the detail levels. */
    public static final String[] DETAILS = {"Simple", "Light", "Normal", "Rich", "Lavish"};
    public static final String[] SIZES = {"Tiny", "Small", "Medium", "Large", "Huge"};

    /** Options that come from the menu. */
    public static final class Opt {
        public Kind kind = Kind.HOUSE; public int style = 0, size = 2, roof = 0, floors = 0; public long seed = 1;
        public boolean interior = true, garden = true;
        /** 0 simple to 4 lavish, 2 is normal */
        public int detail = 2;
        /** chosen materials by Part, null for none */
        public int[] parts;
        /** grid building: rectangles {x0, z0, x1, z1, floors} to merge into one building */
        public List<int[]> cells;
        public Opt() {}
        public Opt(Kind k, int style, int size, long seed) { kind = k; this.style = style; this.size = size; this.seed = seed; }
    }

    private static final class Wing {
        int x0, z0, x1, z1, floors, roof; boolean axisX; int[] prof, prof2; int o; int yb; boolean dormer;
        boolean has(int x, int z) { return x >= x0 && x <= x1 && z >= z0 && z <= z1; }
        int w() { return x1 - x0 + 1; } int d() { return z1 - z0 + 1; }
    }

    private final Opt o; private final Style st; private final Rng r;
    private final Blueprint b = new Blueprint();
    private final List<Wing> wings = new ArrayList<>();
    private String base, wall, infill, post, post2, floor, roof, trim, fence, door, pane, chimney, flower;
    /** 1 when the frame stands one block in front of the walls */
    private int fo; private int doorX0, doorZ0; private String frameWood;
    private int patLow, patHigh, jetty, maxF, winW, winH, winGap, winStyle;
    private boolean shutters, sills;
    private final int doorTop = 2;

    private Building(Opt o) {
        this.o = o; st = Style.ALL[Math.floorMod(o.style, Style.ALL.length)].with(o.parts);
        r = new Rng(o.seed * 31 + o.kind.ordinal() * 7919L + o.size * 104729L + st.name.hashCode());
    }
    public static Blueprint generate(Opt o) { return new Building(o).run(); }
    /** Asks early, with only walls and door in place, whether the building is worth finishing; returns null if not. */
    static Blueprint generate(Opt o, java.util.function.Predicate<Blueprint> fits) { Building b = new Building(o); b.fits = fits; return b.run(); }
    private java.util.function.Predicate<Blueprint> fits;

    private Blueprint run() {
        // draw several palettes and keep the one whose parts stand apart from each other
        double bestScore = -1e9; for (int i = 0; i < 7; i++) {
            String a = r.pick(st.base), w = r.pick(st.wall), n = r.pick(st.infill), p = r.pick(st.post), f = r.pick(st.roof), t = r.pick(st.trim); double sc = palette(a, w, n, p, f, t) + r.d() * 26;
            if (sc > bestScore) { bestScore = sc; base = a; wall = w; infill = n; post = p; roof = f; trim = t; }
        }
        post2 = post; floor = r.pick(st.floor); fence = r.pick(st.fence); door = r.pick(st.door);
        pane = r.pick(st.pane); chimney = r.pick(st.chimney); flower = r.pick(st.flowers.split(","));
        patLow = Style.weighted(r, st.walls); patHigh = r.chance(.55) ? patLow : Style.weighted(r, st.walls);
        winW = r.chance(.25) ? 2 : 1; winH = r.chance(.6) ? 2 : 1; winGap = r.in(1, 3); winStyle = r.i(4);
        shutters = r.d() < new double[]{0, .2, .45, .75, .9}[det()]; sills = r.d() < new double[]{0, .2, .45, .8, 1}[det()];
        b.baseMix = base; b.raise = st.raise > 0 ? st.raise : r.chance(.35) ? 1 : 0;
        b.stilts = st.raise >= 1 && (st.name.equals("Swamp") || st.name.equals("Jungle"));
        b.stiltPost = post;
        String bf = Style.mix(base, 0, 0, 0);
        b.stairFamily = stairFamily(bf, trim);
        switch (o.kind) {
            case WELL: Props.well(b, st, r, base, post, roof, fence, o.size); return b;
            case FOUNTAIN: Props.fountain(b, st, r, base, trim, o.size); return b;
            case FARM: Props.farm(b, st, r, post, fence, o.size); return b;
            case STALL: Props.stall(b, st, r, post, trim, fence, o.size); return b;
            case LAMP: Props.lamp(b, st, r, base, fence, post); return b;
            case GARDEN: Props.garden(b, st, r, base, fence, trim, o.size); return b;
            case WATCHTOWER: Props.watchtower(b, st, r, base, wall, post, roof, trim, fence, o.size); return b;
            case GATE: Props.gate(b, st, r, base, wall, post, trim, fence, roof, o.size); return b;
            default:
        }
        fo = o.detail >= 1 && !st.name.equals("Modern") && (o.detail >= 2 || r.chance(.5)) ? 1 : 0;
        frameWood = post.endsWith("_log") || post.endsWith("_stem") && !post.startsWith("mushroom") ? post.replace("stripped_", "").replace("_log", "").replace("_stem", "") : trim;
        layout();
        walls();
        List<int[]> roofCells = roofs();
        gableFill(roofCells);
        openings();
        doorX0 = b.doorX; doorZ0 = b.doorZ; b.innerZ = b.doorZ;
        if (fits != null && !fits.test(b)) return null;
        if (fo > 0) relief();
        if (o.kind != Kind.CHURCH && !st.name.equals("Modern") && o.kind != Kind.BARN && o.kind != Kind.STABLE && o.kind != Kind.WAREHOUSE) chimneys();
        if (o.detail > 0 || o.kind.group == 1) porch();
        if (fo > 0 && b.doorZ == doorZ0) b.doorZ -= 1;
        if (o.interior) Interior.furnish(b, st, r, o.kind, o.size, mask0(), maxF, floor, post, trim, fence, st.colors, det());
        climb();
        special();
        if (o.detail > 2) lavish();
        if (o.detail > 0 && !st.name.equals("Modern")) weather();
        if (o.garden) garden();
        return b;
    }

    private static double light(String id) { int c = Raster.color(id, 0, 0); return (c >> 16 & 255) * .3 + (c >> 8 & 255) * .59 + (c & 255) * .11; }
    private static double apart(double a, double b, double want) { return -Math.max(0, want - Math.abs(a - b)); }
    /** Higher when frame, walls, roof and trim read as separate parts. */
    private static double palette(String base, String wall, String infill, String post, String roof, String trim) {
        double w = light(Style.mix(wall, 0, 0, 0)), n = light(Style.mix(infill, 0, 0, 0)), p = light(post), f = light(Style.full(roof)), t = light(Style.full(trim)), b = light(Style.mix(base, 0, 0, 0));
        return apart(n, p, 60) + apart(w, p, 45) * .8 + apart(f, n, 45) + apart(f, t, 28) + apart(b, w, 18) * .5 - Math.max(0, Math.abs(p - t) - 70) * .3;
    }

    static String stairFamily(String full, String fallback) {
        switch (full) {
            case "cobblestone": case "mossy_cobblestone": case "sandstone": case "smooth_sandstone": case "granite": case "andesite": case "diorite":
            case "polished_andesite": case "polished_diorite": case "blackstone": case "smooth_quartz": case "cobbled_deepslate": return full;
            case "stone_bricks": case "mossy_stone_bricks": case "bricks": case "deepslate_bricks": case "mud_bricks": case "nether_bricks":
            case "polished_blackstone_bricks": case "tuff_bricks": return full.substring(0, full.length() - 1);
            default: return fallback;
        }
    }

    // ---------------------------------------------------------------- layout
    private static final int[][] W = {{5, 6}, {7, 8}, {9, 11}, {12, 15}, {16, 21}}, D = {{5, 5}, {6, 7}, {7, 9}, {9, 11}, {11, 14}};

    private Wing wing(int x0, int z0, int w, int d, int floors, int roofShape) {
        Wing g = new Wing(); g.x0 = x0; g.z0 = z0; g.x1 = x0 + w - 1; g.z1 = z0 + d - 1; g.floors = Math.max(1, floors); g.roof = roofShape;
        g.axisX = w >= d; wings.add(g); return g;
    }
    private int roofShape() { return o.roof > 0 ? o.roof - 1 : Style.weighted(r, st.roofs); }

    /** Joined pieces: one wing for each rectangle, with roofs that run into each other. */
    private void joined() {
        int shape = roofShape(); long h = o.seed * 0x9E3779B97F4A7C15L; List<int[]> cs = o.cells; int big = 0;
        for (int i = 0; i < cs.size(); i++) if (area(cs.get(i)) * (cs.get(i)[4] + 3) > area(cs.get(big)) * (cs.get(big)[4] + 3)) big = i;
        List<int[]> order = new ArrayList<>(cs); order.add(0, order.remove(big));
        for (int[] c : order) {
            int up = 0; for (int[] d : cs) if (d != c && touch(c, d)) up = Math.max(up, d[4]);
            int w = c[2] - c[0] + 1, d = c[3] - c[1] + 1, rs = shape; boolean tower = w == d && w <= 9 && c[4] > up && c[4] > 1 && cs.size() > 1; long q = (h ^ c[0] * 7349L ^ c[1] * 9151L) >>> 7;
            if (o.roof == 0 && tower && shape != FLAT) rs = new int[]{SPIRE, HIP, shape == PAGODA ? PAGODA : SPIRE, shape}[(int) (q & 3)];
            if (rs == SHED && cs.size() > 1) rs = GABLE; if (rs == SPIRE && Math.min(w, d) > 9 && o.roof == 0) rs = GABLE;
            Wing g = wing(c[0], c[1], w, d, c[4], rs); if (w == d) g.axisX = (q & 4) != 0;
            // run the ridge into the longest neighbour of the same height so the roofs meet in a valley
            if (rs == GABLE || rs == GAMBREL || rs == SALTBOX || rs == HIP || rs == PAGODA) {
                int[] best = null; for (int[] n : cs) if (n != c && n[4] == c[4] && touch(c, n) && area(n) >= area(c) && (area(n) > area(c) || cs.indexOf(n) < cs.indexOf(c)) && (best == null || area(n) > area(best))) best = n;
                if (best != null) {
                    if (best[0] > c[2]) { g.x1 = best[0] + (best[2] - best[0]) / 2; g.axisX = true; } else if (best[2] < c[0]) { g.x0 = best[2] - (best[2] - best[0]) / 2; g.axisX = true; }
                    else if (best[1] > c[3]) { g.z1 = best[1] + (best[3] - best[1]) / 2; g.axisX = false; } else { g.z0 = best[3] - (best[3] - best[1]) / 2; g.axisX = false; }
                    // the overlap must stay inside the neighbour
                    if (g.axisX ? g.z0 < best[1] || g.z1 > best[3] : g.x0 < best[0] || g.x1 > best[2]) { g.x0 = c[0]; g.z0 = c[1]; g.x1 = c[2]; g.z1 = c[3]; }
                }
            }
        }
        for (Wing g : wings) { maxF = Math.max(maxF, g.floors); for (int x = g.x0; x <= g.x1; x++) for (int z = g.z0; z <= g.z1; z++) b.foot(x, z); }
        b.raise = Math.min(b.raise, 1);
    }
    private static int area(int[] c) { return (c[2] - c[0] + 1) * (c[3] - c[1] + 1); }
    private static boolean touch(int[] a, int[] b) { return a[0] <= b[2] + 1 && b[0] <= a[2] + 1 && a[1] <= b[3] + 1 && b[1] <= a[3] + 1 && !((a[0] == b[2] + 1 || b[0] == a[2] + 1) && (a[1] == b[3] + 1 || b[1] == a[3] + 1)); }

    private void layout() {
        if (o.cells != null) { joined(); return; }
        int s = Math.max(0, Math.min(4, o.size));
        int w = r.in(W[s][0], W[s][1]), d = r.in(D[s][0], D[s][1]);
        int f = s == 0 ? 1 : s == 1 ? r.in(1, 2) : s == 2 ? r.in(1, 2) : r.in(2, 3);
        int main = roofShape();
        switch (o.kind) {
            case COTTAGE: f = 1; break;
            case TOWNHOUSE: w = Math.max(5, w * 2 / 3); f = r.in(2, 2 + Math.min(2, s / 2 + 1)); break;
            case LONGHOUSE: w = w * 3 / 2; d = Math.max(5, d - 1); f = 1; if (o.roof == 0) main = r.chance(.7) ? GABLE : main; break;
            case MANOR: w = w + 3; f = Math.max(2, f); break;
            case TOWERHOUSE: w = d = 5 + s * 2 / 2 + (s > 2 ? 1 : 0); f = 3 + r.i(2) + s / 3; if (o.roof == 0) main = r.pick(HIP, SPIRE, SPIRE, FLAT); break;
            case BARN: w = Math.max(9, w); d = Math.max(9, d + 3); f = 2; if (o.roof == 0) main = r.chance(.7) ? GAMBREL : GABLE; patLow = patHigh = r.pick(0, 5); break;
            case STABLE: w = Math.max(9, w * 5 / 4); d = Math.max(6, d - 1); f = 1; break;
            case WAREHOUSE: w = Math.max(9, w); d = Math.max(9, d + 2); f = Math.min(2, Math.max(1, f)); break;
            case WINDMILL: w = d = 7 + 2 * (s / 2); f = 3 + s / 2; main = o.roof > 0 ? main : r.pick(HIP, SPIRE); break;
            case CHURCH: w = 7 + 2 * s; d = 11 + 3 * s; f = 2; if (o.roof == 0) main = GABLE; break;
            case TOWNHALL: w = Math.max(11, w + 2); d = Math.max(8, d); f = Math.max(2, f); break;
            default: if (o.kind.group == 1 && f == 1 && s > 0 && r.chance(.6)) f = 2;
        }
        if (main == SPIRE && Math.min(w, d) > 7 && o.roof == 0) main = st.roofs[PAGODA] > 2 ? PAGODA : r.chance(.75) ? GABLE : HIP;
        if (o.kind == Kind.TOWNHOUSE) { f = Math.min(f, 2 + (s > 2 ? 1 : 0)); w = Math.max(6, w); }
        if (o.kind == Kind.TOWERHOUSE && o.roof == 0 && main == FLAT && !st.name.matches("Desert|Castle|Modern|Mediterranean|Savanna")) main = HIP;
        if (o.floors > 0 && o.kind != Kind.CHURCH && o.kind != Kind.BARN) f = o.floors;
        if (w > 5 && w % 2 == 0 && r.chance(.5)) w++;
        Wing m = wing(0, 0, w, d, f, main);
        if (o.kind == Kind.CHURCH || o.kind == Kind.BARN) m.axisX = false;
        else if (o.kind == Kind.TOWNHOUSE && r.chance(.7)) m.axisX = false;
        else if (r.chance(.2)) m.axisX = !m.axisX;
        if (Math.min(w, d) > 13 && !(main == FLAT || main == SHED)) m.axisX = w >= d;

        boolean addWings = o.kind == Kind.MANOR || o.kind == Kind.TOWNHALL || (o.kind.group < 2 && o.kind != Kind.TOWNHOUSE && o.kind != Kind.TOWERHOUSE && o.kind != Kind.LONGHOUSE && s > 0);
        if (addWings) {
            int n = o.kind == Kind.MANOR ? r.in(1, 3) : r.chance(.25) ? 0 : r.in(1, 1 + s / 3);
            for (int i = 0; i < n; i++) {
                int t = r.i(5), wr = r.chance(.75) ? (main == SPIRE ? GABLE : main) : roofShape(), wf = r.chance(.5) ? f : Math.max(1, f - 1);
                if (o.roof > 0) wr = main;
                if (t == 0 && w >= 9) { // front cross wing
                    int ww = r.in(4, Math.max(4, w / 2 - 1)) | 1, off = r.chance(.5) ? 0 : w - ww; int out = r.in(2, 3 + s / 2);
                    wing(off, -out, ww, d + out - (r.chance(.5) ? 0 : 2), wf, wr).axisX = false;
                } else if (t == 1) { // back wing
                    int ww = Math.min(w, r.in(5, Math.max(5, w * 2 / 3))) | 1; if (ww > w) ww = w; int off = r.i(w - ww + 1);
                    wing(off, 2, ww, d + r.in(2, 3 + s), wf, wr).axisX = false;
                } else if (t == 2) { // lean-to on the side
                    int ww = r.in(3, 4 + s / 2), dd = Math.max(5, d - r.in(1, 3)); boolean left = r.chance(.5);
                    wing(left ? -ww : w - 2, r.i(d - dd + 1), ww + 2, dd, 1, r.pick(wr, main)).axisX = r.chance(.6);
                } else if (t == 3 && s > 1 && o.kind != Kind.COTTAGE && o.kind != Kind.LONGHOUSE) { // corner tower
                    int q = 5 + (s > 3 ? 2 : 0); boolean left = r.chance(.5), back = r.chance(.4);
                    wing(left ? -2 : w - q + 2, back ? d - 3 : -2, q, q, f + 1, st.name.equals("Modern") || main == FLAT ? FLAT : r.pick(SPIRE, HIP, main == PAGODA ? PAGODA : SPIRE));
                } else { // symmetrical wings
                    int ww = r.in(3, 5), dd = Math.max(5, d - 2);
                    wing(-ww, 1, ww + 2, dd, wf, wr).axisX = r.chance(.5); wing(w - 2, 1, ww + 2, dd, wf, wr).axisX = wings.get(wings.size() - 1).axisX;
                }
            }
        }
        if (o.kind == Kind.CHURCH) {
            int q = 5, x = (w - q) / 2;
            wing(x, -2, q, q, 4 + s / 2, o.roof > 0 ? main : st.name.equals("Desert") ? FLAT : st.name.equals("Japanese") ? PAGODA : SPIRE);
            if (s > 1) { int t = 4; Wing g = wing(-t + 1, d - 8, w + 2 * t - 2, 5, 2, main); g.axisX = true; }
            winW = 1; winH = 3;
        }
        if (o.kind == Kind.TOWNHALL) { int q = 5 + 2 * (s / 3); wing((w - q) / 2, -2, q, q + 1, f + 1, main == FLAT ? FLAT : r.pick(SPIRE, HIP, GABLE)).axisX = false; }
        maxF = 0; for (Wing g : wings) maxF = Math.max(maxF, g.floors);
        jetty = (patLow == 2 || patHigh == 2 || r.chance(.12)) && f > 1 && wings.size() == 1 && o.kind != Kind.WINDMILL && o.kind != Kind.BARN && r.chance(.7) ? 1 : 0;
        for (Wing g : wings) {
            for (int x = g.x0; x <= g.x1; x++) for (int z = g.z0; z <= g.z1; z++) b.foot(x, z);
        }
    }

    /** while the roof is made, wings already reach over the overhanging upper floors */
    private boolean shifted;
    private boolean in(int x, int z, int level) {
        for (Wing g : wings) if (g.floors > level && !g.dormer) {
            int z0 = g.z0 + (shifted ? 1 : 0) - (jetty > 0 && level > 0 ? 1 : 0);
            if (x >= g.x0 && x <= g.x1 && z >= z0 && z <= g.z1) return true;
        }
        return false;
    }
    private int top(int x, int z) { int t = 0; for (int l = 0; l < maxF; l++) if (in(x, z, l)) t = (l + 1) * H; return t; }
    private boolean edge(int x, int z, int l) {
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if (!in(x + i, z + j, l)) return true;
        return false;
    }
    private boolean corner(int x, int z, int l) {
        boolean n = !in(x, z - 1, l), s = !in(x, z + 1, l), e = !in(x + 1, z, l), w = !in(x - 1, z, l);
        if ((n || s) && (e || w)) return true;
        return !n && !s && !e && !w;
    }
    private Dir out(int x, int z, int l) {
        Dir d = null;
        for (Dir q : Dir.ALL) if (!in(x + q.dx, z + q.dz, l)) { if (d != null) return null; d = q; }
        return d;
    }
    private boolean[][][] mask0() { // [x+OFF][z+OFF][level]
        boolean[][][] m = new boolean[SPAN][][]; int[] e = ext(); boolean[] none = new boolean[maxF]; boolean[][] empty = new boolean[SPAN][]; java.util.Arrays.fill(empty, none); java.util.Arrays.fill(m, empty); // unused cells share one array
        for (int x = e[0]; x <= e[2]; x++) { boolean[][] row = m[x + OFF] = empty.clone(); for (int z = e[1]; z <= e[3]; z++) row[z + OFF] = new boolean[maxF]; }
        for (int x = e[0]; x <= e[2]; x++) for (int z = e[1]; z <= e[3]; z++) for (int l = 0; l < maxF; l++) m[x + OFF][z + OFF][l] = in(x, z, l) && !edge(x, z, l);
        return m;
    }
    private int[] ext() {
        int[] e = {99, 99, -99, -99};
        for (Wing g : wings) { e[0] = Math.min(e[0], g.x0); e[1] = Math.min(e[1], g.z0 - jetty); e[2] = Math.max(e[2], g.x1); e[3] = Math.max(e[3], g.z1); }
        return e;
    }

    // ---------------------------------------------------------------- walls
    static String log(String id, String axis) { return Style.pillar(id) ? id + "[axis=" + axis + "]" : id; }
    private String wallBlock(int pat, int x, int y, int z, int l, Dir dir) {
        int yy = y - l * H; // 1..4
        switch (pat) {
            case 1: return yy <= (l == 0 ? (o.seed & 1) == 0 ? 3 : 1 : 0) ? Style.mix(base, x, y, z) : Style.mix(wall, x, y, z);
            case 2: return Style.mix(infill, x, y, z);
            case 3: return fo == 0 && Style.pillar(post) ? log(post, dir == null || dir.dx == 0 ? "x" : "z") : Style.mix(wall, x, y, z);
            case 4: return (y & 1) == 0 ? Style.mix(infill, x, y, z) : Style.mix(wall, x, y, z);
            case 5: return yy == 1 && l == 0 ? Style.mix(base, x, y, z) : Style.mix(wall, x, y, z);
            default: return Style.mix(wall, x, y, z);
        }
    }

    private void walls() {
        int[] e = ext();
        int beamEvery = r.in(3, 4); boolean beams = r.chance(.8);
        for (int l = 0; l < maxF; l++) for (int x = e[0]; x <= e[2]; x++) for (int z = e[1]; z <= e[3]; z++) {
            if (!in(x, z, l)) continue;
            int pat = l == 0 ? patLow : patHigh; int y0 = l * H;
            boolean topStorey = !in(x, z, l + 1);
            if (edge(x, z, l)) {
                boolean c = corner(x, z, l); Dir d = out(x, z, l); String ax = d == null || d.dx == 0 ? "x" : "z";
                boolean clean = fo > 0; boolean stud = !clean && pat == 2 && d != null && Math.floorMod(d.dx == 0 ? x - e[0] : z - e[1], beamEvery) == 0;
                boolean posts = !clean && (pat != 0 && pat != 4 && c || pat == 5 && d != null && Math.floorMod(d.dx == 0 ? x - e[0] : z - e[1], beamEvery + 1) == 0);
                for (int y = y0 + 1; y <= y0 + H; y++) {
                    String s = wallBlock(pat, x, y, z, l, d);
                    if (posts || stud && y < y0 + H) s = log(post, "y");
                    if (!clean && y == y0 + H && (pat == 2 || beams && pat != 0) && !posts) s = log(pat == 2 ? post : post2, ax);
                    b.set(x, y, z, s);
                }
                if (l == 0) b.set(x, 0, z, Style.mix(base, x, 0, z));
                else if (b.free(x, y0, z)) b.set(x, y0, z, clean ? wallBlock(pat, x, y0, z, l, d) : c ? log(post, "y") : log(post, ax));
            } else {
                if (l == 0) b.set(x, 0, z, Style.mix(floor, x, 0, z));
                for (int y = y0 + 1; y < y0 + H; y++) b.set(x, y, z, "air");
                b.set(x, y0 + H, z, Style.mix(floor, x, y0 + H, z));
            }
        }
        // jetty brackets
        if (jetty > 0) { Wing m = wings.get(0); for (int x = m.x0; x <= m.x1; x += Math.max(2, m.w() - 1)) b.set(x, H - 1, m.z0 - 1, trim + "_stairs[facing=south,half=top]"); }
    }

    // ---------------------------------------------------------------- roofs
    /** eaves that sweep outwards, then climb steeply */
    private boolean flare;
    /** heights in half blocks for each step away from the eave */
    private int[] profile(int shape, int pitch, int n) {
        int[] p = new int[n + 2]; int h = 0;
        for (int i = 0; i < p.length; i++) {
            int step;
            switch (shape) {
                case GAMBREL: step = i < Math.max(2, n / 3 + 1) ? 4 : (n > 5 ? 1 : 2); break;
                case PAGODA: step = i < 1 ? 1 : i < 3 ? 1 : i < 5 ? 2 : 4; break;
                case SPIRE: step = i < 2 ? 2 : i < 4 ? 4 : 6; break;
                case GABLE: case SALTBOX: case HIP: if (flare && pitch > 0 && n > 2) { step = i == 0 ? 1 : i <= 1 + fo ? (i == 1 ? 1 : 2) : i < 4 + fo ? 2 : n > 7 ? 3 : 4; if (n > 10 && step > 2) step = 2; break; }
                    step = pitch == 0 ? 1 : pitch == 1 ? 2 : (i < 1 ? 2 : 4); if (n > 8 && step > 2) step = 2; if (n > 6 && shape == HIP && step > 2) step = 2; break;
                default: step = pitch == 0 ? 1 : pitch == 1 ? 2 : (i < 1 ? 2 : 4); if (n > 8 && step > 2) step = 2; if (n > 6 && shape == HIP && step > 2) step = 2;
            }
            h += step; p[i] = h;
        }
        return p;
    }
    private int hAt(Wing g, int x, int z, Dir[] face, int[] below) {
        int a0 = x - (g.x0 - g.o), a1 = g.x1 + g.o - x, b0 = z - (g.z0 - g.o), b1 = g.z1 + g.o - z;
        if (Math.min(Math.min(a0, a1), Math.min(b0, b1)) < 0) return -1;
        int dist; Dir f; int[] p = g.prof;
        boolean hip = g.roof == HIP || g.roof == PAGODA || g.roof == SPIRE;
        if (hip) {
            dist = Math.min(Math.min(a0, a1), Math.min(b0, b1)); int side = dist;
            if (g.roof == SPIRE && dist > 1) { int c = Math.min(a0, a1) + Math.min(b0, b1); if (c < dist * 2 + 1 && (g.w() > 5)) dist--; } // cut corners, so the spire looks round
            f = side == b0 ? Dir.SOUTH : side == b1 ? Dir.NORTH : side == a0 ? Dir.EAST : Dir.WEST;
        } else if (g.roof == SHED) { dist = g.axisX ? b0 : a0; f = g.axisX ? Dir.SOUTH : Dir.EAST; }
        else {
            int u = g.axisX ? b0 : a0, v = g.axisX ? b1 : a1;
            if (g.roof == SALTBOX && g.prof2[Math.min(v, g.prof2.length - 1)] < g.prof[Math.min(u, g.prof.length - 1)]) { dist = v; p = g.prof2; f = g.axisX ? Dir.NORTH : Dir.WEST; }
            else if (g.roof == SALTBOX || u <= v) { dist = u; f = g.axisX ? Dir.SOUTH : Dir.EAST; }
            else { dist = v; f = g.axisX ? Dir.NORTH : Dir.WEST; }
        }
        dist = Math.min(dist, p.length - 1);
        face[0] = f; below[0] = dist == 0 ? p[0] - Math.min(2, p[0]) : p[dist - 1];
        // odd ridge cap
        boolean ridge = hip ? a0 == a1 && dist == a0 || b0 == b1 && dist == b0 : g.roof != SHED && g.roof != SALTBOX && (g.axisX ? b0 == b1 : a0 == a1);
        if (ridge && p[dist] - below[0] >= 2 && g.roof != SPIRE) return below[0] + 1;
        return p[dist];
    }

    static double hash(int x, int z, long seed) { long h = seed + x * 0x9E3779B97F4A7C15L + z * 0xC2B2AE3D27D4EB4FL; h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L; h = (h ^ h >>> 27) * 0x94D049BB133111EBL; return ((h ^ h >>> 31) >>> 12 & 0xFFFF) / 65535.0; }
    /** rows from the lowest edge of a wing's roof */
    private static int eave(Wing g, int x, int z) {
        int a = Math.min(x - (g.x0 - g.o), g.x1 + g.o - x), c = Math.min(z - (g.z0 - g.o), g.z1 + g.o - z); boolean hip = g.roof == HIP || g.roof == PAGODA || g.roof == SPIRE; return hip ? Math.min(a, c) : g.axisX ? c : a;
    }
    /** A slightly darker or older relative of a roof material for the lower rows. */
    static String shade(String f) {
        switch (f) {
            case "oak": return "spruce"; case "spruce": return "dark_oak"; case "dark_oak": return "spruce"; case "birch": return "oak"; case "acacia": return "brick"; case "jungle": return "spruce"; case "mangrove": return "crimson"; case "cherry": return "birch"; case "bamboo": return "bamboo_mosaic"; case "bamboo_mosaic": return "jungle"; case "pale_oak": return "birch";
            case "stone_brick": return "cobblestone"; case "cobblestone": return "mossy_cobblestone"; case "mossy_cobblestone": return "cobblestone"; case "deepslate_tile": return "deepslate_brick"; case "deepslate_brick": return "cobbled_deepslate"; case "cobbled_deepslate": return "deepslate_brick"; case "brick": return "granite"; case "granite": return "brick"; case "mud_brick": return "granite";
            case "blackstone": return "polished_blackstone_brick"; case "polished_blackstone_brick": return "blackstone"; case "nether_brick": return "blackstone"; case "red_nether_brick": return "nether_brick"; case "crimson": return "nether_brick"; case "warped": return "dark_prismarine"; case "dark_prismarine": return "warped"; case "prismarine": return "dark_prismarine"; case "sandstone": return "smooth_sandstone"; case "smooth_sandstone": return "sandstone";
            case "waxed_cut_copper": return "waxed_exposed_cut_copper"; case "waxed_exposed_cut_copper": return "waxed_weathered_cut_copper"; case "waxed_weathered_cut_copper": return "waxed_oxidized_cut_copper"; case "waxed_oxidized_cut_copper": return "waxed_weathered_cut_copper"; case "tuff_brick": return "cobbled_deepslate"; default: return f;
        }
    }

    private List<int[]> roofs() {
        int pitch = Style.weighted(r, st.pitch); flare = r.chance(st.name.matches("Medieval|Nordic|Elven|Gothic|Taiga|Snowy|Pale garden|Swamp|Jungle") ? .65 : st.name.matches("Plains|Steampunk|Nether|Castle") ? .4 : 0);
        Wing m = wings.get(0);
        for (Wing g : wings) {
            g.yb = g.floors * H; g.o = g.roof == FLAT ? 0 : g.roof == PAGODA ? 2 + fo : st.overhang + fo;
            if (jetty > 0) { g.z0 -= 1; }
            int n = (g.roof == SHED ? (g.axisX ? g.d() : g.w()) : Math.min(g.w(), g.d()) / 2 + 1) + 2 * g.o;
            if (g.roof == SHED || g.roof == SALTBOX) n = Math.max(g.w(), g.d()) + 2 * g.o;
            g.prof = g.roof == SALTBOX ? profile(GABLE, Math.max(1, pitch), 4) : g.roof == SHED ? profile(SHED, 0, n) : profile(g.roof, pitch, (g.axisX ? g.d() : g.w()) / 2);
            if (g.roof == SALTBOX) { g.prof = java.util.Arrays.copyOf(g.prof, n + 2); for (int i = 6; i < g.prof.length; i++) g.prof[i] = g.prof[i - 1] + 2; g.prof2 = profile(SHED, 0, n); }
            else g.prof = extend(g.prof, n + 2);
        }
        shifted = jetty > 0;
        // dormers on the main roof
        if ((m.roof == GABLE || m.roof == GAMBREL) && m.axisX && pitch >= 1 && m.d() >= 7 && m.w() >= 7 && r.d() < new double[]{0, .3, .6, .85, 1}[det()] && o.kind != Kind.BARN) {
            int n = m.w() >= 14 ? 2 : 1; if (m.w() >= 21) n = 3;
            for (int i = 0; i < n; i++) {
                int cx = m.x0 + (int) Math.round((i + 1.0) * (m.w() - 1) / (n + 1)), hw = m.w() / n >= 9 && r.chance(.5) ? 2 : 1; Wing g = new Wing();
                g.dormer = true; g.x0 = cx - hw; g.x1 = cx + hw; g.z0 = m.z0; g.z1 = m.z0 + m.d() / 2; g.roof = GABLE; g.axisX = false; g.o = Math.min(m.o, 2); g.yb = m.yb + (hw == 1 ? 2 : 1); g.floors = m.floors;
                g.prof = extend(profile(GABLE, 1, 3), 12); wings.add(g);
            }
        }
        int[] e = ext(); List<int[]> cells = new ArrayList<>();
        Dir[] f = new Dir[1]; int[] bl = new int[1];
        boolean twoTone = r.chance(.75); String roof2 = shade(roof); boolean verge = r.chance(.5) || o.detail > 2;
        for (int x = e[0] - 3; x <= e[2] + 3; x++) for (int z = e[1] - 3; z <= e[3] + 3; z++) {
            int best = -1, by = 0, bb = 0; Dir bf = null; Wing bw = null;
            for (Wing g : wings) {
                if (g.roof == FLAT) continue;
                int h = hAt(g, x, z, f, bl); if (h < 0) continue;
                if (g.dormer && z > g.z1) continue;
                int abs = h + 2 * g.yb;
                if (abs > best) { best = abs; by = g.yb; bb = bl[0] + 2 * g.yb; bf = f[0]; bw = g; }
            }
            int tp = top(x, z);
            if (bw == null) { if (tp > 0) flat(x, z, tp); continue; }
            int yTop = (best - 1) / 2, yLow = Math.max(bb / 2, by); if (yLow > yTop) yLow = yTop;
            if (yTop <= tp && tp > 0) { flat(x, z, tp); continue; }
            int row = eave(bw, x, z); double rnd = hash(x, z, o.seed);
            String fam = twoTone && !bw.dormer && rnd < (row <= 0 ? 1 : row == 1 ? .55 : row == 2 ? .22 : row == 3 ? .08 : 0) ? roof2 : roof;
            boolean edgeV = verge && (bw.axisX ? x == bw.x0 - bw.o || x == bw.x1 + bw.o : z == bw.z0 - bw.o || z == bw.z1 + bw.o && !bw.dormer) && bw.roof != HIP && bw.roof != PAGODA && bw.roof != SPIRE;
            boolean ridge = !bw.dormer && (best & 1) == 1 && best - bb == 1 && row > 1 && (bw.roof == GABLE || bw.roof == GAMBREL) && (bw.axisX ? z - bw.z0 == bw.z1 - z : x - bw.x0 == bw.x1 - x);
            if (edgeV || ridge && o.detail > 1) fam = trim;
            // fill only the skin, not the attic
            for (int y = yLow; y < yTop; y++) if (y > tp) b.set(x, y, z, Style.full(fam));
            String t;
            if ((best & 1) == 1) t = fam + "_slab[type=bottom]";
            else if (best - bb == 1) t = fam + "_slab[type=top]";
            else t = fam + "_stairs[facing=" + bf.id() + "]";
            if (yTop > tp) b.set(x, yTop, z, t);
            // a thick, contrasting edge on the gables
            if (edgeV && o.detail > 1 && row > 0 && yLow == yTop && yTop - 1 > tp && t.contains("stairs")) b.setIfNone(x, yTop - 1, z, trim + "_stairs[facing=" + bf.opposite().id() + ",half=top]");
            if (edgeV && ridge && o.detail > 2) b.setIfNone(x, yTop - 1, z, fence + "_fence");
            for (int y = Math.max(tp, by) + 1; y < yLow; y++) b.setIfNone(x, y, z, "air");
            cells.add(new int[]{x, z, yLow, tp, bw.dormer ? 1 : 0});
            // turned-up pagoda corners
            if (bw.roof == PAGODA) {
                int a0 = x - (bw.x0 - bw.o), a1 = bw.x1 + bw.o - x, c0 = z - (bw.z0 - bw.o), c1 = bw.z1 + bw.o - z;
                if ((a0 == 0 || a1 == 0) && (c0 == 0 || c1 == 0)) { b.set(x, yTop, z, roof + "_slab[type=top]"); b.set(x, yTop + 1, z, roof + "_slab[type=bottom]"); if (yTop > 1) b.setIfNone(x, yTop - 1, z, st.light + "[hanging=true]"); }
            }
        }
        // spire finials
        for (Wing g : wings) if (g.roof == SPIRE) {
            int cx = (g.x0 + g.x1) / 2, cz = (g.z0 + g.z1) / 2, y = g.yb; while (b.get(cx, y, cz) != null && !b.free(cx, y, cz) || y < g.yb + 2) y++;
            while (!b.free(cx, y, cz)) y++;
            for (int k = y; k < y + 60; k++) if (!b.free(cx, k, cz)) y = k + 1;
            b.set(cx, y, cz, "lightning_rod"); }
        return cells;
    }
    private static int[] extend(int[] p, int n) {
        if (p.length >= n) return p; int[] q = java.util.Arrays.copyOf(p, n); for (int i = p.length; i < n; i++) q[i] = q[i - 1] + 2; return q;
    }
    private int parapet = -1; private String garden;
    private void flat(int x, int z, int tp) {
        if (parapet < 0) parapet = r.i(4);
        boolean mine = false; for (Wing g : wings) if (!g.dormer && g.roof == FLAT && g.floors * H == tp && x >= g.x0 && x <= g.x1 && z >= g.z0 && z <= g.z1) mine = true;
        if (!mine) return;
        int l = tp / H - 1; boolean ed = edge(x, z, l) && out4(x, z, l);
        if (ed) {
            switch (parapet) {
                case 0: b.set(x, tp + 1, z, trim + "_slab[type=bottom]"); break;
                case 1: b.set(x, tp + 1, z, Style.mix(wall, x, tp + 1, z)); if (((x + z) & 1) == 0) b.set(x, tp + 2, z, Style.mix(base, x, tp, z)); break;
                case 2: b.set(x, tp + 1, z, Style.mix(wall, x, tp + 1, z)); break;
                default: b.set(x, tp + 1, z, corner(x, z, l) ? log(post, "y") : fence + "_fence");
            }
        } else if (parapet == 2 && r.chance(.12)) b.set(x, tp + 1, z, r.chance(.5) ? "potted_" + potted() : trim + "_slab[type=bottom]");
    }
    private boolean out4(int x, int z, int l) { for (Dir d : Dir.ALL) if (!in(x + d.dx, z + d.dz, l)) return true; return false; }
    static String[] POTS = {"fern", "poppy", "allium", "cactus", "red_tulip", "azure_bluet", "oak_sapling"};
    private String potted() { return r.pick(POTS); }

    /** Close the triangle between wall tops and the roof, with attic windows. */
    private void gableFill(List<int[]> cells) {
        java.util.Set<Long> done = new java.util.HashSet<>(); boolean plain = r.chance(.5);
        for (int[] c : cells) {
            int x = c[0], z = c[1], lo = c[2], tp = c[3];
            if (tp == 0) continue; int l = tp / H - 1;
            boolean ed = edge(x, z, l);
            if (ed) for (int y = tp + 1; y < lo; y++) {
                String cur = b.get(x, y, z); if (cur != null && !cur.equals("air")) continue;
                if (in(x, z, y / H) && y <= top(x, z)) continue;
                b.set(x, y, z, plain ? Style.mix(infill, x, y, z) : Style.mix(wall, x, y, z)); done.add(Plan.key(x, y, z));
            }
        }
        // dormer faces
        for (Wing g : wings) if (g.dormer) { int wy = g.yb + (g.x1 - g.x0 > 2 ? 1 : 0), cx = (g.x0 + g.x1) / 2; for (int y = wy; y <= wy + 1; y++) if (done.contains(Plan.key(cx, y, g.z0)) && done.contains(Plan.key(cx, y + 1, g.z0))) b.set(cx, y, g.z0, paneBlock(false)); }
        // attic windows: centre of each filled gable
        for (Wing g : wings) if (!g.dormer && (g.roof == GABLE || g.roof == GAMBREL)) {
            int cx = (g.x0 + g.x1) / 2, cz = (g.z0 + g.z1) / 2;
            int[][] ends = g.axisX ? new int[][]{{g.x0, cz}, {g.x1, cz}} : new int[][]{{cx, g.z0}, {cx, g.z1}};
            for (int[] q : ends) for (int k = 2; k <= 3; k++) if (done.contains(Plan.key(q[0], g.yb + k, q[1])) && done.contains(Plan.key(q[0], g.yb + k + 1, q[1]))) b.set(q[0], g.yb + k, q[1], paneBlock(false));
        }
    }
    private String paneBlock(boolean shop) { return pane.equals("air") ? (shop ? "glass_pane" : trimHasTrapdoor() ? fence + "_fence" : "glass_pane") : pane; }
    private boolean trimHasTrapdoor() { return true; }

    // ---------------------------------------------------------------- doors and windows
    private void openings() {
        int[] e = ext();
        // door: a north-facing wall cell with nothing in front, closest to the centre of the front-most part
        int bx = 0, bz = 0; double best = 1e9; double cx = wings.get(0).x0 + (wings.get(0).w() - 1) / 2.0; int side = r.in(-1, 1) * r.i(3);
        boolean sym = o.kind.group == 2 || r.chance(.6); if (!sym) cx += side;
        if (jetty > 0) for (Wing g : wings) if (!g.dormer) g.z0 += 1;
        shifted = false;
        for (int x = e[0]; x <= e[2]; x++) for (int z = e[1]; z <= e[3]; z++) {
            if (!in(x, z, 0) || in(x, z - 1, 0) || corner(x, z, 0) || out(x, z, 0) != Dir.NORTH || !in(x, z + 1, 0) || edge(x, z + 1, 0)) continue;
            boolean clear = true; for (int k = z - 1; k >= e[1] - 1; k--) if (in(x, k, 0)) clear = false;
            if (!clear) continue;
            double sc = Math.abs(x - cx) + (z - e[1]) * .4; if (sc < best) { best = sc; bx = x; bz = z; }
        }
        b.doorX = bx; b.doorZ = bz;
        boolean big = o.kind == Kind.BARN || o.kind == Kind.STABLE || o.kind == Kind.WAREHOUSE;
        // windows per storey and direction
        for (int l = 0; l < maxF; l++) for (Dir d : Dir.ALL) {
            boolean alongX = d.dx == 0;
            for (int line = alongX ? e[1] : e[0]; line <= (alongX ? e[3] : e[2]); line++) {
                int start = Integer.MIN_VALUE, lo = alongX ? e[0] : e[1], hi = (alongX ? e[2] : e[3]) + 1;
                for (int t = lo; t <= hi; t++) {
                    int x = alongX ? t : line, z = alongX ? line : t;
                    boolean ok = t < hi && in(x, z, l) && out(x, z, l) == d && !corner(x, z, l) && in(x - d.dx, z - d.dz, l) && !edge(x - d.dx, z - d.dz, l);
                    if (ok && start == Integer.MIN_VALUE) start = t;
                    if (!ok && start != Integer.MIN_VALUE) { windowRun(d, line, start, t - 1, l, big); start = Integer.MIN_VALUE; }
                }
            }
        }
        // doorway
        if (big) {
            for (int x = bx - 1; x <= bx + 1; x++) for (int y = 1; y <= 3; y++) b.set(x, y, bz, "air");
            for (int y = 1; y <= 4; y++) { if (in(bx - 2, bz, 0)) b.set(bx - 2, y, bz, log(post, "y")); if (in(bx + 2, bz, 0)) b.set(bx + 2, y, bz, log(post, "y")); }
            for (int x = bx - 1; x <= bx + 1; x++) b.set(x, 4, bz, log(post, "x"));
            if (o.kind != Kind.WAREHOUSE) { b.set(bx - 1, 1, bz, fence + "_fence_gate[facing=north,open=true]"); b.set(bx, 1, bz, fence + "_fence_gate[facing=north,open=true]"); b.set(bx + 1, 1, bz, fence + "_fence_gate[facing=north,open=true]"); }
        } else {
            boolean dbl = (o.kind.group == 2 || o.kind == Kind.MANOR || o.size >= 3 && r.chance(.5)) && in(bx + 1, bz, 0) && !corner(bx + 1, bz, 0) && out(bx + 1, bz, 0) == Dir.NORTH;
            for (int i = 0; i <= (dbl ? 1 : 0); i++) {
                String h = i == 0 && dbl ? "right" : "left"; // hinges on the outer sides
                if (dbl) h = i == 0 ? "right" : "left";
                b.set(bx + i, 1, bz, door + "_door[facing=south,half=lower,hinge=" + h + "]"); b.set(bx + i, 2, bz, door + "_door[facing=south,half=upper,hinge=" + h + "]");
                b.set(bx + i, 3, bz, r.chance(.3) && winH > 1 ? paneBlock(false) : log(post, "x"));
            }
            for (int s : new int[]{bx - 1, bx + (dbl ? 2 : 1)}) if (patLow != 0 && fo == 0) for (int y = 1; y <= 3; y++) if (in(s, bz, 0) && !corner(s, bz, 0)) b.set(s, y, bz, log(post, "y"));
            int lx = r.chance(.5) ? bx - 1 : bx + (dbl ? 2 : 1);
            if (!st.light.equals("sea_lantern")) b.setIfNone(lx, 2, bz - 1 - fo, (st.light.startsWith("soul") ? "soul_wall_torch" : "wall_torch") + "[facing=north]");
            else b.set(lx, 3, bz, "sea_lantern");
        }
    }

    private void windowRun(Dir d, int line, int s, int e, int l, boolean big) {
        int len = e - s + 1; if (len < 1) return;
        boolean front = d == Dir.NORTH && l == 0, shop = front && o.kind.group == 1;
        if (big && r.chance(.5)) return;
        int ww = Math.min(winW, len), gap = winGap;
        if (o.kind == Kind.CHURCH) gap = 2;
        boolean modern = st.name.equals("Modern");
        if (modern) { ww = Math.max(1, Math.min(len - 0, r.in(2, 5))); gap = 1; }
        if (shop) { ww = Math.min(len, r.in(2, 3)); gap = 1; }
        int n = Math.max(1, (len + gap) / (ww + gap)); int used = n * ww + (n - 1) * gap;
        while (used > len) { n--; used = n * ww + (n - 1) * gap; }
        int off = s + (len - used) / 2;
        // spread out if there is space left
        int extra = n > 1 ? (len - used) / (n - 1) : 0; if (extra > 0) { gap += extra; used = n * ww + (n - 1) * gap; off = s + (len - used) / 2; }
        int hh = modern ? 2 + (r.chance(.4) ? 1 : 0) : shop ? 2 : winH; int y0 = l * H + (hh >= 3 ? 1 : 2);
        if (o.kind == Kind.CHURCH) y0 = l * H + 1 + (l == 0 ? 1 : 0);
        for (int i = 0; i < n; i++) {
            int p = off + i * (ww + gap); boolean hitDoor = false;
            for (int t = p - 1; t <= p + ww; t++) if (front && line == b.doorZ && Math.abs(t - b.doorX) <= (o.kind == Kind.MANOR || o.kind.group == 2 || big ? 2 : 1)) hitDoor = true;
            if (hitDoor) continue;
            for (int t = p; t < p + ww; t++) for (int y = y0; y < y0 + hh && y < (l + 1) * H; y++) { int x = d.dx == 0 ? t : line, z = d.dx == 0 ? line : t; b.set(x, y, z, paneBlock(shop)); }
            String fam = Style.wood(fence) ? fence : null;
            if (shutters && gap >= 2 && fam != null && !modern && !shop && o.kind != Kind.CHURCH) for (int t : new int[]{p - 1, p + ww}) {
                if (t < s || t > e) continue;
                int x = (d.dx == 0 ? t : line) + d.dx, z = (d.dx == 0 ? line : t) + d.dz;
                for (int y = y0; y < y0 + hh; y++) b.setIfNone(x, y, z, fam + "_trapdoor[facing=" + d.id() + ",open=true,half=bottom]");
            }
            if (sills && fam != null && !modern && !shop && o.kind != Kind.CHURCH && l >= 0) for (int t = p; t < p + ww; t++) {
                int x = (d.dx == 0 ? t : line) + d.dx, z = (d.dx == 0 ? line : t) + d.dz;
                if (l == 0 && winStyle < 2) continue;
                if (winStyle == 3) { b.setIfNone(x, y0 - 1, z, fam + "_trapdoor[facing=" + d.id() + ",open=false,half=top]"); b.setIfNone(x, y0, z, "potted_" + potted()); }
                else b.setIfNone(x, y0 - 1, z, fam + "_trapdoor[facing=" + d.id() + ",open=false,half=top]");
            }
            if (winStyle == 1 && !modern && y0 + hh <= (l + 1) * H) for (int t = p; t < p + ww; t++) { // little eyebrow over the window
                int x = (d.dx == 0 ? t : line) + d.dx, z = (d.dx == 0 ? line : t) + d.dz;
                if (!shop && (l < maxF - 1 || y0 + hh < (l + 1) * H)) b.setIfNone(x, y0 + hh, z, trim + "_slab[type=bottom]");
            }
        }
    }

    // ---------------------------------------------------------------- outside details
    private void chimneys() {
        int n = o.size >= 3 && r.chance(.5) ? 2 : r.chance(.75) ? 1 : 0; if (o.kind == Kind.BAKERY || o.kind == Kind.BLACKSMITH) n = Math.max(1, n);
        for (int i = 0; i < n; i++) {
            Wing m = wings.get(0); boolean left = (i == 0) == ((o.seed >> 3 & 1) == 0);
            for (int tries = 0; tries < 6; tries++) {
                int z = m.z0 + 2 + r.i(Math.max(1, m.d() - 4)), step = left ? -1 : 1, inner = left ? m.x0 - 1 : m.x1 + 1, x = inner + step * fo;
                if (in(x, z, 0) || in(x + step, z, 0) || in(inner, z, 0)) { left = !left; continue; }
                int top = m.yb + 1; for (int y = 0; y < m.yb + 40; y++) if (!b.free(x, y, z) || !b.free(x - step, y, z)) top = y;
                top = Math.min(top + 2, m.yb + 16);
                for (int y = 0; y <= top; y++) { b.set(x, y, z, y < 3 && r.chance(.4) ? worn(Style.mix(chimney, x, y, z)) : Style.mix(chimney, x, y, z)); if (fo > 0 && y <= m.yb + 1) b.set(inner, y, z, Style.mix(chimney, inner, y, z)); }
                b.foot(x, z);
                if (o.detail > 1) { // a broad hearth that narrows into the stack
                    String cf = stairFamily(Style.mix(chimney, 0, 0, 0), b.stairFamily); boolean room = !in(x, z - 1, 0) && !in(x, z + 1, 0);
                    if (room) for (int t = -1; t <= 1; t += 2) { for (int y = 0; y <= 2; y++) b.set(x, y, z + t, Style.mix(chimney, x, y, z + t)); b.foot(x, z + t); b.set(x, 3, z + t, cf + "_stairs[facing=" + (t < 0 ? "south" : "north") + "]"); }
                }
                b.set(x, top + 1, z, "campfire[lit=true]");
                break;
            }
        }
    }

    private void porch() {
        int x = b.doorX, z = b.doorZ - 1 - fo; if (o.kind == Kind.CHURCH || o.kind == Kind.WINDMILL) return;
        if (o.kind.group == 1) { awning(); return; }
        int t = r.i(5); if (jetty > 0 && t < 3) t = 3;
        boolean twoUp = in(x, z + 1 + fo, 1);
        if (t <= 1) { // small gabled or slab porch
            int half = t == 0 ? 1 : 2, depth = r.in(1, 2) + 1;
            for (int i = -half; i <= half; i++) for (int k = 0; k < depth; k++) if (in(x + i, z - k, 0) || !b.free(x + i, 3, z - k)) return;
            for (int i = -half; i <= half; i++) for (int k = 0; k < depth; k++) {
                b.set(x + i, 0, z - k, Style.mix(floor, x + i, 0, z - k)); b.foot(x + i, z - k);
                b.set(x + i, 4, z - k, trim + "_slab[type=" + "bottom" + "]");
                if (k == depth - 1 && Math.abs(i) == half) for (int y = 1; y <= 3; y++) b.set(x + i, y, z - k, fence + "_fence");
            }
            b.set(x, 3, z - depth + 1, "air");
            if (!st.light.equals("sea_lantern") && depth > 2) b.set(x, 3, z - 1, st.light + "[hanging=true]");
            b.doorZ = z - depth + 2;
        } else if (t == 2 && twoUp) { // balcony
            for (int i = -2; i <= 2; i++) if (!in(x + i, z + 1 + fo, 1) || !b.free(x + i, H, z) || !b.free(x + i, H + 1, z)) return;
            for (int i = -2; i <= 2; i++) for (int k = 0; k < 2; k++) {
                b.set(x + i, H, z - k, Style.mix(floor, x + i, H, z - k));
                if (k == 1 || Math.abs(i) == 2) b.set(x + i, H + 1, z - k, fence + "_fence");
            }
            if (fo > 0) for (int i = -1; i <= 1; i++) for (int y = H + 1; y <= H + 3; y++) b.set(x + i, y, z + 1, "air");
            b.set(x, H + 1, z + 1 + fo, door + "_door[facing=south,half=lower,hinge=left]"); b.set(x, H + 2, z + 1 + fo, door + "_door[facing=south,half=upper,hinge=left]");
            b.set(x - 2, H - 1, z, trim + "_stairs[facing=south,half=top]"); b.set(x + 2, H - 1, z, trim + "_stairs[facing=south,half=top]");
        } else if (t == 3) { // hood
            for (int i = -1; i <= 1; i++) if (b.free(x + i, 3, z)) b.set(x + i, 3, z, trim + "_stairs[facing=south]");
        }
    }

    private void awning() {
        int z = b.doorZ - 1 - fo; String[] c = st.colors.split(","); String c1 = r.pick(c), c2 = r.pick(c); if (c1.equals(c2)) c2 = c1.equals("white") ? c[c.length - 1].equals("white") ? "red" : c[c.length - 1] : "white";
        int x0 = b.doorX, x1 = b.doorX; while (in(x0 - 1, z + 1 + fo, 0) && !in(x0 - 1, z, 0) && !in(x0 - 1, z + fo, 0)) x0--; while (in(x1 + 1, z + 1 + fo, 0) && !in(x1 + 1, z, 0) && !in(x1 + 1, z + fo, 0)) x1++;
        int depth = r.in(1, 2); boolean wool = !st.name.equals("Modern");
        for (int x = x0; x <= x1; x++) {
            String col = ((x - x0) & 1) == 0 ? c1 : c2;
            if (!b.free(x, 4, z)) { if (b.free(x, 3, z)) b.set(x, 3, z, wool ? col + "_wool" : trim + "_slab[type=top]"); continue; }
            b.set(x, 4, z, wool ? col + "_wool" : trim + "_slab[type=bottom]");
            if (depth == 2 && wool) b.set(x, 3, z - 1, col + "_wool"); else if (depth == 2) b.set(x, 4, z - 1, trim + "_slab[type=bottom]");
        }
        if (depth == 2) for (int x : new int[]{x0, x1}) for (int y = 1; y <= (wool ? 2 : 3); y++) { b.set(x, y, z - 1, fence + "_fence"); if (y == 1) { b.set(x, 0, z - 1, Style.mix(base, x, 0, z)); b.foot(x, z - 1); } }
        // goods outside
        String[] g = Interior.goods(o.kind);
        for (int x = x0; x <= x1; x++) if (Math.abs(x - b.doorX) > 1 && r.chance(.45) && b.free(x, 1, z)) { b.set(x, 1, z, r.pick(g)); if (!b.isFoot(x, z)) { b.set(x, 0, z, Style.mix(base, x, 0, z)); b.foot(x, z); } }
        // hanging banner as shop sign
        int bx = b.doorX + (r.chance(.5) ? 1 : -1); if (b.free(bx, 3, z) && depth == 1) b.set(bx, 3, z, c1 + "_wall_banner[facing=north]");
    }

    private void climb() {
        // one ladder shaft that reaches every storey of the main wing
        Wing m = wings.get(0); int f = m.floors; for (Wing g : wings) if (!g.dormer && g.floors > f) f = g.floors;
        if (f < 2) return;
        Wing t = m; for (Wing g : wings) if (!g.dormer && g.floors > t.floors) t = g;
        if (o.cells != null) { List<Wing> all = new ArrayList<>(wings); int done = 0; for (Wing g : all) if (!g.dormer && g.floors > 1 && done++ < 4) shaft(g, g.floors, 0); return; }
        shaft(m, m.floors, 0); if (t != m) shaft(t, t.floors, Math.max(0, 0));
    }
    private void shaft(Wing m, int floors, int from) {
        int[][] opts = {{m.x1 - 1, m.z1 - 1}, {m.x0 + 1, m.z1 - 1}, {m.x1 - 1, m.z0 + 1}, {m.x0 + 1, m.z0 + 1}};
        for (int[] p : opts) {
            int x = p[0], z = p[1]; Dir wallDir = null;
            for (Dir d : new Dir[]{Dir.SOUTH, Dir.NORTH, Dir.EAST, Dir.WEST}) {
                boolean ok = true;
                for (int l = from; l < floors; l++) if (!in(x, z, l) || edge(x, z, l) || !edge(x + d.dx, z + d.dz, l) || !in(x + d.dx, z + d.dz, l)) ok = false;
                for (int y = 1; ok && y <= (floors - 1) * H + 1; y++) { String s = b.get(x + d.dx, y, z + d.dz); if (s == null || s.equals("air") || s.contains("pane") || s.contains("door") || s.contains("fence") || s.contains("bars")) { b.set(x + d.dx, y, z + d.dz, Style.mix(wall, x, y, z)); if (s != null && s.contains("door")) ok = false; } }
                if (ok) { wallDir = d; break; }
            }
            if (wallDir == null || Math.abs(x - b.doorX) <= 1 && Math.abs(z - b.doorZ) <= 2) continue;
            for (int y = 1; y <= (floors - 1) * H; y++) b.set(x, y, z, "ladder[facing=" + wallDir.opposite().id() + "]");
            for (int l = 0; l < floors; l++) for (Dir d : Dir.ALL) { // keep one side of the shaft open
                String s = b.get(x + d.dx, l * H + 1, z + d.dz); if (s == null || edge(x + d.dx, z + d.dz, l)) continue;
                if (!s.equals("air") && !s.contains("_bed")) { b.set(x + d.dx, l * H + 1, z + d.dz, "air"); if (!b.free(x + d.dx, l * H + 2, z + d.dz)) b.set(x + d.dx, l * H + 2, z + d.dz, "air"); }
            }
            return;
        }
    }

    private void special() {
        if (o.kind == Kind.WINDMILL) {
            Wing m = wings.get(0); int cx = (m.x0 + m.x1) / 2, z = m.z0 - 1, cy = (m.floors - 1) * H + 2, len = Math.min(cy - 3, 5 + o.size), z2 = z - 1;
            String col = r.pick(st.colors.split(",")); int tilt = r.i(2);
            while (!b.free(cx, cy, z) ) { z--; z2--; if (z < m.z0 - 4) break; }
            b.set(cx, cy, m.z0, log(post, "z")); for (int k = z2; k < m.z0; k++) b.set(cx, cy, k, log(post, "z"));
            for (int a = 0; a < 4; a++) for (int i = 1; i <= len; i++) {
                int[][] dir = tilt == 0 ? new int[][]{{1, 0}, {0, 1}, {-1, 0}, {0, -1}} : new int[][]{{1, 1}, {-1, 1}, {-1, -1}, {1, -1}};
                int dx = dir[a][0], dy = dir[a][1]; int px = cx + dx * i, py = cy + dy * i;
                b.set(px, py, z2, tilt == 0 ? log(post, dx != 0 ? "x" : "y") : fence + "_fence");
                if (i > 1) { int qx = tilt == 0 ? px + dy : px - (dy * dx > 0 ? dx : 0), qy = tilt == 0 ? py - dx : py - (dy * dx > 0 ? 0 : dy); b.setIfNone(qx, qy, z2, (i % 3 == 0 ? "white" : col) + "_wool"); }
            }
        }
        if (o.kind == Kind.CHURCH || o.kind == Kind.TOWNHALL) {
            Wing t = null; for (Wing g : wings) if (!g.dormer && (t == null || g.floors > t.floors)) t = g;
            int cx = (t.x0 + t.x1) / 2, cz = (t.z0 + t.z1) / 2, y = (t.floors - 1) * H;
            // open belfry
            for (int x = t.x0; x <= t.x1; x++) for (int z = t.z0; z <= t.z1; z++) if (out4(x, z, t.floors - 1) && !corner(x, z, t.floors - 1) && t.has(x, z) && edge(x, z, t.floors - 1)) { b.set(x, y + 1, z, fence + "_fence"); b.set(x, y + 2, z, "air"); b.set(x, y + 3, z, "air"); }
            b.set(cx, y + 3, cz, "bell[attachment=ceiling,facing=north]"); b.set(cx, y + 4, cz, Style.mix(floor, cx, y, cz));
            for (int l = 1; l < t.floors; l++) if (!b.free(cx, l * H + 1, cz) && l < t.floors - 1) b.set(cx, l * H + 1, cz, "air");
        }
    }

    private int det() { return Math.max(0, Math.min(4, o.detail)); }

    /** Worn variant of a block, or the block itself. */
    private String worn(String s) {
        int i = s.indexOf('['); String id = i < 0 ? s : s.substring(0, i), p = i < 0 ? "" : s.substring(i);
        switch (id) {
            case "cobblestone": return r.pick("mossy_cobblestone", "andesite", "stone"); case "stone_bricks": return r.pick("mossy_stone_bricks", "cracked_stone_bricks", "andesite");
            case "bricks": return r.pick("granite", "terracotta"); case "deepslate_bricks": return "cracked_deepslate_bricks"; case "deepslate_tiles": return "cracked_deepslate_tiles"; case "nether_bricks": return "cracked_nether_bricks";
            case "polished_blackstone_bricks": return r.pick("cracked_polished_blackstone_bricks", "blackstone"); case "white_terracotta": return r.pick("calcite", "smooth_sandstone"); case "calcite": return "diorite"; case "mud_bricks": return "packed_mud";
            case "sandstone": case "smooth_sandstone": return r.pick("cut_sandstone", "sandstone"); case "white_concrete": return r.pick("calcite", "smooth_quartz"); case "tuff_bricks": return "polished_tuff";
            case "cobblestone_stairs": case "cobblestone_slab": case "stone_brick_stairs": case "stone_brick_slab": return "mossy_" + id + p;
            case "oak_planks": case "spruce_planks": case "birch_planks": case "jungle_planks": case "acacia_planks": case "dark_oak_planks": case "mangrove_planks": case "cherry_planks": case "pale_oak_planks": return "stripped_" + id.substring(0, id.length() - 7) + "_log[axis=" + r.pick("x", "z") + "]";
            default: return s;
        }
    }

    /** Wear gathers near the ground and fades out upwards. */
    private void weather() {
        double k = new double[]{0, .4, .8, 1, 1.25}[det()];
        for (java.util.Map.Entry<Long, String> e : new ArrayList<>(b.blocks.entrySet())) {
            String v = e.getValue(); int x = Plan.kx(e.getKey()), y = Plan.ky(e.getKey()), z = Plan.kz(e.getKey()); if (v.equals("air") || v.startsWith("#") || y < 0 || v.contains("planks") && y > 2) continue;
            if (in(x, z, 0) && !edge(x, z, 0) && y <= maxF * H) continue; double p = y <= 1 ? .42 : y == 2 ? .24 : y == 3 ? .1 : .03; if (r.d() < p * k) b.blocks.put(e.getKey(), worn(v));
        }
    }

    /** A frame one block in front of the walls: posts, beams, a projecting footing and small arches, so the walls sit back in shadow. */
    private void relief() {
        boolean light = st.name.matches("Desert|Mediterranean|Savanna|Castle|Nether"); int[] e = ext(); boolean arches = !light && o.detail > 2 || !light && r.chance(.55), skirt = r.chance(.85); String beam = post; int dw = b.get(b.doorX + 1, 1, b.doorZ) != null && b.get(b.doorX + 1, 1, b.doorZ).contains("_door") ? 1 : 0; boolean big = o.kind == Kind.BARN || o.kind == Kind.STABLE || o.kind == Kind.WAREHOUSE;
        for (int l = 0; l < maxF; l++) {
            java.util.Set<Long> posts = new java.util.HashSet<>(); int y0 = l * H, ty = y0 + H;
            for (int pass = 0; pass < 3; pass++) for (int x = e[0] - 1; x <= e[2] + 1; x++) for (int z = e[1] - 1; z <= e[3] + 1; z++) {
                if (in(x, z, l)) continue; int n = 0; Dir d = null; for (Dir q : Dir.ALL) if (in(x + q.dx, z + q.dz, l)) { n++; d = q; }
                boolean diag = n == 0 && (in(x + 1, z + 1, l) || in(x - 1, z + 1, l) || in(x + 1, z - 1, l) || in(x - 1, z - 1, l)); if (n == 0 && !diag) continue; if (l > 0 && top(x, z) >= ty) continue;
                boolean front = l == 0 && d == Dir.SOUTH && n == 1 && z + 1 == b.doorZ; int off = x - b.doorX; boolean doorway = front && (big ? Math.abs(off) <= 1 : off >= 0 && off <= dw), shop = front && o.kind.group == 1;
                if (pass == 0) { // posts
                    boolean p = diag || n > 1; if (!p && !doorway) { int sx = d.dx == 0 ? 1 : 0, sz = 1 - sx; boolean me = opening(x + d.dx, z + d.dz, l), a = opening(x + d.dx - sx, z + d.dz - sz, l), c = opening(x + d.dx + sx, z + d.dz + sz, l);
                        boolean shutter = false; for (int y = y0 + 1; y < ty; y++) if (!b.free(x, y, z)) shutter = true; if (front && (big ? Math.abs(off) == 2 : off == -1 || off == dw + 1)) p = true;
                        else if (!light && !me && !shutter && !shop && !posts.contains(Plan.key(x - sx, 0, z - sz)) && !posts.contains(Plan.key(x - 2 * sx, 0, z - 2 * sz))) { int run = 0; while (run < 5 && !posts.contains(Plan.key(x - run * sx, 0, z - run * sz)) && in(x + d.dx - run * sx, z + d.dz - run * sz, l)) run++; p = (a || c) && run >= 3 || run >= 5; if (p) { int ahead = 0; while (ahead < 3 && in(x + d.dx + ahead * sx, z + d.dz + ahead * sz, l) && !in(x + ahead * sx, z + ahead * sz, l)) ahead++; if (ahead < 3) p = false; } } }
                    if (p) { posts.add(Plan.key(x, 0, z)); for (int y = y0 + 1; y <= ty; y++) { String c = b.get(x, y, z); if (c == null || c.equals("air") || y < ty && (c.contains("trapdoor") || c.startsWith("potted") || c.contains("slab"))) b.set(x, y, z, l == 0 && y == 1 ? Style.mix(base, x, y, z) : log(post, "y")); } }
                    if (l == 0) { b.set(x, 0, z, Style.mix(base, x, 0, z)); b.foot(x, z); }
                } else if (pass == 1) { // beams and footing
                    boolean p = posts.contains(Plan.key(x, 0, z)); if (!p && n == 1 && (!light || top(x + d.dx, z + d.dz) == ty)) b.setIfEmpty(x, ty, z, log(beam, d.dx == 0 ? "x" : "z"));
                    if (l == 0 && !p && n == 1 && skirt && !doorway && !shop && b.free(x, 1, z)) b.set(x, 1, z, b.stairFamily + "_stairs[facing=" + d.id() + "]");
                } else if (arches && n == 1 && !posts.contains(Plan.key(x, 0, z)) && b.free(x, ty - 1, z) && !shop) for (int t = -1; t <= 1; t += 2) { // little arches between post and beam
                    int px = x + (d.dx == 0 ? t : 0), pz = z + (d.dx == 0 ? 0 : t); if (!posts.contains(Plan.key(px, 0, pz))) continue; Dir to = Dir.of(px - x, pz - z); b.set(x, ty - 1, z, frameWood + "_stairs[facing=" + to.id() + ",half=top]"); break; }
            }
        }
        // the frame's own shadow line under wide eaves
        if (o.detail > 3) { int ev = r.in(2, 3); for (int x = e[0] - 2; x <= e[2] + 2; x++) for (int z = e[1] - 2; z <= e[3] + 2; z++) for (Dir q : Dir.ALL) { int ix = x + 2 * q.dx, iz = z + 2 * q.dz, ty = top(ix, iz); if (ty == 0 || in(x + q.dx, z + q.dz, ty / H - 1) || in(x, z, 0) || out(ix, iz, ty / H - 1) != q.opposite() || Math.floorMod(q.dx == 0 ? x : z, ev) != 0) continue; if (b.free(x, ty, z) && !b.free(x, ty + 1, z)) b.set(x, ty, z, frameWood + "_stairs[facing=" + q.id() + ",half=top]"); } }
    }
    private boolean opening(int x, int z, int l) { for (int y = l * H + 1; y < (l + 1) * H; y++) { String v = b.get(x, y, z); if (v != null && (v.contains("pane") || v.contains("_door") || v.equals("iron_bars") || v.contains("fence"))) return true; } return false; }

    /** Extra layer for the two highest detail levels: depth on the walls, brackets, weathering, lanterns and clutter. */
    private void lavish() {
        boolean max = o.detail > 3, modern = st.name.equals("Modern"); String wood = Style.wood(fence) ? fence : null; String slabFam = modern ? null : trim;
        int[] q = ext(); int every = r.in(2, 3); boolean skirt = fo == 0 && !modern && r.chance(max ? .85 : .55), course = fo == 0 && !modern && (max || r.chance(.4)), brackets = fo == 0 && !modern; int lamps = max ? 5 : 3, pillarStep = r.in(3, 4); boolean pillars = fo == 0 && !modern && jetty == 0 && (max || r.chance(.5));
        for (int l = 0; l < maxF; l++) for (int x = q[0]; x <= q[2]; x++) for (int z = q[1]; z <= q[3]; z++) {
            if (!in(x, z, l)) continue; Dir d = out(x, z, l); if (d == null) continue; int ox = x + d.dx, oz = z + d.dz; boolean nearDoor = d == Dir.NORTH && Math.abs(x - b.doorX) <= 2 && z >= b.doorZ - 1 || Math.abs(ox - b.doorX) <= 2 && oz <= b.doorZ && oz >= b.doorZ - 4; int along = d.dx == 0 ? x : z; String in1 = d.opposite().id();
            if (l == 0 && !nearDoor && b.raise <= 1 && b.free(ox, 1, oz) && !b.isFoot(ox, oz)) {
                if (skirt && b.get(ox, 0, oz) == null) b.set(ox, 1, oz, "#plant:" + b.stairFamily + "_stairs[facing=" + in1 + "]");
                else if (r.chance(max ? .22 : .12)) b.set(ox, 1, oz, "#plant:" + clutter());
            }
            if (course && l > 0 && jetty == 0 && b.free(ox, l * H, oz) && !in(ox, oz, l - 1)) b.set(ox, l * H, oz, wood != null && max ? wood + "_trapdoor[facing=" + d.id() + ",open=false,half=top]" : trim + "_slab[type=top]");
            boolean topL = !in(x, z, l + 1); int ty = (l + 1) * H;
            // framed windows
            String cur = b.get(x, l * H + 2, z), wd = "[facing=" + d.id(); int wy0 = 0, wy1 = 0; for (int y = l * H + 1; y < ty; y++) { String v = b.get(x, y, z); if (v != null && (v.contains("pane") || v.endsWith("iron_bars"))) { if (wy0 == 0) wy0 = y; wy1 = y; } }
            if (wy0 > 0 && !modern && !(o.kind.group == 1 && d == Dir.NORTH && l == 0)) {
                if (wy0 > l * H + 1 && b.free(ox, wy0 - 1, oz) && b.free(ox, wy0, oz)) { b.set(ox, wy0 - 1, oz, wood != null ? wood + "_trapdoor" + wd + ",open=false,half=top]" : trim + "_slab[type=top]"); if (r.chance(max ? .75 : .4)) b.set(ox, wy0, oz, r.chance(.45) ? "potted_" + potted() : wy1 > wy0 ? leaf() : "potted_" + r.pick("fern", "azure_bluet", "red_tulip")); }
                if (wy1 + 1 <= ty && b.free(ox, wy1 + 1, oz)) b.set(ox, wy1 + 1, oz, trim + "_stairs[facing=" + in1 + "]");
                if (wood != null) for (int t = -1; t <= 1; t += 2) { int sx = x + (d.dx == 0 ? t : 0), sz = z + (d.dx == 0 ? 0 : t); String side = b.get(sx, wy0, sz); if (out(sx, sz, l) != d || side == null || side.contains("pane") || side.contains("door")) continue; for (int y = wy0; y <= wy1; y++) b.setIfEmpty(sx + d.dx, y, sz + d.dz, wood + "_trapdoor" + wd + ",open=true,half=bottom]"); }
            }
            // pillars that stand out from the wall
            if (pillars && l == 0 && !nearDoor && d != Dir.NORTH | o.kind.group != 1 && Math.floorMod(along - (d.dx == 0 ? q[0] : q[1]), pillarStep) == 0) {
                int hgt = 0; while (in(x, z, hgt / H) && hgt < maxF * H) hgt += H; boolean ok = true; for (int y = 1; y < hgt; y++) { String v = b.get(x, y, z); if (v == null || v.contains("pane") || v.contains("door") || !b.free(ox, y, oz) && !String.valueOf(b.get(ox, y, oz)).contains("trapdoor") && !String.valueOf(b.get(ox, y, oz)).startsWith("#plant")) ok = false; }
                if (ok && !b.free(ox, hgt, oz) || ok && maxF * H == hgt && wings.get(0).roof == FLAT) { for (int y = 2; y < hgt; y++) b.set(ox, y, oz, log(post, "y")); b.set(ox, 1, oz, Style.mix(base, ox, 1, oz)); b.set(ox, 0, oz, Style.mix(base, ox, 0, oz)); b.foot(ox, oz); continue; }
            }
            if (brackets && topL && Math.floorMod(along, every) == 0 && !b.free(ox, ty, oz) && b.free(ox, ty - 1, oz)) b.set(ox, ty - 1, oz, trim + "_stairs[facing=" + in1 + ",half=top]");
            if (!modern && r.chance(max ? .10 : .05) && st.name.matches("Plains|Taiga|Medieval|Elven|Swamp|Jungle|Castle|Gothic|Mediterranean|Pale garden") && !nearDoor) { int h = r.in(1, 3); for (int y = l * H + 1; y <= l * H + h; y++) { String wb = b.get(x, y, z); if (wb != null && !wb.contains("pane") && (l > 0 || y > 1)) b.setIfEmpty(ox, y, oz, leaf()); } }
        }
        if (!st.light.equals("sea_lantern")) for (Dir d : new Dir[]{Dir.NORTH, Dir.SOUTH, Dir.EAST, Dir.WEST}) for (Wing g : wings) { // bracket lanterns
            if (lamps <= 0 || g.dormer) break; int x = d.dx == 0 ? (r.chance(.5) ? g.x0 : g.x1) : d.dx > 0 ? g.x1 : g.x0, z = d.dz == 0 ? (r.chance(.5) ? g.z0 : g.z1) : d.dz > 0 ? g.z1 : g.z0, ox = x + d.dx, oz = z + d.dz;
            if (in(ox, oz, 0) || !b.free(ox, 3, oz) || !b.free(ox, 2, oz) || b.free(x, 3, z)) continue; b.set(ox, 3, oz, fence + "_fence"); b.set(ox, 2, oz, st.light + "[hanging=true]"); lamps--; }
    }
    private String clutter() { switch (r.i(8)) { case 0: return "barrel[facing=up]"; case 1: return Building.log(post, r.pick("x", "z")); case 2: return "composter"; case 3: return "hay_block[axis=y]"; case 4: return "potted_" + potted(); case 5: return "cauldron"; default: return leaf(); } }

    /** Front yard: bushes, flowers, fence. */
    private void garden() {
        int[] e = ext(); String[] fl = st.flowers.split(","); double dens = r.d(.1, .5) * new double[]{.2, .6, 1, 1.3, 1.6}[det()];
        boolean yard = o.kind.group == 0 && r.d() < new double[]{0, .3, .45, .7, .95}[det()] && o.kind != Kind.TOWNHOUSE; int m = 3;
        for (int x = e[0] - 1 - fo; x <= e[2] + 1 + fo; x++) for (int z = e[1] - 1 - fo; z <= e[3] + 1 + fo; z++) {
            if (in(x, z, 0) || b.isFoot(x, z) || Math.abs(x - b.doorX) <= 1 && z < b.doorZ) continue;
            boolean near = false; for (Dir d : Dir.ALL) if (in(x + d.dx, z + d.dz, 0) || b.isFoot(x + d.dx, z + d.dz)) near = true;
            if (near && r.chance(dens)) b.setIfNone(x, 1 - b.raise, z, "#plant:" + (r.chance(.25) ? leaf() : r.pick(fl)));
        }
        if (yard) {
            int x0 = e[0] - 2 - fo, x1 = e[2] + 2 + fo, z0 = Math.min(e[1], b.doorZ) - m;
            for (int x = x0; x <= x1; x++) yardPost(x, z0, x == b.doorX); 
            for (int z = z0 + 1; z <= e[1] + 1; z++) { yardPost(x0, z, false); yardPost(x1, z, false); }
            if (o.detail > 2) { // front garden: lamps by the gate, path and flower beds
                for (int t = -1; t <= 1; t += 2) { b.setIfNone(b.doorX + t, 2 - b.raise, z0, "#plant2:" + (st.light.equals("sea_lantern") ? "sea_lantern" : st.light)); }
                for (int x = x0 + 1; x < x1; x++) for (int z = z0 + 1; z < e[1]; z++) if (Math.abs(x - b.doorX) > 1 && !b.isFoot(x, z)) { double q = r.d(), k = o.detail > 3 ? 1.5 : 1; if (z == z0 + 1 && q < .5 * k) b.setIfNone(x, 1 - b.raise, z, "#plant:" + (o.detail > 3 && q < .2 ? leaf() : r.pick(fl))); else if (q < .16 * k) b.setIfNone(x, 1 - b.raise, z, "#plant:" + (q < .03 ? clutter() : r.pick(fl))); }
            }
        }
    }
    private void yardPost(int x, int z, boolean gate) { b.setIfNone(x, 1 - b.raise, z, "#plant:" + (gate ? fence + "_fence_gate[facing=north]" : fence + "_fence")); }
    private String leaf() { String t = r.pick(st.tree); return Trees.leaves(t) + "[persistent=true]"; }
}
