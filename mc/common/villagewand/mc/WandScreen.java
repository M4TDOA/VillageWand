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

/** The wand menu: an inventory style panel built from vanilla buttons and sliders. */
public final class WandScreen extends CompatScreen {
    private static final int W = 312, H = 224, IMG = 104, RES = 208;
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "VillageWand preview"); t.setDaemon(true); return t; });
    private static double yaw = .6;

    private final Settings s; private final String before; private int x, y; private K picking; private boolean colors, grid;
    private final List<Object[]> icons = new ArrayList<>(); // item id, x, y
    private volatile int[] ready; private volatile int wanted; private boolean loading;

    public WandScreen(String cfg) { super("Village Wand"); s = Settings.parse(cfg); before = cfg; }
    public static void open() { Minecraft mc = Minecraft.getInstance(); if (mc.player != null) Compat.setScreen(new WandScreen(Compat.getCfg(Wand.held(mc.player)))); }
    /** Opens a page directly. */
    void page(boolean colorPage, boolean gridPage, K pick) { colors = colorPage; grid = gridPage; picking = pick; }

    // ------------------------------------------------------------ layout
    @Override protected void build() {
        x = (width - W) / 2; y = (height - H) / 2; icons.clear();
        for (int i = 0; i < Tool.MODES.length; i++) {
            final int m = i; Button b = button("", x + 8 + i * 37, y + 7, 36, 20, () -> { s.set(K.MODE, m); picking = null; colors = false; grid = false; changed(true); }); b.setTooltip(tip(Tool.MODES[i])); b.active = s.get(K.MODE) != i; icons.add(new Object[]{Tool.MODE_ICONS[i], x + 18 + i * 37, y + 9});
        }
        button("New look", x + 8, y + 150, 66, 20, () -> { s.reroll(); changed(false); }).setTooltip(tip("Rolls a new random variation"));
        button("Turn", x + 76, y + 150, 36, 20, () -> { yaw += Math.PI / 4; draw(); }).setTooltip(tip("Turns the preview"));
        button("Undo", x + 8, y + 172, 51, 20, () -> send("undo")); button("Redo", x + 61, y + 172, 51, 20, () -> send("redo"));
        button("Animation: " + new String[]{"Off", "Fast", "Normal", "Slow"}[s.get(K.ANIM)], x + 8, y + 197, 104, 20, () -> { s.set(K.ANIM, (s.get(K.ANIM) + 1) % 4); changed(true); }).setTooltip(tip("Watch buildings go up block by block"));
        button("Done", x + 120, y + 197, 184, 20, this::onClose);
        if (picking != null) picker(); else if (colors) colors(); else if (grid) grid(); else options();
        draw();
    }
    private int row; private boolean right;
    private int rx() { return x + 120 + (right ? 93 : 0); } private int ry() { return y + 42 + row * 22; }
    private void half() { if (right) { row++; right = false; } else right = true; }
    private void full() { if (right) { row++; right = false; } }

    private void options() {
        row = 0; right = false; int m = s.get(K.MODE);
        if (m <= 3) { // style and, next to it, the materials page
            button(fit("Style", Style.ALL[s.get(K.STYLE)].name, 130), rx(), ry(), 130, 20, () -> { picking = K.STYLE; changed(true); }).setTooltip(tip("Style")); icons.add(new Object[]{Style.ALL[s.get(K.STYLE)].icon, rx() + 3, ry() + 2});
            button("Colors", rx() + 132, ry(), 52, 20, () -> { colors = true; changed(true); }).setTooltip(tip("Choose the walls, roof, frame, door, windows and more")); row++;
        } else pick(K.STYLE, "Style");
        switch (m) {
            case 0:
                slide(K.V_RADIUS, "Radius", null, false); slide(K.DETAIL, "Details", v -> Building.DETAILS[v], false); slide(K.V_DENSITY, "Density", null, false); slide(K.V_HOUSE, "Houses", v -> Building.SIZES[v], false);
                toggle(K.V_SHOPS, "Shops"); toggle(K.V_FARMS, "Farms"); toggle(K.V_TREES, "Trees"); toggle(K.V_WALLS, "Walls"); toggle(K.V_MIX, "Mix styles"); toggle(K.V_PEOPLE, "Villagers"); toggleWide(K.REROLL, "New look each time"); break;
            case 1: case 2: case 3:
                pick(m == 1 ? K.HOUSE : m == 2 ? K.SHOP : K.LANDMARK, "Type"); slide(K.SIZE, "Size", v -> Building.SIZES[v], false); slide(K.DETAIL, "Details", v -> Building.DETAILS[v], false); cycle(K.ROOF, "Roof", Building.ROOFS); slide(K.FLOORS, "Floors", v -> v == 0 ? "Auto" : "" + v, false);
                cycle(K.FACING, "Front", new String[]{"To me", "North", "East", "South", "West"}); toggle(K.INTERIOR, "Furniture"); toggle(K.GARDEN, "Garden"); toggle(K.BLEND, "Fit ground"); full();
                if (m == 3) toggleWide(K.REROLL, "New look each time");
                else { toggle(K.REROLL, "Auto look"); button("Grid: " + (s.on(K.GRID) ? "On" : "Off"), rx(), ry(), 91, 20, () -> { grid = true; changed(true); }).setTooltip(tip("Snap pieces together, join them and stack storeys")); half(); }
                break;
            case 4: pick(K.P_MAT, "Material"); slide(K.P_WIDTH, "Width", null, true); slide(K.P_CURVE, "Curves", null, true); toggle(K.P_LAMPS, "Lamps"); toggle(K.P_SLABS, "Slabs on hills"); toggle(K.P_CHAIN, "Keep going"); start(); break;
            case 5: slide(K.R_WIDTH, "Width", null, true); slide(K.R_DEPTH, "Depth", null, true); slide(K.R_CURVE, "Curves", null, true); toggle(K.R_PLANTS, "Plants"); toggle(K.P_CHAIN, "Keep going"); start(); break;
            case 6: pick(K.T_OP, "Brush"); slide(K.T_RADIUS, "Radius", null, true); slide(K.T_POWER, "Strength", null, true); if (s.get(K.T_OP) == 10) pick(K.T_PAINT, "Paint"); break;
            default: pick(K.TREE, "Tree"); slide(K.TREE_SIZE, "Size", v -> Building.SIZES[v], true); slide(K.TREE_COUNT, "Amount", null, true); slide(K.TREE_SPREAD, "Spread", v -> v + " blocks", true); toggleWide(K.REROLL, "New look each time");
        }
    }
    /** Grid building: pieces that snap, join and stack. */
    private void grid() {
        row = 0; right = false; toggleWide(K.GRID, "Grid building"); slide(K.G_SIZE, "Piece size", v -> v + " blocks", true); slide(K.G_WIDTH, "Pieces wide", null, false); slide(K.G_DEPTH, "Deep", null, false); slide(K.FLOORS, "Floors", v -> v <= 1 ? "1" : "" + v, true);
        button("Right-click: " + new String[]{"Add or stack", "Remove a piece", "Change the look"}[s.get(K.G_ACTION)], rx(), ry(), 184, 20, () -> { s.set(K.G_ACTION, (s.get(K.G_ACTION) + 1) % 3); changed(true); }).setTooltip(tip("Add: click the ground or a side to join a piece, or the top to stack a storey"));
        button("Back", x + 120, y + 172, 184, 20, () -> { grid = false; changed(true); });
    }
    /** One button for each part of a building; the icon shows the current choice. */
    private void colors() {
        row = 0; right = false;
        for (K k : K.values()) if (k.part != null) {
            Button b = button(k.part.label, rx(), ry(), 91, 20, () -> { picking = k; changed(true); }); b.setTooltip(tip(k.part.label + ": " + k.part.names[s.get(k)])); icons.add(new Object[]{k.part.icons[s.get(k)], rx() + 3, ry() + 2}); half();
        }
        full(); button("Match style for all", rx(), ry(), 184, 20, () -> { for (K k : K.values()) if (k.part != null) s.set(k, 0); changed(true); }); 
        button("Back", x + 120, y + 172, 184, 20, () -> { colors = false; changed(true); });
    }
    private void start() { Button b = button("Clear start", rx(), ry(), 91, 20, () -> { s.set(K.HAS, 0); changed(true); }); b.active = s.on(K.HAS); half(); }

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
    private static String[] kinds(int g, boolean label) { Kind[] k = Kind.group(g); String[] a = new String[k.length + 1]; a[0] = label ? "Random" : "compass"; for (int i = 0; i < k.length; i++) a[i + 1] = label ? k[i].label : k[i].icon; return a; }

    /** Grid of item buttons, like the creative inventory. */
    private void picker() {
        String[] n = names(picking), ic = iconsOf(picking); final K k = picking;
        for (int i = 0; i < n.length; i++) { final int v = i; int bx = x + 120 + i % 7 * 26, by = y + 42 + i / 7 * 24; Button b = button("", bx, by, 25, 22, () -> { s.set(k, v); picking = null; changed(true); }); boolean has = k.part == null || i == 0 || Gfx.has(ic[i]); b.setTooltip(tip(has ? n[i] : n[i] + " is not in this Minecraft version")); b.active = has && s.get(k) != i; icons.add(new Object[]{ic[i], bx + 4, by + 3}); }
        button("Back", x + 120, y + 172, 184, 20, () -> { picking = null; changed(true); });
    }

    // ------------------------------------------------------------ widgets
    private static Tooltip tip(String t) { return Tooltip.create(Component.literal(t)); }
    private Button button(String t, int bx, int by, int w, int h, Runnable r) { Button b = Button.builder(Component.literal(t), q -> r.run()).bounds(bx, by, w, h).build(); add(b); return b; }
    /** "Name: value", or only the value when the icon would cover the text. */
    private String fit(String name, String value, int w) { String t = name + ": " + value; return font.width(t) > w - 44 ? value : t; }
    private void pick(K k, String label) { full(); button(fit(label, names(k)[s.get(k)], 184), rx(), ry(), 184, 20, () -> { picking = k; changed(true); }); icons.add(new Object[]{iconsOf(k)[s.get(k)], rx() + 3, ry() + 2}); row++; }
    private void toggle(K k, String label) { button(label + ": " + (s.on(k) ? "On" : "Off"), rx(), ry(), 91, 20, () -> { s.set(k, 1 - s.get(k)); changed(true); }); half(); }
    private void toggleWide(K k, String label) { full(); button(label + ": " + (s.on(k) ? "On" : "Off"), rx(), ry(), 184, 20, () -> { s.set(k, 1 - s.get(k)); changed(true); }); row++; }
    private void cycle(K k, String label, String[] v) { button(label + ": " + v[s.get(k)], rx(), ry(), 91, 20, () -> { s.set(k, s.get(k) >= k.max ? k.min : s.get(k) + 1); changed(true); }); half(); }
    private void slide(K k, String label, IntFunction<String> f, boolean wide) { if (wide) full(); add(new Slide(rx(), ry(), wide ? 184 : 91, k, label, f)); if (wide) row++; else half(); }

    private final class Slide extends AbstractSliderButton {
        private final K k; private final String label; private final IntFunction<String> f;
        Slide(int x, int y, int w, K k, String label, IntFunction<String> f) { super(x, y, w, 20, Component.empty(), (s.get(k) - k.min) / (double) (k.max - k.min)); this.k = k; this.label = label; this.f = f; updateMessage(); }
        @Override protected void updateMessage() { int v = s.get(k); setMessage(Component.literal(label + ": " + (f == null ? "" + v : f.apply(v)))); }
        @Override protected void applyValue() { int v = k.min + (int) Math.round(value * (k.max - k.min)); if (v != s.get(k)) { s.set(k, v); draw(); } }
    }

    private void changed(boolean rebuild) { if (rebuild) rebuildWidgets(); else draw(); }
    private void send(String c) { Compat.command(Wand.ID + " " + c); }
    @Override public void removed() { if (!s.toString().equals(before)) send("cfg " + s); }
    @Override public boolean isPauseScreen() { return false; }

    // ------------------------------------------------------------ drawing
    private void draw() {
        final int n = ++wanted; final Settings c = Settings.parse(s.toString()); final double a = yaw; loading = true;
        WORKER.submit(() -> { if (n != wanted) return; try { int[] px = Preview.draw(c, RES, RES, a); if (n == wanted) ready = px; } catch (Throwable t) { t.printStackTrace(); } });
    }
    @Override protected void back(Gfx g) {
        int[] px = ready; if (px != null) { ready = null; loading = false; Gfx.upload(px, RES, RES); }
        panel(g, x, y, W, H); slot(g, x + 8, y + 42, IMG, IMG); 
        g.fill(x + 9, y + 43, x + 8 + IMG - 1, y + 42 + IMG - 1, 0xFF8FB4DC); if (Gfx.hasImage()) g.image(x + 9, y + 43, IMG - 2, IMG - 2);
        g.text(picking != null && picking.part != null ? picking.part.label : picking == null && colors ? "Colors and materials" : picking == null && grid ? "Grid building" : picking != null ? "Choose " + (picking == K.STYLE ? "a style" : picking == K.T_OP ? "a brush" : picking == K.TREE ? "a tree" : picking == K.P_MAT ? "a material" : picking == K.T_PAINT ? "a ground" : "a type") : Tool.MODES[s.get(K.MODE)], x + 121, y + 31, 0xFF404040, false);
        g.text(loading ? "Drawing..." : "Preview", x + 9, y + 31, 0xFF404040, false);
    }
    @Override protected void front(Gfx g) { for (Object[] i : icons) g.item((String) i[0], (Integer) i[1], (Integer) i[2]); }

    /** Same bevel as the vanilla container background. */
    private static void panel(Gfx g, int x, int y, int w, int h) {
        g.fill(x + 2, y, x + w - 3, y + 1, 0xFF000000); g.fill(x + 3, y + h - 1, x + w - 2, y + h, 0xFF000000); g.fill(x, y + 2, x + 1, y + h - 3, 0xFF000000); g.fill(x + w - 1, y + 3, x + w, y + h - 2, 0xFF000000);
        g.fill(x + 1, y + 1, x + 2, y + 2, 0xFF000000); g.fill(x + w - 3, y + 1, x + w - 2, y + 2, 0xFF000000); g.fill(x + w - 2, y + 2, x + w - 1, y + 3, 0xFF000000); g.fill(x + 1, y + h - 3, x + 2, y + h - 2, 0xFF000000); g.fill(x + 2, y + h - 2, x + 3, y + h - 1, 0xFF000000); g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, 0xFF000000);
        g.fill(x + 2, y + 1, x + w - 3, y + 3, 0xFFFFFFFF); g.fill(x + 1, y + 2, x + 3, y + h - 3, 0xFFFFFFFF); g.fill(x + 3, y + h - 3, x + w - 2, y + h - 1, 0xFF555555); g.fill(x + w - 3, y + 3, x + w - 1, y + h - 2, 0xFF555555);
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xFFC6C6C6); g.fill(x + 3, y + 3, x + 4, y + 4, 0xFFFFFFFF); g.fill(x + w - 3, y + 2, x + w - 2, y + 3, 0xFFC6C6C6); g.fill(x + 2, y + h - 3, x + 3, y + h - 2, 0xFFC6C6C6);
    }
    private static void slot(Gfx g, int x, int y, int w, int h) { g.fill(x, y, x + w, y + h, 0xFF8B8B8B); g.fill(x, y, x + w - 1, y + 1, 0xFF373737); g.fill(x, y, x + 1, y + h - 1, 0xFF373737); g.fill(x + 1, y + h - 1, x + w, y + h, 0xFFFFFFFF); g.fill(x + w - 1, y + 1, x + w, y + h, 0xFFFFFFFF); }
}
