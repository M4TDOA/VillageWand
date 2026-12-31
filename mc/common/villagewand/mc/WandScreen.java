package villagewand.mc;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import villagewand.core.*;
import villagewand.core.Settings.K;

/** The wand menu: tools on the left, a big preview, and the few settings people change most. The rest is one page further. */
public final class WandScreen extends CompatScreen {
    private static final int W = 312, H = 222, SIDE = 84, MAIN = 98, WIDE = 206, SUB = 128, NARROW = 176;
    private static final String[] COUNT = {"", "Very few", "Few", "Normal", "Many", "Packed"}, SPEED = {"Off", "Fast", "Normal", "Slow"};
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "VillageWand preview"); t.setDaemon(true); return t; });
    private static final ExecutorService PICTURES = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "VillageWand pictures"); t.setDaemon(true); return t; });
    private static double yaw = .6;

    /** true while this menu is on screen */
    static boolean open;
    private Settings s; private final String before; private int x, y; private K picking; private boolean colors, grid, more;
    private final List<Object[]> icons = new ArrayList<>(); // item id, x, y
    private static final class Image { final int[] px; final int w, h; Image(int[] px, int w, int h) { this.px = px; this.w = w; this.h = h; } }
    private volatile Image ready; private Image shown; private volatile int wanted; private boolean loading;

    public WandScreen(String cfg) { super("Village Wand"); s = Settings.parse(cfg); before = cfg; }
    public static void open() { Minecraft mc = Minecraft.getInstance(); if (mc.player != null) Compat.setScreen(new WandScreen(Compat.getCfg(Wand.held(mc.player)))); }
    /** Opens a page directly. */
    void page(boolean colorPage, boolean gridPage, boolean morePage, K pick) { colors = colorPage; grid = gridPage; more = morePage; picking = pick; }

    // ------------------------------------------------------------ layout
    private boolean sub() { return picking != null || colors || grid || more; }
    private int px() { return x + (sub() ? 8 : MAIN); } private int py() { return y + (sub() ? 24 : 8); }
    private int pw() { return sub() ? 112 : WIDE; } private int ph() { return sub() ? 112 : 116; }

    @Override protected void build() {
        open = true;
        x = (width - W) / 2; y = (height - H) / 2; icons.clear(); thumbs.clear(); chosen = null; row = 0; right = false;
        if (sub()) {
            button("New look", x + 8, y + 140, 80, 20, () -> { s.reroll(); changed(false); }).setTooltip(tip("Rolls a new random variation")); arrows(x + 91, y + 140, 14, 20);
            if (picking != null) picker(); else if (colors) colors(); else if (grid) grid(); else more();
            button("Back", x + SUB, y + 194, 86, 20, this::back); button("Done", x + SUB + 90, y + 194, 86, 20, this::onClose);
        } else {
            for (int i = 0; i < Tool.MODES.length; i++) { final int m = i; Button b = button(PAD + Tool.MODES[i], x + 8, y + 8 + i * 26, SIDE, 24, () -> { s.set(K.MODE, m); changed(true); }); b.active = s.get(K.MODE) != i; icon("@" + Tool.MODES[i].toLowerCase(java.util.Locale.ROOT), x + 13, y + 12 + i * 26); }
            main(); int bx = x + MAIN, by = y + 194;
            button("New look", bx, by, 52, 20, () -> { s.reroll(); changed(false); }).setTooltip(tip("Rolls a new random variation"));
            button("Undo", bx + 55, by, 34, 20, () -> send("undo")).setTooltip(tip("Ctrl + Z")); button("Redo", bx + 92, by, 34, 20, () -> send("redo")).setTooltip(tip("Ctrl + Y"));
            Button m = button("More", bx + 129, by, 34, 20, () -> { more = true; changed(true); }); m.setTooltip(tip("More options for this tool")); m.active = s.get(K.MODE) != 6;
            button("Done", bx + 166, by, 40, 20, this::onClose); arrows(bx + WIDE - 34, y + 106, 15, 16);
        }
        draw();
    }
    private void back() { if (picking != null) picking = null; else { colors = false; grid = false; more = false; } changed(true); }
    private void arrows(int ax, int ay, int w, int h) { button("<", ax, ay, w, h, () -> turn(1)).setTooltip(tip("Turn the preview")); button(">", ax + w + 2, ay, w, h, () -> turn(-1)).setTooltip(tip("Turn the preview")); }
    private void turn(int d) { yaw += d * Math.PI / 4; draw(); }

    private int row; private boolean right;
    private int half() { return sub() ? 86 : 101; }
    private int rx() { return x + (sub() ? SUB : MAIN) + (right ? half() + 4 : 0); } private int ry() { return y + (sub() ? 24 : 128) + row * 22; }
    private void next() { if (right) { row++; right = false; } else right = true; }

    /** The six settings people change most. */
    private void main() {
        int m = s.get(K.MODE);
        switch (m) {
            case 0: pick(K.STYLE, "Style"); colorButton(); slide(K.V_RADIUS, "Size", v -> v + " blocks"); slide(K.V_DENSITY, "Houses", v -> COUNT[v]); slide(K.DETAIL, "Details", v -> Building.DETAILS[v]); toggle(K.V_WALLS, "Town wall"); break;
            case 1: case 2: case 3:
                pick(K.STYLE, "Style"); pick(m == 1 ? K.HOUSE : m == 2 ? K.SHOP : K.LANDMARK, "Type"); slide(K.SIZE, "Size", v -> Building.SIZES[v]); slide(K.DETAIL, "Details", v -> Building.DETAILS[v]); colorButton();
                if (m == 3) cycle(K.FACING, "Front", FRONT); else { button(PAD + "Grid: " + (s.on(K.GRID) ? "On" : "Off"), rx(), ry(), half(), 20, () -> { grid = true; changed(true); }).setTooltip(tip("Snap pieces together, join them and stack floors")); icon("@grid", rx() + 3, ry() + 2); next(); } break;
            case 4: pick(K.P_MAT, "Material"); slide(K.P_WIDTH, "Width", v -> v + " blocks"); slide(K.P_CURVE, "Curves", null); toggle(K.P_LAMPS, "Lamps"); toggle(K.P_CHAIN, "Keep going").setTooltip(tip("Each click continues from the last one")); startButton(); break;
            case 5: slide(K.R_WIDTH, "Width", v -> v + " blocks"); slide(K.R_DEPTH, "Depth", v -> v + " blocks"); slide(K.R_CURVE, "Curves", null); toggle(K.R_PLANTS, "Plants"); toggle(K.P_CHAIN, "Keep going").setTooltip(tip("Each click continues from the last one")); startButton(); break;
            case 6: pick(K.T_OP, "Brush"); if (s.get(K.T_OP) == 10) pick(K.T_PAINT, "Ground"); else pick(K.STYLE, "Style"); slide(K.T_RADIUS, "Radius", v -> v + " blocks"); slide(K.T_POWER, "Strength", null); break;
            default: pick(K.TREE, "Tree"); slide(K.TREE_SIZE, "Size", v -> Building.SIZES[v]); slide(K.TREE_COUNT, "Trees", null); slide(K.TREE_SPREAD, "Spread", v -> v + " blocks");
        }
    }
    private static final String[] FRONT = {"To me", "North", "East", "South", "West"};
    /** Everything else. */
    private void more() {
        int m = s.get(K.MODE);
        if (m == 0) { slide(K.V_HOUSE, "House", v -> Building.SIZES[v]); toggle(K.V_SHOPS, "Shops"); toggle(K.V_FARMS, "Farms"); toggle(K.V_TREES, "Trees"); toggle(K.V_PEOPLE, "Villagers"); toggle(K.V_MIX, "Mix styles"); }
        else if (m <= 3) { cycle(K.ROOF, "Roof", Building.ROOFS); slide(K.FLOORS, "Floors", v -> v == 0 ? "Auto" : "" + v); toggle(K.INTERIOR, "Furniture"); toggle(K.GARDEN, "Garden"); toggle(K.BLEND, "Fit ground").setTooltip(tip("Smooths the land around the building")); if (m < 3) cycle(K.FACING, "Front", FRONT); }
        else if (m == 4) { pick(K.STYLE, "Style"); toggle(K.P_SLABS, "Slabs").setTooltip(tip("Half steps on hills")); }
        else pick(K.STYLE, "Style");
        if (right) next();
        if (m <= 3 || m == 7) { wide("New look after each build: " + (s.on(K.REROLL) ? "On" : "Off"), () -> { s.set(K.REROLL, 1 - s.get(K.REROLL)); changed(true); }); }
        wide("Building animation: " + SPEED[s.get(K.ANIM)], () -> { s.set(K.ANIM, (s.get(K.ANIM) + 1) % 4); changed(true); });
        wide("Reset all options", () -> { Settings d = new Settings(); d.set(K.MODE, m); d.set(K.SEED, s.get(K.SEED)); s = d; changed(true); });
    }
    /** Grid building: pieces that snap, join and stack. */
    private void grid() {
        wide("Grid building: " + (s.on(K.GRID) ? "On" : "Off"), () -> { s.set(K.GRID, 1 - s.get(K.GRID)); changed(true); });
        wide("Click to: " + new String[]{"Add or stack", "Remove a piece", "Change the look"}[s.get(K.G_ACTION)], () -> { s.set(K.G_ACTION, (s.get(K.G_ACTION) + 1) % 3); changed(true); }).setTooltip(tip("Add: click the ground or a side to join a piece, or the top to stack a floor"));
slide(K.G_SIZE, "Piece", v -> v + " blocks"); slide(K.FLOORS, "Floors", v -> v <= 1 ? "1" : "" + v);
        for (int i = 0; i < 16; i++) { final int w = i % 4 + 1, d = i / 4 + 1; button("", x + SUB + (w - 1) * 18, y + 92 + (4 - d) * 18, 17, 17, () -> { s.set(K.G_WIDTH, w); s.set(K.G_DEPTH, d); changed(true); }).setTooltip(tip(w + " by " + d)); }
    }
    /** One button for each part of a building; the icon shows the current choice. */
    private void colors() {
        for (K k : K.values()) if (k.part != null) { button(PAD + k.part.label, rx(), ry(), half(), 20, () -> { picking = k; changed(true); }).setTooltip(tip(k.part.label + ": " + k.part.names[s.get(k)])); icon(current(k), rx() + 3, ry() + 2); next(); }
        if (right) next(); wide("Match the style", () -> { for (K k : K.values()) if (k.part != null) s.set(k, 0); changed(true); });
    }
    private void colorButton() { button(PAD + "Colors", rx(), ry(), half(), 20, () -> { colors = true; changed(true); }).setTooltip(tip("Choose the walls, roof, frame, door, windows and more")); icon("@colors", rx() + 3, ry() + 2); next(); }
    private void startButton() { Button b = button("Finish line", rx(), ry(), half(), 20, () -> { s.set(K.HAS, 0); send("finish"); changed(true); }); b.setTooltip(tip("Ends this line, so the next click starts a new one")); b.active = s.on(K.HAS); next(); }

    static String[] names(K k) {
        if (k.part != null) return k.part.names;
        switch (k) {
            case STYLE: { String[] a = new String[Style.ALL.length]; for (int i = 0; i < a.length; i++) a[i] = Style.ALL[i].name; return a; }
            case HOUSE: return kinds(0, true); case SHOP: return kinds(1, true); case LANDMARK: return kinds(2, true);
            case P_MAT: return Routes.PATHS; case T_OP: return Terrain.OPS; case T_PAINT: return Terrain.PAINT; default: return Trees.LABELS;
        }
    }
    static String[] iconsOf(K k) {
        if (k.part != null) return k.part.icons;
        switch (k) {
            case STYLE: { String[] a = new String[Style.ALL.length]; for (int i = 0; i < a.length; i++) a[i] = Style.ALL[i].icon; return a; }
            case HOUSE: return kinds(0, false); case SHOP: return kinds(1, false); case LANDMARK: return kinds(2, false);
            case P_MAT: return Routes.PATH_ICONS; case T_OP: return Terrain.OP_ICONS; case T_PAINT: return Terrain.PAINT_ICONS; default: return Trees.ICONS;
        }
    }
    private static String[] kinds(int g, boolean label) { Kind[] k = Kind.group(g); String[] a = new String[k.length + 1]; a[0] = label ? "Random" : "@dice"; for (int i = 0; i < k.length; i++) a[i + 1] = label ? k[i].label : k[i].icon; return a; }

    /** What a button shows for the current choice; "match style" shows the block the style uses. */
    private String current(K k) {
        int v = s.get(k); if (v > 0 || k == K.STYLE) return k == K.T_OP ? "@brush" + v : k == K.HOUSE ? "@house" : k == K.TREE ? "@trees" : iconsOf(k)[v]; Style t = Style.ALL[s.get(K.STYLE)];
        if (k.part == null) return k == K.TREE ? "@trees" : k == K.P_MAT ? first(t.path) : k == K.T_OP ? "@brush0" : k == K.T_PAINT ? t.ground : "@dice";
        switch (k.part) {
            case WALL: return first(t.wall); case ROOF: return first(t.roof) + "_stairs"; case FRAME: return first(t.post); case TRIM: return first(t.fence) + "_fence";
            case DOOR: return first(t.door) + "_door"; case GLASS: return first(t.pane).equals("air") ? "glass_pane" : first(t.pane); case BASE: return first(t.base); default: return t.colors.split(",")[0] + "_wool";
        }
    }
    private static String first(String[] options) { return options[0].split(",")[0]; }

    /** Pictures of the results for styles, types, trees and brushes; blocks for materials. */
    private void picker() {
        String[] n = names(picking), ic = iconsOf(picking); final K k = picking; boolean pictures = k == K.STYLE || k == K.HOUSE || k == K.SHOP || k == K.LANDMARK || k == K.TREE;
        if (k == K.T_OP) { for (int i = 0; i < n.length; i++) { final int v = i; Button b = button(PAD + n[i], rx(), ry(), half(), 20, () -> { s.set(k, v); picking = null; changed(true); }); b.active = s.get(k) != i; icon("@brush" + i, rx() + 3, ry() + 2); next(); } return; }
        int from = k == K.STYLE ? 0 : 1, top = y + 24;
        if (from == 1) { boolean type = k == K.HOUSE || k == K.SHOP || k == K.LANDMARK; Button b = button(type ? PAD + "Random" : "Match the style", x + SUB, top, NARROW, 20, () -> { s.set(k, 0); picking = null; changed(true); }); b.active = s.get(k) != 0; if (type) icon("@dice", x + SUB + 3, top + 2); top += 23; }
        int count = n.length - from, cols = !pictures ? 7 : count > 14 ? 5 : 4, bw = !pictures ? 24 : cols == 5 ? 34 : 43, bh = !pictures ? 22 : 35; thumbs.clear();
        for (int i = 0; i < count; i++) {
            final int v = i + from; int bx = x + SUB + i % cols * (bw + 1), by = top + i / cols * (bh + 1); Button b = button("", bx, by, bw, bh, () -> { s.set(k, v); picking = null; changed(true); });
            boolean has = k.part == null || Gfx.has(ic[v]); b.setTooltip(tip(has ? n[v] : n[v] + " is not in this Minecraft version")); b.active = has && s.get(k) != v; if (s.get(k) == v) chosen = new int[]{bx, by, bw, bh};
            if (pictures) { thumbs.add(new int[]{bx + 2, by + 2, i}); if (k == K.SHOP) icon(ic[v], bx + bw - 18, by + bh - 18); } else icon(ic[v], bx + 4, by + 3);
        }
        if (pictures) pictures(k, from, count, bw - 4, bh - 4);
    }
    private final List<int[]> thumbs = new ArrayList<>(); private int[] chosen; private volatile Image sheet; private int tw, th, sheetH; private boolean sheetUp; private volatile int batch;
    private void pictures(final K k, final int from, final int count, int w, int h) {
        tw = w; th = h; sheet = null; sheetUp = false; sheetH = h * 2 * count; final int pw = w * 2, ph = h * 2, n = ++batch; final Settings base = Settings.parse(s.toString()); final int[] all = new int[pw * ph * count];
        for (int i = 0; i < count; i++) { final int at = i; PICTURES.submit(() -> {
            if (n != batch || picking != k) return; Settings c = Settings.parse(base.toString()); c.set(k, at + from); c.set(K.GRID, 0); if (k == K.STYLE && c.get(K.MODE) != 7) { c.set(K.MODE, 1); c.set(K.HOUSE, 2); c.set(K.SIZE, 2); }
            if (k == K.TREE) c.set(K.TREE_COUNT, 1);
            try { System.arraycopy(Preview.draw(c, pw, ph, .6), 0, all, pw * ph * at, pw * ph); } catch (Throwable t) { t.printStackTrace(); } if (n == batch) sheet = new Image(all.clone(), pw, ph * count); }); }
    }

    // ------------------------------------------------------------ widgets
    /** moves centered text to the right of a button's icon */
    private static final String PAD = "    ";
    private static Tooltip tip(String t) { return Tooltip.create(Component.literal(t)); }
    private void icon(String id, int ix, int iy) { icons.add(new Object[]{id, ix, iy}); }
    private Button button(String t, int bx, int by, int w, int h, Runnable r) { Button b = Button.builder(Component.literal(t), q -> r.run()).bounds(bx, by, w, h).build(); add(b); return b; }
    /** "Name: value", or only the value when there is no room for both next to the icon. */
    private String fit(String name, String value, int w) { String t = name + ": " + value; return font.width(t) > w - 26 ? value : t; }
    private void pick(K k, String label) { String v = names(k)[s.get(k)]; button(PAD + fit(label, v, half()), rx(), ry(), half(), 20, () -> { picking = k; changed(true); }).setTooltip(tip(label + ": " + v)); icon(current(k), rx() + 3, ry() + 2); next(); }
    private Button toggle(K k, String label) { Button b = button(label + ": " + (s.on(k) ? "On" : "Off"), rx(), ry(), half(), 20, () -> { s.set(k, 1 - s.get(k)); changed(true); }); next(); return b; }
    private Button wide(String label, Runnable r) { Button b = button(label, rx(), ry(), NARROW, 20, r); row++; return b; }
    private void cycle(K k, String label, String[] v) { button(label + ": " + v[s.get(k)], rx(), ry(), half(), 20, () -> { s.set(k, s.get(k) >= k.max ? k.min : s.get(k) + 1); changed(true); }); next(); }
    private void slide(K k, String label, IntFunction<String> f) { add(new Slide(rx(), ry(), half(), k, label, f)); next(); }

    private final class Slide extends AbstractSliderButton {
        private final K k; private final String label; private final IntFunction<String> f;
        Slide(int x, int y, int w, K k, String label, IntFunction<String> f) { super(x, y, w, 20, Component.empty(), (s.get(k) - k.min) / (double) (k.max - k.min)); this.k = k; this.label = label; this.f = f; updateMessage(); }
        @Override protected void updateMessage() { int v = s.get(k); setMessage(Component.literal(label + ": " + (f == null ? "" + v : f.apply(v)))); }
        @Override protected void applyValue() { int v = k.min + (int) Math.round(value * (k.max - k.min)); if (v != s.get(k)) { s.set(k, v); draw(); } }
    }

    private void changed(boolean rebuild) { if (rebuild) rebuildWidgets(); else draw(); }
    private void send(String c) { Compat.command(Wand.ID + " " + c); }
    @Override public void removed() { open = false; if (!s.toString().equals(before)) send("cfg " + s); }
    @Override public boolean isPauseScreen() { return false; }

    // ------------------------------------------------------------ drawing
    private void draw() {
        final int n = ++wanted, w = pw() * 2, h = ph() * 2; final Settings c = Settings.parse(s.toString()); final double a = yaw; loading = true;
        WORKER.submit(() -> { if (n != wanted) return; try { int[] px = Preview.draw(c, w, h, a); if (n == wanted) ready = new Image(px, w, h); } catch (Throwable t) { t.printStackTrace(); } });
    }
    private String title() {
        if (picking != null) return (picking.part != null ? picking.part.label : picking == K.STYLE ? "Style" : picking == K.T_OP ? "Brush" : picking == K.TREE ? "Tree" : picking == K.P_MAT ? "Material" : picking == K.T_PAINT ? "Ground" : "Type") + ": " + names(picking)[s.get(picking)];
        return colors ? "Colors" : grid ? "Grid building" : Tool.MODES[s.get(K.MODE)] + " options";
    }
    @Override protected void back(Gfx g) {
        Image i = ready; if (i != null) { ready = null; loading = false; shown = i; Gfx.upload("preview", i.px, i.w, i.h); }
        Image t = sheet; if (t != null) { sheet = null; sheetUp = true; Gfx.upload("pictures", t.px, t.w, t.h); }
        int a = px(), b = py(), w = pw(), h = ph();
        g.fill(x - 1, y - 1, x + W + 1, y + H + 1, 0xFF0B0B0C); g.fill(x, y, x + W, y + H, 0xFF48494A); g.fill(x + 1, y + 1, x + W - 1, y + H - 1, 0xFF242526);
        g.fill(a - 1, b - 1, a + w + 1, b + h + 1, 0xFF0B0B0C); for (int k = 0; k < h; k += 4) g.fill(a, b + k, a + w, Math.min(b + h, b + k + 4), sky(k / (double) h));
        if (shown != null && shown.w == w * 2 && shown.h == h * 2) g.image("preview", a, b, w, h, 0, 0, shown.w, shown.h, shown.w, shown.h);
        if (loading) g.text("Drawing...", a + 5, b + 5, 0xFFFFFFFF, true);
        if (sub()) g.text(title(), x + 9, y + 10, 0xFFFFFFFF, true);
        else g.fill(x + 5, y + 8 + s.get(K.MODE) * 26, x + 7, y + 32 + s.get(K.MODE) * 26, 0xFFFFFFFF);
    }
    private static int sky(double t) { return 0xFF000000 | (int) (110 + 90 * t) << 16 | (int) (160 + 60 * t) << 8 | (int) (225 + 20 * t); }
    @Override protected void front(Gfx g) {
        for (int[] t : thumbs) { for (int k = 0; k < th; k += 4) g.fill(t[0], t[1] + k, t[0] + tw, t[1] + Math.min(th, k + 4), sky(k / (double) th)); if (sheetUp) g.image("pictures", t[0], t[1], tw, th, 0, t[2] * th * 2, tw * 2, th * 2, tw * 2, sheetH); }
        for (Object[] i : icons) { String id = (String) i[0]; if (id.startsWith("@")) Icons.draw(g, id, (Integer) i[1], (Integer) i[2]); else g.item(id, (Integer) i[1], (Integer) i[2]); }
        if (chosen != null) frame(g, chosen[0], chosen[1], chosen[2], chosen[3], 0xFFFFFFFF);
        if (grid && picking == null) map(g);
    }
    private static void frame(Gfx g, int x, int y, int w, int h, int c) { g.fill(x, y, x + w, y + 1, c); g.fill(x, y + h - 1, x + w, y + h, c); g.fill(x, y, x + 1, y + h, c); g.fill(x + w - 1, y, x + w, y + h, c); }
    /** Top view of the grid: the squares one click fills, seen from where you stand. */
    private void map(Gfx g) {
        int a = x + SUB, b = y + 92, w = s.get(K.G_WIDTH), d = s.get(K.G_DEPTH), n = s.get(K.G_SIZE), act = s.get(K.G_ACTION), c = act == 0 ? 0xFFF0893A : act == 1 ? 0xFFE04040 : 0xFF4C9BE8; if (act != 0) { w = 1; d = 1; }
        for (int i = 0; i < 16; i++) { int cx = a + i % 4 * 18, cy = b + (3 - i / 4) * 18; boolean on = i % 4 < w && i / 4 < d; g.fill(cx, cy, cx + 17, cy + 17, on ? c : 0xFF35373A); g.fill(cx + 1, cy + 1, cx + 16, cy + 16, on ? (c & 0xFEFEFE) >> 1 | 0xFF000000 : 0xFF2B2D30); }
        int face = s.get(K.FACING), mx = a + w * 9 - 1; if (face == 0) for (int k = 0; k < 4; k++) g.fill(mx - k, b + 73 + k, mx + k + 1, b + 74 + k, 0xFFFFFFFF); // the front door faces you
        int tx = a + 80; g.text(act == 0 ? "One click" : act == 1 ? "Removes" : "Changes", tx, b + 4, 0xFFB8BBBF, false); g.text(act == 0 ? w * n + " x " + d * n + " blocks" : "one piece", tx, b + 15, 0xFFFFFFFF, false); if (act == 0) { g.text("Pick squares to", tx, b + 34, 0xFFB8BBBF, false); g.text("change the size", tx, b + 45, 0xFFB8BBBF, false); }
        g.text(face == 0 ? "Front: to me" : "Front: " + FRONT[face], tx, b + 71, 0xFFB8BBBF, false);
    }
}
