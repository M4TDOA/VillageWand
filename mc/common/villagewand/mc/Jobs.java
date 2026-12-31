package villagewand.mc;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import villagewand.core.Grid;
import villagewand.core.Plan;

/** Places edits a few thousand blocks per tick, and remembers them for undo and redo. */
public final class Jobs {
    private static final int PER_TICK = 6000, HISTORY = 40, MAX_HISTORY_BLOCKS = 1500000;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** length of the building animation in ticks: off, fast, normal, slow */
    private static final int[] TICKS = {0, 24, 60, 140};

    private static final class Edit {
        final ServerLevel level; long[] pos; BlockState[] before, after; boolean[] join; int n; Grid grid; List<Object> gridBefore, gridAfter;
        Edit(ServerLevel l, int size) { level = l; pos = new long[size]; before = new BlockState[size]; after = new BlockState[size]; join = new boolean[size]; }
    }
    private static final class Job { Edit e; int i; int phase; boolean undo; List<int[]> villagers; int perTick; }
    private static final class Player { final Deque<Edit> undo = new ArrayDeque<>(), redo = new ArrayDeque<>(); }

    private static final Deque<Job> QUEUE = new ArrayDeque<>();
    private static final Map<UUID, Player> PLAYERS = new HashMap<>();
    private static Player of(UUID id) { return PLAYERS.computeIfAbsent(id, k -> new Player()); }

    /** Finish everything that is still being built, so the next plan sees the real world. */
    public static void flush() { while (!QUEUE.isEmpty()) step(QUEUE.peek(), Integer.MAX_VALUE, false); }
    public static int pending() { return QUEUE.size(); }
    public static void clear() { QUEUE.clear(); PLAYERS.clear(); Lines.clear(); }

    public static int submit(UUID who, ServerLevel level, Plan p) { return submit(who, level, p, 0, null, null); }
    public static int submit(UUID who, ServerLevel level, Plan p, int speed, Grid grid, List<Object> gridBefore) {
        List<Map.Entry<Long, String>> list = p.ordered(); Edit e = new Edit(level, list.size()); e.grid = grid; e.gridBefore = gridBefore; e.gridAfter = grid == null ? null : grid.snapshot();
        if (speed > 0) list.sort(java.util.Comparator.comparingDouble(q -> order(q, p)));
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(); int changes = 0;
        for (Map.Entry<Long, String> q : list) {
            BlockState s = WorldAdapter.state(level, q.getValue()); if (s == null) continue;
            long k = q.getKey(); m.set(Plan.kx(k), Plan.ky(k), Plan.kz(k)); BlockState old = level.getBlockState(m); boolean join = villagewand.core.Blocks.connects(q.getValue());
            if (old == s && !join) continue; if (old != s && !(join && old.getBlock() == s.getBlock())) changes++; if (join && old.getBlock() == s.getBlock() && same(old, s)) s = old;
            e.pos[e.n] = m.asLong(); e.after[e.n] = s; e.join[e.n] = join; e.n++;
        }
        if (e.n == 0) return 0;
        Job j = new Job(); j.e = e; j.villagers = new ArrayList<>(p.villagers); j.perTick = rate(e.n, speed); QUEUE.add(j);
        Player pl = of(who); pl.redo.clear(); pl.undo.push(e); trim(pl); return changes;
    }
    /** Connected fences and turned stairs count as unchanged when only their shape differs. */
    private static boolean same(BlockState a, BlockState b) { for (String n : new String[]{"facing", "half", "type", "axis", "open"}) if (!value(a, n).equals(value(b, n))) return false; return true; }
    private static String value(BlockState s, String name) { for (net.minecraft.world.level.block.state.properties.Property<?> p : s.getProperties()) if (p.getName().equals(name)) return String.valueOf(s.getValue(p)); return ""; }
    private static int rate(int n, int speed) { return speed <= 0 ? PER_TICK : Math.max(2, (int) Math.ceil(n / (TICKS[Math.min(3, speed)] * Math.max(1, Math.min(4, Math.sqrt(n / 2500.0)))))); }
    /** What goes first: clearing from the top down, then building layer by layer with a sweep across each layer. */
    private static double order(Map.Entry<Long, String> q, Plan p) {
        long k = q.getKey(); int x = Plan.kx(k), y = Plan.ky(k), z = Plan.kz(k); boolean air = q.getValue().equals("air");
        if (p.from != null) return Math.hypot(x - p.from[0], z - p.from[1]) + (air ? -1 : 0) + (y & 255) * .001;
        if (air) return -1e6 - y; return y * 1000.0 + (villagewand.core.Blocks.attached(q.getValue()) ? 500 : 0) + ((x + z) & 255);
    }
    private static void trim(Player pl) {
        int total = 0, kept = 0; for (Iterator<Edit> it = pl.undo.iterator(); it.hasNext(); ) { Edit e = it.next(); total += e.n; if (kept > 0 && (kept >= HISTORY || total > MAX_HISTORY_BLOCKS)) it.remove(); kept++; }
    }
    /** The newest edit of a player. */
    static Object top(UUID who) { return of(who).undo.peek(); }
    /** Takes the newest edit back at once, without a redo entry. */
    static void revert(UUID who) { flush(); Edit e = of(who).undo.poll(); if (e != null) { add(e, true, 0); flush(); } }
    public static boolean undo(UUID who, int speed) { flush(); Player p = of(who); if (p.undo.isEmpty()) return false; Edit e = p.undo.pop(); p.redo.push(e); add(e, true, speed); if (e.grid != null) e.grid.restore(e.gridBefore); return true; }
    public static boolean redo(UUID who, int speed) { flush(); Player p = of(who); if (p.redo.isEmpty()) return false; Edit e = p.redo.pop(); p.undo.push(e); add(e, false, speed); if (e.grid != null) e.grid.restore(e.gridAfter); return true; }
    private static void add(Edit e, boolean undo, int speed) { Job j = new Job(); j.e = e; j.undo = undo; j.villagers = new ArrayList<>(); j.perTick = rate(e.n, speed); QUEUE.add(j); }

