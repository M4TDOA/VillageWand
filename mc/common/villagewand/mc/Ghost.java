package villagewand.mc;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import villagewand.core.Blueprint;
import villagewand.core.Building;
import villagewand.core.Dir;
import villagewand.core.Placer;
import villagewand.core.Plan;
import villagewand.core.Settings;
import villagewand.core.Settings.K;
import villagewand.core.Tool;

/** Particle outline of what the next click will build. Client only. */
public final class Ghost {
    private Ghost() {}
    private static String key = ""; private static Blueprint print; private static int time; private static boolean holding;

    public static void tick() {
        Hook.client(); Minecraft mc = Minecraft.getInstance(); LocalPlayer p = mc.player; if (p == null || mc.level == null) return; keys(mc, p); arrows(mc, p); draw(mc, p); if (++time % 5 != 0) return;
        if (Wand.quiet > 0) { Wand.quiet -= 5; return; }
        ItemStack st = Wand.held(p); boolean now = !st.isEmpty() && Wand.allowed(p);
        if (now && !holding) Compat.overlay(p, "Right-click to build, sneak + right-click for the menu"); holding = now; if (!now) return; BlockHitResult hit = Wand.look(p); if (hit == null) return;
        Settings s = Settings.parse(Compat.getCfg(st)); int m = s.get(K.MODE); BlockPos at = hit.getBlockPos(); Level l = mc.level; double y = at.getY() + 1.15;
        if (Tool.onGrid(s)) grid(l, s, p, at, hit.getDirection());
        else if (m >= 1 && m <= 3) {
            String k = s.toString(); if (!k.equals(key)) { key = k; print = Building.generate(Tool.building(s)); }
            Dir f = Tool.facing(s, Wand.dir(p)); List<int[]> cells = Placer.cells(print, at.getX(), at.getZ(), f); java.util.HashSet<Long> set = new java.util.HashSet<>(); for (int[] c : cells) set.add(Plan.key(c[0], 0, c[1]));
            int top = Math.min(40, print.bounds(false)[4]); Plan w = new Plan(new WorldAdapter(l));
            for (int[] c : cells) for (Dir d : Dir.ALL) if (!set.contains(Plan.key(c[0] + d.dx, 0, c[1] + d.dz))) {
                int g = w.ground(c[0], c[1], at.getY()); double px = c[0] + .5 + d.dx * .5, pz = c[1] + .5 + d.dz * .5; dot(l, LINE, px, Math.max(g, at.getY()) + 1.15, pz);
                Dir e = d.turn(1); if (!set.contains(Plan.key(c[0] + e.dx, 0, c[1] + e.dz))) for (int h = 1; h <= top; h += 2) dot(l, LINE, c[0] + .5 + (d.dx + e.dx) * .5, y + h, c[1] + .5 + (d.dz + e.dz) * .5);
            }
            for (int i = 0; i < 3; i++) dot(l, PICK, at.getX() + .5 + f.dx * i * .6, y, at.getZ() + .5 + f.dz * i * .6); // front door
        } else if (m == 4 || m == 5) {
            ring(l, at, m == 4 ? s.get(K.P_WIDTH) / 2.0 : s.get(K.R_WIDTH) / 2.0, y);
            if (s.on(K.HAS)) { double dx = at.getX() - s.get(K.PX), dz = at.getZ() - s.get(K.PZ), dy = at.getY() - s.get(K.PY), len = Math.hypot(dx, dz); if (len < 256) for (double t = 0; t < len; t += 1.5) dot(l, LINE, s.get(K.PX) + .5 + dx * t / len, s.get(K.PY) + 1.6 + dy * t / len, s.get(K.PZ) + .5 + dz * t / len); }
        } else ring(l, at, m == 0 ? s.get(K.V_RADIUS) : m == 6 ? s.get(K.T_RADIUS) : s.get(K.TREE_COUNT) == 1 ? 1 : s.get(K.TREE_SPREAD), y);
    }
    private static int last; static int undos;
    /** Ctrl+Z and Ctrl+Y while the wand is in hand, in the world or in the wand menu. */
    private static void keys(Minecraft mc, LocalPlayer p) {
        int k = Compat.shortcut(); if (k == last) return; last = k; if (k == 0 || !mc.mouseHandler.isMouseGrabbed() && !WandScreen.open) return;
        if (Wand.held(p).isEmpty() || !Wand.allowed(p)) return; undos++; Compat.command(Wand.ID + (k == 1 ? " undo" : " redo"));
    }
    private static final K[][] QUICK = {{K.V_RADIUS, K.V_DENSITY}, {K.SIZE, K.DETAIL}, {K.SIZE, K.DETAIL}, {K.SIZE, K.DETAIL}, {K.P_WIDTH, K.P_CURVE}, {K.R_WIDTH, K.R_DEPTH}, {K.T_RADIUS, K.T_POWER}, {K.TREE_COUNT, K.TREE_SPREAD}};
    private static final String[][] QUICK_NAMES = {{"Size", "Houses"}, {"Size", "Details"}, {"Size", "Details"}, {"Size", "Details"}, {"Width", "Curves"}, {"Width", "Depth"}, {"Radius", "Strength"}, {"Trees", "Spread"}};
    private static int key0, keyTime, sendIn = -1, sinceSent = 99; private static String send;
    /** Arrow keys change the two main settings of the current tool without opening the menu. */
    private static void arrows(Minecraft mc, LocalPlayer p) {
        sinceSent++; if (sendIn > 0) sendIn--; if (sendIn == 0 && sinceSent >= (mc.hasSingleplayerServer() ? 4 : 24)) { Compat.command(Wand.ID + " cfg " + send); sendIn = -1; sinceSent = 0; } // servers limit how often a player may send commands
        int k = mc.mouseHandler.isMouseGrabbed() ? Compat.arrow() : 0; keyTime = k == key0 ? keyTime + 1 : 0; key0 = k; if (k == 0 || keyTime != 0 && (keyTime < 8 || keyTime % 3 != 0)) return;
        ItemStack st = Wand.held(p); if (st.isEmpty() || !Wand.allowed(p)) return; Settings s = Settings.parse(Compat.getCfg(st)); int m = s.get(K.MODE), side = k > 2 ? 1 : 0, by = k == 1 || k == 3 ? 1 : -1; K what = QUICK[m][side]; String name = QUICK_NAMES[m][side];
        if (Tool.onGrid(s)) { what = side == 0 ? K.FLOORS : K.G_ACTION; name = side == 0 ? "Floors" : "Click to"; }
        s.set(what, s.get(what) + (what == K.V_RADIUS ? 4 * by : by)); int v = s.get(what); String text = what == K.SIZE ? Building.SIZES[v] : what == K.DETAIL ? Building.DETAILS[v] : what == K.G_ACTION ? new String[]{"Add or stack", "Remove", "Change"}[v] : what == K.FLOORS ? "" + Math.max(1, v) : "" + v;
        send = s.toString(); Compat.setCfg(st, send); sendIn = 5; Compat.overlay(p, name + ": " + text);
    }
    private static final List<double[]> TRACE = new java.util.ArrayList<>();
    /** Shows the line while it is being drawn with the button held down. */
    private static void draw(Minecraft mc, LocalPlayer p) {
        if (!mc.options.keyUse.isDown() || p.isShiftKeyDown() || !mc.mouseHandler.isMouseGrabbed()) { TRACE.clear(); return; } ItemStack st = Wand.held(p); if (st.isEmpty() || !Wand.allowed(p)) return; int m = Settings.parse(Compat.getCfg(st)).get(K.MODE); if (m != 4 && m != 5) return;
        BlockHitResult h = Wand.look(p); if (h == null) return; BlockPos b = h.getBlockPos(); double x = b.getX() + .5, y = b.getY() + 1.2, z = b.getZ() + .5; double[] q = TRACE.isEmpty() ? null : TRACE.get(TRACE.size() - 1);
        if (q == null) TRACE.add(new double[]{x, y, z}); else { double d = Math.hypot(x - q[0], z - q[2]); if (d >= 1 && TRACE.size() < 3000) for (int i = 1, n = (int) Math.ceil(d); i <= n; i++) TRACE.add(new double[]{q[0] + (x - q[0]) * i / n, q[1] + (y - q[1]) * i / n, q[2] + (z - q[2]) * i / n}); }
        if (time % 6 == 0) for (double[] t : TRACE) big(mc.level, PICK, t[0], t[1], t[2]);
    }
    private static void ring(Level l, BlockPos c, double r, double y) {
        int n = (int) Math.max(12, Math.min(160, r * 5)); Plan w = new Plan(new WorldAdapter(l)); for (int i = 0; i < n; i++) { double a = Math.PI * 2 * i / n, x = c.getX() + .5 + Math.cos(a) * r, z = c.getZ() + .5 + Math.sin(a) * r; dot(l, LINE, x, w.ground((int) Math.floor(x), (int) Math.floor(z), c.getY()) + 1.2, z); }
    }
    /** The grid around the square you aim at, with the squares the next click changes boxed in color. */
    private static void grid(Level l, Settings s, LocalPlayer p, BlockPos at, net.minecraft.core.Direction side) {
        int n = s.get(K.G_SIZE), act = s.get(K.G_ACTION), color = act == 0 ? PICK : act == 1 ? REMOVE : CHANGE; boolean add = act == 0; Plan w = new Plan(new WorldAdapter(l));
        int cx = Math.floorDiv(at.getX() + (add ? side.getStepX() : 0), n), cz = Math.floorDiv(at.getZ() + (add ? side.getStepZ() : 0), n); Dir look = Wand.dir(p);
        List<int[]> cells = add ? villagewand.core.Grid.piece(s, cx, cz, look) : java.util.Collections.singletonList(new int[]{cx, cz}); java.util.HashSet<Long> set = new java.util.HashSet<>(); int x0 = cx, x1 = cx, z0 = cz, z1 = cz;
        for (int[] c : cells) { set.add(Plan.key(c[0], 0, c[1])); x0 = Math.min(x0, c[0]); x1 = Math.max(x1, c[0]); z0 = Math.min(z0, c[1]); z1 = Math.max(z1, c[1]); }
        if (time % 10 == 0) for (int gx = (x0 - 1) * n; gx <= (x1 + 2) * n; gx++) for (int gz = (z0 - 1) * n; gz <= (z1 + 2) * n; gz++) { // follows the land
            boolean alongZ = Math.floorMod(gx, n) == 0, alongX = Math.floorMod(gz, n) == 0; if (!alongX && !alongZ) continue; double h = w.ground(gx, gz, at.getY()) + 1.15; Compat.dot(l, LINE, 1.5f, gx, h, gz);
            if (alongX) Compat.dot(l, LINE, 1.5f, gx + .5, h, gz); if (alongZ) Compat.dot(l, LINE, 1.5f, gx, h, gz + .5);
        }
        double y = at.getY() + 1.1; boolean top = add && side == net.minecraft.core.Direction.UP && !w.natural(at.getX(), at.getY(), at.getZ());
        for (int[] c : cells) for (Dir d : Dir.ALL) if (!set.contains(Plan.key(c[0] + d.dx, 0, c[1] + d.dz))) { // only the outside edges
            double ax = c[0] * n + (d.dx > 0 ? n : 0), az = c[1] * n + (d.dz > 0 ? n : 0); boolean alongX = d.dx == 0;
            for (double i = 0; i <= n; i += .5) { double qx = ax + (alongX ? i : 0), qz = az + (alongX ? 0 : i); big(l, color, qx, y, qz); big(l, color, qx, y + 4, qz); if (i == 0 || i == n) for (double h = .5; h < 4; h += .5) big(l, color, qx, y + h, qz); }
        }
        if (add) { Dir f = Tool.facing(s, look); double mx = at.getX() + .5, mz = at.getZ() + .5; for (double i = 0; i < 2.5; i += .5) big(l, LINE, mx + f.dx * i, y, mz + f.dz * i); } // towards the front door
        String now = act == 1 ? "Click to remove this piece" : act == 2 ? "Click to change this piece" : top ? "Click to stack a floor" : "Click to add a piece"; if (!now.equals(said)) { said = now; Compat.overlay(p, now); }
    }
    private static String said = "";
    private static final int LINE = 0xF2F2F2, PICK = 0xFF8A2A, REMOVE = 0xFF3B30, CHANGE = 0x3FA2FF;
    private static void dot(Level l, int rgb, double x, double y, double z) { Compat.dot(l, rgb, 1.3f, x, y, z); }
    private static void big(Level l, int rgb, double x, double y, double z) { Compat.dot(l, rgb, 1.7f, x, y, z); }
}
