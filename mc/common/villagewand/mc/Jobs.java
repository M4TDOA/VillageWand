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
import villagewand.core.Plan;

/** Places edits a few thousand blocks per tick, and remembers them for undo and redo. */
public final class Jobs {
    private static final int PER_TICK = 6000, HISTORY = 40, MAX_HISTORY_BLOCKS = 1500000;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static final class Edit {
        final ServerLevel level; long[] pos; BlockState[] before, after; boolean[] join; int n;
        Edit(ServerLevel l, int size) { level = l; pos = new long[size]; before = new BlockState[size]; after = new BlockState[size]; join = new boolean[size]; }
    }
    private static final class Job { Edit e; int i; int phase; boolean undo; List<int[]> villagers; }
    private static final class Player { final Deque<Edit> undo = new ArrayDeque<>(), redo = new ArrayDeque<>(); }

    private static final Deque<Job> QUEUE = new ArrayDeque<>();
    private static final Map<UUID, Player> PLAYERS = new HashMap<>();
    private static Player of(UUID id) { return PLAYERS.computeIfAbsent(id, k -> new Player()); }

    public static boolean busy() { return QUEUE.size() > 6; }
    public static int pending() { return QUEUE.size(); }
    public static void clear() { QUEUE.clear(); PLAYERS.clear(); }

    public static int submit(UUID who, ServerLevel level, Plan p) {
        List<Map.Entry<Long, String>> list = p.ordered(); Edit e = new Edit(level, list.size());
        for (Map.Entry<Long, String> q : list) {
            BlockState s = WorldAdapter.state(level, q.getValue()); if (s == null) continue;
            long k = q.getKey(); e.pos[e.n] = BlockPos.asLong(Plan.kx(k), Plan.ky(k), Plan.kz(k)); e.after[e.n] = s; e.join[e.n] = villagewand.core.Blocks.connects(q.getValue()); e.n++;
        }
        if (e.n == 0) return 0;
        Job j = new Job(); j.e = e; j.villagers = new ArrayList<>(p.villagers); QUEUE.add(j);
        Player pl = of(who); pl.redo.clear(); pl.undo.push(e); trim(pl); return e.n;
    }
    private static void trim(Player pl) {
        int total = 0, kept = 0; for (Iterator<Edit> it = pl.undo.iterator(); it.hasNext(); ) { Edit e = it.next(); total += e.n; if (kept > 0 && (kept >= HISTORY || total > MAX_HISTORY_BLOCKS)) it.remove(); kept++; }
    }
    public static boolean undo(UUID who) { Player p = of(who); if (p.undo.isEmpty()) return false; Edit e = p.undo.pop(); p.redo.push(e); add(e, true); return true; }
    public static boolean redo(UUID who) { Player p = of(who); if (p.redo.isEmpty()) return false; Edit e = p.redo.pop(); p.undo.push(e); add(e, false); return true; }
    private static void add(Edit e, boolean undo) { Job j = new Job(); j.e = e; j.undo = undo; j.villagers = new ArrayList<>(); QUEUE.add(j); }

    private static MinecraftServer last;
    /** Called at the end of every server tick. */
    public static void tick(MinecraftServer server) {
        if (server != last) { clear(); last = server; }
        work(); Hook.server(server);
    }
    private static void work() {
        int budget = PER_TICK; BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        while (budget > 0 && !QUEUE.isEmpty()) {
            Job j = QUEUE.peek(); Edit e = j.e;
            if (j.phase == 0) {
                for (; j.i < e.n && budget > 0; j.i++, budget--) {
                    int k = j.undo ? e.n - 1 - j.i : j.i; p.set(e.pos[k]);
                    if (j.undo) { if (e.before[k] != null) e.level.setBlock(p, e.before[k], FLAGS); continue; }
                    BlockState old = e.level.getBlockState(p); if (e.before[k] == null) e.before[k] = old;
                    if (old != e.after[k]) e.level.setBlock(p, e.after[k], FLAGS);
                }
                if (j.i >= e.n) { j.i = 0; j.phase = 1; if (j.undo) { QUEUE.poll(); } }
            } else {
                // second pass: fences, panes, walls and stairs connect to their neighbours
                for (; j.i < e.n && budget > 0; j.i++) {
                    if (!e.join[j.i]) continue; budget--; p.set(e.pos[j.i]); BlockState s = e.level.getBlockState(p); if (s.getBlock() != e.after[j.i].getBlock()) continue;
                    BlockState t = Block.updateFromNeighbourShapes(s, e.level, p.immutable()); if (t != s && t.getBlock() == s.getBlock()) e.level.setBlock(p, t, FLAGS);
                }
                if (j.i >= e.n) { QUEUE.poll(); for (int[] v : j.villagers) for (int i = 0; i < v[3]; i++) Compat.summonVillager(e.level, v[0], v[1], v[2]); }
            }
        }
    }
}
