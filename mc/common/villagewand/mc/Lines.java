package villagewand.mc;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import villagewand.core.Plan;
import villagewand.core.Settings;
import villagewand.core.Settings.K;
import villagewand.core.Tool;

/** Paths and rivers that stay editable: click point by point or hold to draw, then change the settings while the line is open. */
public final class Lines {
    private Lines() {}
    /** ticks without a click before a stroke counts as finished; a held button repeats every 4 */
    private static final int PAUSE = 6;
    private static final class Line {
        final ServerLevel level; final int mode; final List<int[]> pts = new ArrayList<>(); final Deque<Integer> steps = new ArrayDeque<>(); final Deque<List<int[]>> removed = new ArrayDeque<>();
        Object edit; int touched; boolean dirty, last, open = true; Settings s; Line(ServerLevel l, int m) { level = l; mode = m; }
    }
    private static final Map<UUID, Line> LINES = new HashMap<>(); private static int now;
    static void clear() { LINES.clear(); }
    /** The open line of a player, unless something else was built or undone since. */
    private static Line line(UUID who) { Line l = LINES.get(who); if (l != null && (!l.open || l.edit != null && Jobs.top(who) != l.edit)) { LINES.remove(who); return null; } return l; }

    /** A click, or one more point while the button is held. */
    static void click(UUID who, ServerLevel level, Settings s, int x, int y, int z) {
        Line l = line(who); int mode = s.get(K.MODE); if (l != null && (l.level != level || l.mode != mode)) l = null; boolean held = l != null && l.dirty && now - l.touched <= PAUSE; int[] at = {x, y, z};
        if (held) { l.touched = now; int[] q = l.pts.get(l.pts.size() - 1); double d = Math.hypot(x - q[0], z - q[2]); if (d >= 3 && d < 64 && l.pts.size() < 400) l.pts.add(at); return; }
        if (l != null) { int[] q = l.pts.get(l.pts.size() - 1); double d = Math.hypot(x - q[0], z - q[2]); if (l.pts.size() > 1 && d < 2) { l.last = true; l.steps.push(l.pts.size()); l.dirty = true; l.touched = now; return; } if (d > 256 || l.pts.size() > 1 && !s.on(K.P_CHAIN)) l = null; else if (d < 2) { l.touched = now; l.dirty = true; return; } }
        if (l == null) { l = new Line(level, mode); LINES.put(who, l); }
        l.removed.clear(); l.steps.push(l.pts.size()); l.pts.add(at); l.s = s; l.dirty = true; l.touched = now;
    }
    /** New settings from the menu or the arrow keys redraw the open line. */
    static void changed(UUID who, Settings s) {
        Line l = line(who); if (l == null) return; if (s.get(K.MODE) != l.mode) { l.open = false; return; }
        l.s = s; if (l.pts.size() > 1) { l.dirty = true; l.touched = now - PAUSE + 1; }
    }
    /** Takes back the last click or stroke of an open line. False when there is nothing of that kind to undo. */
    static boolean undo(UUID who) {
        Line l = line(who); if (l == null || l.dirty || l.steps.size() < 2) return false; int keep = l.steps.pop(); if (keep < 2) { l.steps.push(keep); l.open = false; return false; }
        l.removed.push(new ArrayList<>(l.pts.subList(keep, l.pts.size()))); while (l.pts.size() > keep) l.pts.remove(l.pts.size() - 1); build(who, l); return true;
    }
    static boolean redo(UUID who) { Line l = line(who); if (l == null || l.dirty || l.removed.isEmpty()) return false; l.steps.push(l.pts.size()); l.pts.addAll(l.removed.pop()); build(who, l); return true; }

    static void tick() { now++; for (Map.Entry<UUID, Line> e : new ArrayList<>(LINES.entrySet())) { Line l = e.getValue(); if (l.dirty && now - l.touched > PAUSE) {
        l.dirty = false; boolean finish = l.last && l.pts.size() == l.steps.peek(); l.last = false; // a click on the end finishes the line, drawing on from there continues it
        if (finish) { l.steps.pop(); finish(e.getKey()); } else build(e.getKey(), l); } } }

    private static void build(UUID who, Line l) {
        String name = l.mode == 4 ? "Path" : "River"; int[] end = l.pts.get(l.pts.size() - 1); ServerPlayer p = l.level.getServer().getPlayerList().getPlayer(who);
        if (l.pts.size() < 2) { point(p, l, end); say(p, name + " started. Click the next point, or hold right-click to draw"); return; }
        if (l.edit != null && Jobs.top(who) != l.edit) { LINES.remove(who); return; } boolean first = l.edit == null; if (!first) Jobs.revert(who); l.edit = null;
        Plan plan = new Plan(new WorldAdapter(l.level)); Tool.line(plan, l.s, l.pts); plan.settle(); int n = Jobs.submit(who, l.level, plan, first ? l.s.get(K.ANIM) : 0, null, null); if (n > 0) l.edit = Jobs.top(who); point(p, l, end);
        say(p, name + ": " + n + " blocks. Arrow keys adjust it, click its end to finish");
    }
    /** Closes the line: later changes no longer touch it. */
    static void finish(UUID who) { Line l = LINES.remove(who); if (l == null) return; l.open = false; ServerPlayer p = l.level.getServer().getPlayerList().getPlayer(who); point(p, l, null); say(p, (l.mode == 4 ? "Path" : "River") + " finished"); }
    /** Keeps the last point on the wand, so the outline can show where the next part starts. */
    private static void point(ServerPlayer p, Line l, int[] at) {
        if (p == null) return; ItemStack st = Wand.held(p); if (st.isEmpty()) return; Settings s = Settings.parse(Compat.getCfg(st)); boolean on = at != null && (s.on(K.P_CHAIN) || l.pts.size() < 2); s.set(K.HAS, on ? 1 : 0);
        if (on) { s.set(K.PX, at[0]); s.set(K.PY, at[1]); s.set(K.PZ, at[2]); } Compat.setCfg(st, s.toString());
    }
    private static void say(ServerPlayer p, String t) { if (p != null) Compat.overlay(p, t); }
}
