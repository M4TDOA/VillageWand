package villagewand.mc;

import java.nio.file.*; import java.util.*;
import net.minecraft.core.BlockPos; import net.minecraft.server.MinecraftServer; import net.minecraft.server.level.ServerLevel; import net.minecraft.world.level.block.state.BlockState;
import villagewand.core.*; import villagewand.core.Settings.K;

/** Self-test used by the build server only. */
final class Hook {
    private static int t, step; private static final UUID ME = new UUID(1, 2); private static Map<Long, BlockState> before; private static Plan big; private static int bad;
    static void log(String s) { System.out.println("[SELFTEST] " + s); }
    private static final boolean SERVER = "server".equals(System.getProperty("villagewand.selftest")), CLIENT = "client".equals(System.getProperty("villagewand.selftest"));
    /** Recording: the animation moves one step for each frame that was filmed. */
    static volatile boolean filming, next; static boolean hold() { if (!filming) return false; if (next) { next = false; return false; } return true; }
    static void server(MinecraftServer s) {
        if (!SERVER) return; if (++t < 40 || Jobs.pending() > 0) return; ServerLevel l = s.overworld();
        try {
            if (step == 0) { int n = 0; for (String q : Files.readAllLines(Paths.get(System.getProperty("villagewand.states")))) { n++; if (WorldAdapter.state(l, q) == null) { bad++; log("BAD STATE " + q); } } log("states checked " + n + " bad " + bad); step = 1; }
            else if (step == 1) {
                Settings c = new Settings(); c.set(K.MODE, 0); c.set(K.V_RADIUS, 40); c.set(K.V_WALLS, 1); c.set(K.V_PEOPLE, 1); c.set(K.STYLE, 5); big = new Plan(new WorldAdapter(l)); long a = System.currentTimeMillis(); int g = big.ground(0, 0, 100); Tool.use(big, c, 0, g, 0, Dir.SOUTH);
                before = new HashMap<>(); for (Long k : big.edits.keySet()) before.put(k, l.getBlockState(new BlockPos(Plan.kx(k), Plan.ky(k), Plan.kz(k)))); int n = Jobs.submit(ME, l, big); log(big.message + ", " + n + " blocks, planned in " + (System.currentTimeMillis() - a) + " ms"); step = 2; }
            else if (step == 2) { int miss = 0, n = 0; Map<String, Integer> w = new TreeMap<>(); for (Map.Entry<Long, String> e : big.edits.entrySet()) { long k = e.getKey(); BlockState want = WorldAdapter.state(l, e.getValue()), got = l.getBlockState(new BlockPos(Plan.kx(k), Plan.ky(k), Plan.kz(k))); n++; if (want.getBlock() != got.getBlock()) { miss++; w.merge(e.getValue() + " -> " + Compat.blockId(got.getBlock()), 1, Integer::sum); } } log("placed " + n + " wrong " + miss + " " + w); if (miss > n / 100) bad++; Jobs.undo(ME, 0); step = 3; }
            else if (step == 3) { int miss = 0; for (Map.Entry<Long, BlockState> e : before.entrySet()) { long k = e.getKey(); if (l.getBlockState(new BlockPos(Plan.kx(k), Plan.ky(k), Plan.kz(k))).getBlock() != e.getValue().getBlock()) miss++; } log("undo left " + miss + " different"); if (miss > 50) bad++; Jobs.redo(ME, 0); step = 4; }
            else if (step == 4) { for (int m = 1; m < 8; m++) for (int st = 0; st < 18; st++) { Settings c = new Settings(); c.set(K.MODE, m); c.set(K.STYLE, st); c.set(K.T_OP, st % 12); c.set(K.TREE_COUNT, 5); c.set(K.DETAIL, st % 5); c.set(K.SEED, st * 31); int x = 70 + st % 6 * 4, z = m * 10; if (m == 4 || m == 5) { c.set(K.HAS, 1); c.set(K.PX, x - 20); c.set(K.PY, 70); c.set(K.PZ, z - 20); } Plan p = new Plan(new WorldAdapter(l)); Tool.use(p, c, x, p.ground(x, z, 100), z, Dir.NORTH); Jobs.submit(ME, l, p); } step = 5; log("all modes queued"); }
            else if (step == 5) { // grid: join, stack, save, load, undo
                Grid g = Grids.of(l); int bx = 217, bz = 217; int[][] cl = {{0, 0, 0}, {7, 0, 0}, {0, 7, 0}, {0, 0, 1}, {7, 0, 1}}; int gy = new Plan(new WorldAdapter(l)).ground(bx, bz, 100); String states = "";
                for (int i = 0; i < cl.length; i++) { Settings c = new Settings(); c.set(K.MODE, 1); c.set(K.GRID, 1); c.set(K.G_SIZE, 7); c.set(K.STYLE, 5); c.set(K.REROLL, 0); Jobs.flush(); WorldAdapter w = new WorldAdapter(l); int x = bx + cl[i][0], z = bz + cl[i][1], y; if (cl[i][2] == 0) y = new Plan(w).land(x, z, gy); else { y = gy + 60; while (w.id(x, y, z).equals("air")) y--; } Plan p = new Plan(w); List<Object> b4 = g.snapshot(); Tool.use(p, c, x, y, z, Dir.SOUTH, 0, 1, 0, g); int n = Jobs.submit(ME, l, p, 1, g, b4); states += p.message + " " + n + "; "; }
                Jobs.flush(); Grids.save(l); String saved = g.save(); Grids.clear(); boolean same = Grids.of(l).save().length() == saved.length(); log("grid " + states + "buildings " + g.snapshot().size() + " reload " + same); if (!same || g.snapshot().size() != 1) bad++;
                for (int i = 0; i < cl.length; i++) Jobs.undo(ME, 0); Jobs.flush(); WorldAdapter w = new WorldAdapter(l); boolean clean = true; for (int y = gy + 4; y < gy + 30; y++) if (Blocks.kind(w.id(bx, y, bz)) == Blocks.SOLID) clean = false; log("grid undone " + clean + " buildings " + g.snapshot().size()); if (!clean || g.snapshot().size() != 0) bad++; for (int[] q : new int[][]{{217, 217}, {259, 182}, {182, 301}, {120, 120}}) landTest(l, q[0], q[1]); lineTest(l, 4, 320, 60); lineTest(l, 5, 60, 320); step = 6; }
            else if (step == 6) { log(bad == 0 ? "SERVER PASS" : "SERVER FAIL"); step = 7; s.halt(false); }
        } catch (Throwable e) { e.printStackTrace(); log("SERVER FAIL " + e); step = 9; s.halt(false); }
    }
    /** Build on the grid, take every piece away again, and compare the land with how it was. */
    static void landTest(ServerLevel l, int bx, int bz) {
        Grid g = new Grid(); WorldAdapter w = new WorldAdapter(l); int gy = new Plan(w).ground(bx, bz, 100), R = 30; Map<Long, String> was = new HashMap<>();
        for (int x = bx - R; x <= bx + R; x++) for (int z = bz - R; z <= bz + R; z++) for (int y = gy - 20; y < gy + 45; y++) was.put(Plan.key(x, y, z), w.id(x, y, z));
        int[][] cl = {{0, 0, 0}, {7, 0, 0}, {0, 7, 0}, {0, 0, 1}, {14, 0, 0}, {7, 7, 0}, {14, 0, 1}}; int left = -1;
        for (int i = 0; i < cl.length + 30; i++) { boolean add = i < cl.length; if (!add && g.snapshot().isEmpty()) { left = 0; break; } Settings c = new Settings(); c.set(K.MODE, 1); c.set(K.GRID, 1); c.set(K.G_SIZE, 7); c.set(K.STYLE, 5); c.set(K.REROLL, 0); c.set(K.FACING, 1 + (bx & 3)); c.set(K.G_ACTION, add ? 0 : 1);
            for (int k = add ? i : 0; k < cl.length; k++) { int x = bx + cl[k][0], z = bz + cl[k][1], y; if (add && cl[k][2] == 0) y = new Plan(w).land(x, z, gy); else { y = gy + 60; while (w.id(x, y, z).equals("air")) y--; } Plan p = new Plan(w); List<Object> b4 = g.snapshot(); Tool.use(p, c, x, y, z, Dir.SOUTH, 0, 1, 0, g); Jobs.submit(ME, l, p, 1, g, b4); Jobs.flush(); if (add || !p.edits.isEmpty()) break; } }
        int diff = 0; String some = ""; for (Map.Entry<Long, String> e : was.entrySet()) { long k = e.getKey(); String now = w.id(Plan.kx(k), Plan.ky(k), Plan.kz(k)), old = e.getValue(); int a = Blocks.kind(old), b = Blocks.kind(now); if (now.equals(old) || a == Blocks.PLANT || a == Blocks.TREE || a == Blocks.FLUID || a == Blocks.NATURAL && b == Blocks.NATURAL) continue; diff++; if (diff < 6) some += old + ">" + now + "@" + (Plan.kx(k) - bx) + "," + (Plan.ky(k) - gy) + "," + (Plan.kz(k) - bz) + " "; }
        log("land at " + bx + "," + bz + " after taking everything away: " + diff + " blocks differ, buildings left " + g.snapshot().size() + " " + some); if (diff > 0 || left != 0) bad++;
    }
    /** Draw a path or river, widen it, add to it and take it all back; the land must be as before. */
    static void lineTest(ServerLevel l, int mode, int bx, int bz) {
        WorldAdapter w = new WorldAdapter(l); int gy = new Plan(w).ground(bx, bz, 100), R = 46; Map<Long, String> was = new HashMap<>(); for (int x = bx - R; x <= bx + R; x++) for (int z = bz - R; z <= bz + R; z++) for (int y = gy - 25; y < gy + 40; y++) was.put(Plan.key(x, y, z), w.id(x, y, z));
        Settings s = new Settings(); s.set(K.MODE, mode); s.set(K.ANIM, 0); s.set(K.STYLE, 5); String log = ""; int[] size = new int[4];
        for (int i = 0; i <= 12; i++) { int x = bx - 24 + i * 4, z = bz + (int) (Math.sin(i / 2.0) * 9); Lines.click(ME, l, s, x, new Plan(w).ground(x, z, gy), z); for (int t = 0; t < 4; t++) Lines.tick(); } // held down
        for (int k = 0; k < 4; k++) {
            if (k == 1) { Settings q = Settings.parse(s.toString()); q.set(K.P_WIDTH, 7); q.set(K.R_WIDTH, 13); s = q; Lines.changed(ME, q); } if (k == 2) { int x = bx + 24, z = bz + 24; for (int t = 0; t < 9; t++) Lines.tick(); Lines.click(ME, l, s, x, new Plan(w).ground(x, z, gy), z); } if (k == 3) Lines.undo(ME);
            for (int t = 0; t < 10; t++) Lines.tick(); Jobs.flush(); for (Map.Entry<Long, String> e : was.entrySet()) if (!w.id(Plan.kx(e.getKey()), Plan.ky(e.getKey()), Plan.kz(e.getKey())).equals(e.getValue())) size[k]++; }
        boolean undone = Jobs.undo(ME, 0); Jobs.flush(); int left = 0; for (Map.Entry<Long, String> e : was.entrySet()) if (!w.id(Plan.kx(e.getKey()), Plan.ky(e.getKey()), Plan.kz(e.getKey())).equals(e.getValue())) left++;
        boolean ok = size[0] > 50 && size[1] > size[0] && size[2] > size[1] && Math.abs(size[3] - size[1]) < 20 && undone && left < 5; if (!ok) bad++;
        log((mode == 4 ? "path" : "river") + " drawn " + size[0] + ", wider " + size[1] + ", longer " + size[2] + ", undo step " + size[3] + ", all undone, left " + left + (ok ? " ok" : " WRONG"));
    }
    static void client() { if (CLIENT) ClientSide.tick(); else if ("gallery".equals(System.getProperty("villagewand.selftest"))) ClientSide.gallery(); else if ("video".equals(System.getProperty("villagewand.selftest"))) ClientSide.video(); }
    private static final class ClientSide {
        static int c;
        static void op(net.minecraft.client.Minecraft mc, String cmd) { MinecraftServer s = mc.getSingleplayerServer(); s.execute(() -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), cmd)); }
        // scene: mode, style, size or radius, seed, walls, camera angle in degrees, distance, height
        static final int[][] SCENES = {{0, 5, 40, 11, 1, 215, 56, 38}, {0, 7, 36, 23, 0, 140, 52, 33}, {0, 0, 38, 7, 0, 40, 46, 26}, {0, 6, 36, 31, 1, 300, 46, 28}, {0, 8, 36, 12, 0, 200, 52, 32}, {0, 13, 34, 5, 0, 120, 58, 36}, {0, 2, 36, 17, 0, 60, 44, 26}, {0, 9, 34, 41, 0, 250, 40, 22}};
        static int scene = -1, wait, found; static final java.util.List<int[]> SPOTS = new ArrayList<>(); static volatile boolean ready, busy;
        static void gallery() {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance(); if (mc.player == null || mc.level == null) return; if (++c < 100) return; MinecraftServer s = mc.getSingleplayerServer(); ServerLevel l = s.overworld();
            if (c == 100) { op(mc, "gamemode creative @a"); op(mc, "op @a"); op(mc, "gamerule doDaylightCycle false"); op(mc, "gamerule doMobSpawning false"); op(mc, "time set 2500"); op(mc, "weather clear"); hide(mc, true);
                s.execute(() -> { try { WorldAdapter w = new WorldAdapter(l); Plan p = new Plan(w); for (int[] q : new int[][]{{105, -181}, {-210, -363}, {592, -215}, {593, 593}, {-109, 620}, {-959, -427}}) SPOTS.add(new int[]{q[0], p.ground(q[0], q[1], 90), q[1]}); } catch (Throwable t) { t.printStackTrace(); } ready = true; }); return; }
            mc.player.getAbilities().flying = true; mc.player.onUpdateAbilities(); if (!ready) return; if (c % 40 == 0) calm(mc); if (busy || Jobs.pending() > 0) return; if (wait-- > 0) { if (wait == 2580 && scene >= 0) aim(mc); if (wait == 1 && scene >= 0) shot(mc, 100 + scene); if (wait > 0) return; }
            scene++; if (scene >= Math.min(SCENES.length, SPOTS.size())) { log("CLIENT DONE"); mc.stop(); return; } int[] v = SCENES[scene], at = SPOTS.get(scene); wait = 2600; busy = true;
            aim(mc);
            s.execute(() -> { Settings q = new Settings(); q.set(K.MODE, v[0]); q.set(K.STYLE, v[1]); q.set(K.V_RADIUS, v[2]); q.set(K.SEED, v[3]); q.set(K.V_WALLS, v[4]); q.set(K.V_DENSITY, 4); q.set(K.DETAIL, 3); Plan p = new Plan(new WorldAdapter(l)); Tool.use(p, q, at[0], at[1], at[2], Dir.SOUTH); Jobs.submit(ME, l, p); log(p.message + " at " + at[1]); busy = false; });
        }
        static void aim(net.minecraft.client.Minecraft mc) {
            int[] v = SCENES[scene], at = SPOTS.get(scene); double a = Math.toRadians(v[5]), px = at[0] + Math.cos(a) * v[6], pz = at[2] + Math.sin(a) * v[6], py = at[1] + v[7], flat = v[6], yaw = Math.toDegrees(Math.atan2(-(at[0] - px), at[2] - pz)), pitch = Math.toDegrees(Math.atan2(v[7] + 5, flat));
            mc.player.getAbilities().flying = true; mc.player.onUpdateAbilities(); op(mc, String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f %.1f %.1f", px, py, pz, yaw, pitch));
        }
        // ---- recording: every client tick is one frame; "tick rate" slows the game so each frame is drawn
        static int f = -1, X = 592, Z = -215, GY; static double camX, camZ, camY, camR = 30, camH = 14, camA = 230; static volatile boolean go;
        static void cam(net.minecraft.client.Minecraft mc, double x, double y, double z, double r, double h, double deg) {
            double a = Math.toRadians(deg), px = x + Math.cos(a) * r, pz = z + Math.sin(a) * r, yaw = Math.toDegrees(Math.atan2(-(x - px), z - pz)), pitch = Math.toDegrees(Math.atan2(h, r));
            op(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f %.2f %.2f", px, y + h, pz, yaw, pitch));
        }
        static void act(net.minecraft.client.Minecraft mc, int x, int z, int up, net.minecraft.core.Direction side, int... kv) {
            Wand.quiet = 4000; MinecraftServer s = mc.getSingleplayerServer(); s.execute(() -> { try { net.minecraft.server.level.ServerPlayer p = s.getPlayerList().getPlayers().get(0); ServerLevel l = s.overworld(); Jobs.flush(); Settings q = new Settings(); q.set(K.REROLL, 0); q.set(K.DETAIL, 3); for (int i = 0; i < kv.length; i += 2) q.set(K.values()[kv[i]], kv[i + 1]);
                Compat.setCfg(Wand.held(p), q.toString()); WorldAdapter w = new WorldAdapter(l); int y = GY + 45; while (y > GY - 20 && w.id(x, y, z).equals("air")) y--; if (up == 0) y = new Plan(w).ground(x, z, GY); Wand.run(p, l, Wand.held(p), new BlockPos(x, y, z), side); } catch (Throwable t) { t.printStackTrace(); } });
        }
        static int k(K v) { return v.ordinal(); }
        static double mix(double a, double b, double t) { t = Math.max(0, Math.min(1, t)); t = t * t * (3 - 2 * t); return a + (b - a) * t; }
        static void menu(int mode, int style, int seed, int page) { Settings s = new Settings(); s.set(K.MODE, mode); s.set(K.STYLE, style); s.set(K.SEED, seed); s.set(K.DETAIL, 3); s.set(K.V_RADIUS, 34); if (page == 3) { s.set(K.C_WALL, 1); s.set(K.C_ROOF, 29); s.set(K.C_TRIM, 3); } if (page == 2) { s.set(K.GRID, 1); s.set(K.G_WIDTH, 2); s.set(K.FLOORS, 2); } WandScreen w = new WandScreen(s.toString()); w.page(page == 1 || page == 3, page == 2, false, null); Compat.setScreen(w); }
        static void video() {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance(); if (mc.player == null || mc.level == null) return; if (++c < 100) return; MinecraftServer s = mc.getSingleplayerServer(); net.minecraft.core.Direction UP = net.minecraft.core.Direction.UP;
            if (c == 100) { op(mc, "gamemode creative @a"); op(mc, "op @a"); op(mc, "gamerule doDaylightCycle false"); op(mc, "gamerule doMobSpawning false"); op(mc, "kill @e[type=!player]"); op(mc, "time set 2500"); op(mc, "weather clear"); op(mc, "tp @a " + X + " 130 " + Z); Compat.command("villagewand give"); }
            if (c < 100 + 900) { mc.player.getAbilities().flying = true; mc.player.onUpdateAbilities(); if (c == 400) s.execute(() -> { GY = new Plan(new WorldAdapter(s.overworld())).ground(X, Z, 100); go = true; }); if (c == 480) cam(mc, X + 45, GY + 4, Z + 6, 34, 18, 250); if (c == 700) cam(mc, X + 45, GY + 4, Z + 6, 34, 18, 340); if (c == 850) cam(mc, X, GY + 3, Z + 6, 26, 12, 235); return; }
            if (!go) return; if (c == 1000) { op(mc, "tick rate 6"); return; } if (c < 1020) return; if (++still < 3 || still < 24 && !drawn(mc)) return; still = 0; f++; filming = true; next = true;
            mc.player.getAbilities().flying = true; int M = k(K.MODE), S = k(K.STYLE), SD = k(K.SEED), G = k(K.GRID), GS = k(K.G_SIZE), FL = k(K.FLOORS), GW = k(K.G_WIDTH), GD = k(K.G_DEPTH), AN = k(K.ANIM), GA = k(K.G_ACTION);
            // 1. menu
            if (f == 0) menu(1, 5, 41, 0); if (f == 22) menu(1, 5, 57, 0); if (f == 40) menu(1, 7, 57, 0); if (f == 58) menu(1, 8, 12, 0); if (f == 76) menu(1, 5, 57, 3); if (f == 104) menu(1, 5, 57, 0); if (f == 118) Compat.setScreen(null);
            // 2. one house
            if (f % 12 == 0) calm(mc); if (f == 128) hide(mc, true);
            if (f <= 250) cam(mc, X, GY + 5, Z + 5, 20, mix(6, 11, f / 250.0), mix(236, 304, (f - 118) / 130.0)); if (f == 126) act(mc, X, Z, 0, UP, M, 1, S, 5, SD, 57, AN, 2, k(K.FACING), 1);
            // 3. grid pieces next to it
            int gx = Math.floorDiv(X + 40, 7) * 7 + 3, gz = Math.floorDiv(Z, 7) * 7 + 3; int[] b = {M, 1, S, 5, SD, 91, G, 1, GS, 7, AN, 1, k(K.FACING), 1};
            if (f > 250 && f <= 580) cam(mc, gx + 6, GY + mix(5, 7, (f - 250) / 200.0), gz + 4, mix(22, 28, (f - 260) / 160.0), mix(9, 14, (f - 260) / 160.0), 232 + (f - 250) * .24);
            if (f == 280) act(mc, gx, gz, 0, UP, b); if (f == 316) act(mc, gx + 7, gz, 0, UP, b); if (f == 352) act(mc, gx, gz + 7, 0, UP, b); if (f == 388) act(mc, gx, gz, 1, UP, b); if (f == 424) act(mc, gx + 14, gz, 0, UP, b); if (f == 460) act(mc, gx + 7, gz + 7, 0, UP, b); if (f == 496) act(mc, gx + 14, gz, 1, UP, b); if (f == 532) act(mc, gx + 14, gz, 1, UP, b);
            if (f == 315 || f == 531 || f == 579) check(mc);
            // 4. a whole village, somewhere else: wait for the land to load before filming goes on
            int vx = -109, vz = 620;
            if (f == 581 && hold < 700) { f--; if (hold++ == 0) { op(mc, "tick rate 20"); op(mc, "tp @a " + vx + " 140 " + vz); go2 = false; } if (hold == 300) s.execute(() -> { GY = new Plan(new WorldAdapter(s.overworld())).ground(vx, vz, 100); go2 = true; }); if (hold > 300 && hold % 20 == 0 && go2) { cam(mc, vx, GY + 4, vz, 62, 44, 190); calm(mc); } if (hold == 690) op(mc, "tick rate 6"); return; }
            if (f > 580) cam(mc, vx, GY + 4, vz, mix(62, 50, (f - 581) / 300.0), mix(44, 29, (f - 581) / 300.0), 190 + (f - 581) * .3);
            if (f == 596) act(mc, vx, vz, 0, UP, M, 0, S, 5, SD, 11, k(K.V_RADIUS), 40, k(K.V_DENSITY), 5, AN, 2); if (f == 899) check(mc);
            if (f > 1 && f <= 940) shot(mc, 10000 + f); if (f == 942) { log("CLIENT DONE"); op(mc, "tick rate 20"); } if (f == 950) mc.stop();
        }
        static int still;
        static boolean drawn(net.minecraft.client.Minecraft mc) { for (String n : new String[]{"hasRenderedAllSections", "hasRenderedAllChunks"}) try { return (Boolean) mc.levelRenderer.getClass().getMethod(n).invoke(mc.levelRenderer); } catch (Throwable t) { /* other version */ } return true; }
        static int hold; static volatile boolean go2;
        static void calm(net.minecraft.client.Minecraft mc) { for (String t : "cow sheep pig chicken horse donkey rabbit wolf fox item".split(" ")) op(mc, "kill @e[type=" + t + "]"); }
        /** Compares the blocks in the world with what the last click planned. */
        static void check(net.minecraft.client.Minecraft mc) {
            MinecraftServer s = mc.getSingleplayerServer(); s.execute(() -> { try { java.lang.reflect.Field pf = Jobs.class.getDeclaredField("PLAYERS"); pf.setAccessible(true); Object pl = ((Map<?, ?>) pf.get(null)).get(s.getPlayerList().getPlayers().get(0).getUUID()); java.lang.reflect.Field uf = pl.getClass().getDeclaredField("undo"); uf.setAccessible(true); Object e = ((java.util.Deque<?>) uf.get(pl)).peek();
                java.lang.reflect.Field a = e.getClass().getDeclaredField("pos"), b = e.getClass().getDeclaredField("after"), n = e.getClass().getDeclaredField("n"); a.setAccessible(true); b.setAccessible(true); n.setAccessible(true); long[] pos = (long[]) a.get(e); Object[] want = (Object[]) b.get(e); int wrong = 0; for (int i = 0; i < n.getInt(e); i++) if (s.overworld().getBlockState(BlockPos.of(pos[i])).getBlock() != ((net.minecraft.world.level.block.state.BlockState) want[i]).getBlock()) wrong++;
                log("CHECK frame " + f + " planned " + n.getInt(e) + " wrong " + wrong + " still queued " + Jobs.pending()); } catch (Throwable t) { log("check failed " + t); } });
        }
        static void hide(net.minecraft.client.Minecraft mc, boolean v) { try { mc.options.getClass().getField("hideGui").setBoolean(mc.options, v); } catch (Throwable t) { log("no hideGui"); } }
        static Object find(Object o, Class<?> want) throws Exception { for (java.lang.reflect.Method m : o.getClass().getMethods()) if (m.getParameterCount() == 0 && want.isAssignableFrom(m.getReturnType())) return m.invoke(o); return null; }
        static void shot(net.minecraft.client.Minecraft mc, int k) {
            try { Class<?> sc = Class.forName("net.minecraft.client.Screenshot"); String all = "";
                for (java.lang.reflect.Method m : sc.getMethods()) { all += m + "\n"; if (!m.getName().equals("grab")) continue; Object[] a = new Object[m.getParameterCount()]; boolean ok = true;
                    for (int q = 0; q < a.length; q++) { Class<?> p = m.getParameterTypes()[q]; if (p == java.io.File.class) a[q] = mc.gameDirectory; else if (p == String.class) a[q] = "shot" + k + ".png"; else if (p == int.class) a[q] = 1; else if (p == java.util.function.Consumer.class) a[q] = (java.util.function.Consumer<Object>) z -> {}; else { a[q] = find(mc, p); if (a[q] == null) a[q] = find(mc.gameRenderer, p); if (a[q] == null) ok = false; } }
                    if (ok) { m.invoke(null, a); if (java.util.Arrays.asList(m.getParameterTypes()).contains(String.class)) return; } }
                if (k == 0) log("screenshot api " + all);
            } catch (Throwable t) { log("shot failed " + t + " " + t.getCause()); } }
        /** Moves the player to open, nearly flat land. */
        static void land(net.minecraft.client.Minecraft mc) {
            MinecraftServer s = mc.getSingleplayerServer(); s.execute(() -> { WorldAdapter w = new WorldAdapter(s.overworld());
                for (int r = 1; r < 14; r++) for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) { if (Math.max(Math.abs(i), Math.abs(j)) != r) continue; int x = i * 40, z = j * 40, lo = 999, hi = -999; boolean ok = true; Plan p = new Plan(w);
                    for (int a = -12; a <= 12 && ok; a += 6) for (int b = -12; b <= 12; b += 6) { int g = p.ground(x + a, z + b, 120); lo = Math.min(lo, g); hi = Math.max(hi, g); if (p.water(x + a, z + b, g) || !p.natural(x + a, g, z + b) || w.id(x + a, g + 6, z + b).contains("leaves")) ok = false; }
                    if (ok && hi - lo <= 4 && lo > 62) { log("land at " + x + " " + lo + " " + z); op(mc, "tp @a " + x + " " + (hi + 11) + " " + (z - 15) + " 0 38"); return; } } log("no land found"); });
        }
        static void set(Object... kv) { Settings s = new Settings(); for (int i = 0; i < kv.length; i += 2) s.set((K) kv[i], (Integer) kv[i + 1]); Compat.command("villagewand cfg " + s); }
        /** Presses real keys through the X server. */
        static void keys(String names) { try { new ProcessBuilder("sh", "-c", "xdotool windowfocus $(xdotool search --name Minecraft | tail -1); for k in " + names + "; do xdotool keydown $k; done; sleep 0.3; for k in " + names + "; do xdotool keyup $k; done").inheritIO().start(); } catch (Throwable t) { log("no xdotool " + t); } }
        static void tick() {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance(); if (mc.player == null || mc.level == null) return; if (++c < 160) return; int k = (c - 160) / 160, r = (c - 160) % 160;
            if (r == 0) {
                if (k == 0) { op(mc, "gamemode creative @a"); op(mc, "op @a"); op(mc, "gamerule doDaylightCycle false"); op(mc, "time set 2000"); op(mc, "weather clear"); op(mc, "tp @a 0 120 -58 0 45"); Compat.command("villagewand give"); }
                else if (k >= 1 && k <= 8) { Settings s = new Settings(); s.set(K.MODE, k - 1); s.set(K.STYLE, new int[]{7, 5, 0, 6, 5, 0, 0, 7}[k - 1]); s.set(K.T_OP, 5); s.set(K.T_POWER, 7); s.set(K.TREE_COUNT, 6); s.set(K.SEED, 4242 + k); s.set(K.DETAIL, 4); s.set(K.V_RADIUS, 34); if (k == 3) { s.set(K.C_WALL, 8); s.set(K.C_ROOF, 19); s.set(K.C_FRAME, 3); s.set(K.C_TRIM, 3); s.set(K.C_CLOTH, 9); } WandScreen w = new WandScreen(s.toString()); if (k == 3) w.page(true, false, false, null); if (k == 4) w.page(true, false, false, K.C_ROOF); if (k == 6) { s.set(K.MODE, 1); w = new WandScreen(s.toString()); w.page(false, false, true, null); } if (k == 5) { s.set(K.MODE, 1); s.set(K.GRID, 1); s.set(K.G_WIDTH, 2); w = new WandScreen(s.toString()); w.page(false, true, false, null); } if (k == 8) { s.set(K.MODE, 1); w = new WandScreen(s.toString()); w.page(false, false, false, K.STYLE); } Compat.setScreen(w); }
                else if (k == 9) { Compat.setScreen(null); Compat.command("villagewand cfg 1,5,0,0,0,2,4"); }
                else if (k == 10) { mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND); }
                else if (k == 11) { keys("ctrl z"); }
                else if (k == 12) { log("KEYS undo presses seen " + Ghost.undos); land(mc); }
                else if (k == 13) { set(K.MODE, 4, K.P_WIDTH, 3); }
                else if (k == 14) { keys("Up"); }
                else if (k == 15) { log("KEYS path width 3 is now " + Settings.parse(Compat.getCfg(Wand.held(mc.player))).get(K.P_WIDTH)); set(K.MODE, 1, K.GRID, 1, K.G_SIZE, 7, K.G_WIDTH, 2); Wand.quiet = 0; }
                else if (k == 16) { set(K.MODE, 1, K.STYLE, 5); Wand.quiet = 0; }
                else if (k == 17) { log("held cfg " + Compat.getCfg(Wand.held(mc.player))); log("CLIENT DONE"); mc.stop(); }
            }
            if (k <= 1) { mc.player.getAbilities().flying = true; mc.player.onUpdateAbilities(); }
            if (r == 140) { shot(mc, k); log("SHOT " + k); }
        }
    }
}