    private static MinecraftServer last;
    /** Called at the end of every server tick. */
    public static void tick(MinecraftServer server) {
        if (server != last) { clear(); Grids.clear(); last = server; }
        Lines.tick(); if (!Hook.hold()) work(); Hook.server(server);
    }
    private static void work() {
        int budget = PER_TICK; while (budget > 0 && !QUEUE.isEmpty()) { Job j = QUEUE.peek(); int n = Math.min(budget, j.perTick * QUEUE.size()); step(j, n, j.perTick < PER_TICK); if (j.perTick < PER_TICK) return; budget -= n; }
    }
    /** Runs part of a job; removes it from the queue when it is done. */
    private static void step(Job j, int budget, boolean show) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); Edit e = j.e; int effects = 0, every = Math.max(1, budget / 14);
        if (j.phase == 0) {
            for (; j.i < e.n && budget > 0; j.i++) {
                int k = j.undo ? e.n - 1 - j.i : j.i; p.set(e.pos[k]); BlockState old = e.level.getBlockState(p), to = j.undo ? e.before[k] : e.after[k];
                if (!j.undo && e.before[k] == null) e.before[k] = old; if (to == null || old == to) continue;
                e.level.setBlock(p, to, FLAGS); budget--;
                if (show && effects++ % every == 0) Compat.effect(e.level, p.immutable(), to.isAir() ? old : to, to.isAir(), effects % (every * 4) == 1);
            }
            if (j.i >= e.n) { j.i = 0; j.phase = 1; if (j.undo) QUEUE.remove(j); }
            else return;
        }
        if (j.undo) return;
        // second pass: fences, panes, walls and stairs connect to their neighbours
        for (; j.i < e.n; j.i++) {
            if (!e.join[j.i]) continue; p.set(e.pos[j.i]); BlockState s = e.level.getBlockState(p); if (s.getBlock() != e.after[j.i].getBlock()) continue;
            BlockState t = Block.updateFromNeighbourShapes(s, e.level, p.immutable()); if (t != s && t.getBlock() == s.getBlock()) e.level.setBlock(p, t, FLAGS);
        }
        QUEUE.remove(j); for (int[] v : j.villagers) for (int i = 0; i < v[3]; i++) Compat.summonVillager(e.level, v[0], v[1], v[2]);
    }
}
