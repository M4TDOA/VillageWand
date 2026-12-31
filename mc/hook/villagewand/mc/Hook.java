package villagewand.mc;

import java.nio.file.*; import java.util.*;
import net.minecraft.core.BlockPos; import net.minecraft.server.MinecraftServer; import net.minecraft.server.level.ServerLevel; import net.minecraft.world.level.block.state.BlockState;
import villagewand.core.*; import villagewand.core.Settings.K;

/** Self-test used by the build server only. */
final class Hook {
    private static int t, step; private static final UUID ME = new UUID(1, 2); private static Map<Long, BlockState> before; private static Plan big; private static int bad;
    static void log(String s) { System.out.println("[SELFTEST] " + s); }
    private static final boolean SERVER = "server".equals(System.getProperty("villagewand.selftest")), CLIENT = "client".equals(System.getProperty("villagewand.selftest"));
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
            else if (step == 5) { log(bad == 0 ? "SERVER PASS" : "SERVER FAIL"); step = 6; s.halt(false); }
        } catch (Throwable e) { e.printStackTrace(); log("SERVER FAIL " + e); step = 9; s.halt(false); }
    }
    static void client() { if (CLIENT) ClientSide.tick(); else if ("gallery".equals(System.getProperty("villagewand.selftest"))) ClientSide.gallery(); }
    private static final class ClientSide {
        static int c;
        static void op(net.minecraft.client.Minecraft mc, String cmd) { MinecraftServer s = mc.getSingleplayerServer(); s.execute(() -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), cmd)); }
        // scene: mode, style, size or radius, seed, walls, camera angle in degrees, distance, height
        static final int[][] SCENES = {{0, 5, 40, 11, 1, 215, 50, 34}, {0, 7, 36, 23, 0, 140, 44, 28}, {0, 0, 38, 7, 0, 40, 46, 26}, {0, 6, 36, 31, 1, 300, 46, 28}, {0, 8, 36, 12, 0, 200, 44, 26}, {0, 13, 34, 5, 0, 120, 40, 24}, {0, 2, 36, 17, 0, 60, 44, 26}, {0, 9, 34, 41, 0, 250, 40, 22}};
        static int scene = -1, wait, found; static final java.util.List<int[]> SPOTS = new ArrayList<>(); static volatile boolean ready, busy;
        static void gallery() {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance(); if (mc.player == null || mc.level == null) return; if (++c < 100) return; MinecraftServer s = mc.getSingleplayerServer(); ServerLevel l = s.overworld();
            if (c == 100) { op(mc, "gamemode creative @a"); op(mc, "op @a"); op(mc, "gamerule doDaylightCycle false"); op(mc, "gamerule doMobSpawning false"); op(mc, "time set 2500"); op(mc, "weather clear"); hide(mc, true);
                s.execute(() -> { try { WorldAdapter w = new WorldAdapter(l); Plan p = new Plan(w); for (int[] q : new int[][]{{105, -181}, {-210, -363}, {592, -215}, {593, 593}, {-109, 620}, {-959, -427}}) SPOTS.add(new int[]{q[0], p.ground(q[0], q[1], 90), q[1]}); } catch (Throwable t) { t.printStackTrace(); } ready = true; }); return; }
            if (!ready) return; if (busy || Jobs.pending() > 0) return; if (wait-- > 0) { if (wait == 480 && scene >= 0) aim(mc); if (wait == 1 && scene >= 0) shot(mc, 100 + scene); if (wait > 0) return; }
            scene++; if (scene >= Math.min(SCENES.length, SPOTS.size())) { log("CLIENT DONE"); mc.stop(); return; } int[] v = SCENES[scene], at = SPOTS.get(scene); wait = 500; busy = true;
            aim(mc);
            s.execute(() -> { Settings q = new Settings(); q.set(K.MODE, v[0]); q.set(K.STYLE, v[1]); q.set(K.V_RADIUS, v[2]); q.set(K.SEED, v[3]); q.set(K.V_WALLS, v[4]); q.set(K.V_DENSITY, 4); q.set(K.DETAIL, 3); Plan p = new Plan(new WorldAdapter(l)); Tool.use(p, q, at[0], at[1], at[2], Dir.SOUTH); Jobs.submit(ME, l, p); log(p.message + " at " + at[1]); busy = false; });
        }
        static void aim(net.minecraft.client.Minecraft mc) {
            int[] v = SCENES[scene], at = SPOTS.get(scene); double a = Math.toRadians(v[5]), px = at[0] + Math.cos(a) * v[6], pz = at[2] + Math.sin(a) * v[6], py = at[1] + v[7], flat = v[6], yaw = Math.toDegrees(Math.atan2(-(at[0] - px), at[2] - pz)), pitch = Math.toDegrees(Math.atan2(v[7] - 3, flat));
            mc.player.getAbilities().flying = true; mc.player.onUpdateAbilities(); op(mc, String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f %.1f %.1f", px, py, pz, yaw, pitch));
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
        static void tick() {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance(); if (mc.player == null || mc.level == null) return; if (++c < 160) return; int k = (c - 160) / 70, r = (c - 160) % 70;
            if (r == 0) {
                if (k == 0) { op(mc, "gamemode creative @a"); op(mc, "op @a"); op(mc, "gamerule doDaylightCycle false"); op(mc, "time set 2000"); op(mc, "weather clear"); op(mc, "tp @a 0 120 -58 0 45"); Compat.command("villagewand give"); }
                else if (k >= 1 && k <= 8) { Settings s = new Settings(); s.set(K.MODE, k - 1); s.set(K.STYLE, new int[]{7, 5, 0, 6, 5, 0, 0, 7}[k - 1]); s.set(K.T_OP, 5); s.set(K.T_POWER, 7); s.set(K.TREE_COUNT, 6); s.set(K.SEED, 4242 + k); s.set(K.DETAIL, 4); s.set(K.V_RADIUS, 34); if (k == 3) { s.set(K.C_WALL, 8); s.set(K.C_ROOF, 19); s.set(K.C_FRAME, 3); s.set(K.C_TRIM, 3); s.set(K.C_CLOTH, 9); } WandScreen w = new WandScreen(s.toString()); if (k == 3) w.page(true, false, null); if (k == 4) w.page(true, false, K.C_ROOF); Compat.setScreen(w); }
                else if (k == 9) { Compat.setScreen(null); Compat.command("villagewand cfg 1,5,0,0,0,2,4"); }
                else if (k == 10) { mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND); }
                else if (k == 11) { net.minecraft.world.phys.BlockHitResult h = Wand.look(mc.player); log("at " + mc.player.position() + " hit " + (h == null ? "none" : h.getBlockPos())); log("held cfg " + Compat.getCfg(Wand.held(mc.player))); log("CLIENT DONE"); mc.stop(); }
            }
            if (k <= 1) { mc.player.getAbilities().flying = true; mc.player.onUpdateAbilities(); }
            if (r == 45) { shot(mc, k); log("SHOT " + k); }
        }
    }
}
