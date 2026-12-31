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
            else if (step == 2) { int miss = 0, n = 0; Map<String, Integer> w = new TreeMap<>(); for (Map.Entry<Long, String> e : big.edits.entrySet()) { long k = e.getKey(); BlockState want = WorldAdapter.state(l, e.getValue()), got = l.getBlockState(new BlockPos(Plan.kx(k), Plan.ky(k), Plan.kz(k))); n++; if (want.getBlock() != got.getBlock()) { miss++; w.merge(e.getValue() + " -> " + Compat.blockId(got.getBlock()), 1, Integer::sum); } } log("placed " + n + " wrong " + miss + " " + w); if (miss > n / 100) bad++; Jobs.undo(ME); step = 3; }
            else if (step == 3) { int miss = 0; for (Map.Entry<Long, BlockState> e : before.entrySet()) { long k = e.getKey(); if (l.getBlockState(new BlockPos(Plan.kx(k), Plan.ky(k), Plan.kz(k))).getBlock() != e.getValue().getBlock()) miss++; } log("undo left " + miss + " different"); if (miss > 50) bad++; Jobs.redo(ME); step = 4; }
            else if (step == 4) { for (int m = 1; m < 8; m++) for (int st = 0; st < 18; st++) { Settings c = new Settings(); c.set(K.MODE, m); c.set(K.STYLE, st); c.set(K.T_OP, st % 12); c.set(K.TREE_COUNT, 5); c.set(K.SEED, st * 31); int x = 70 + st % 6 * 4, z = m * 10; if (m == 4 || m == 5) { c.set(K.HAS, 1); c.set(K.PX, x - 20); c.set(K.PY, 70); c.set(K.PZ, z - 20); } Plan p = new Plan(new WorldAdapter(l)); Tool.use(p, c, x, p.ground(x, z, 100), z, Dir.NORTH); Jobs.submit(ME, l, p); } step = 5; log("all modes queued"); }
            else if (step == 5) { log(bad == 0 ? "SERVER PASS" : "SERVER FAIL"); step = 6; s.halt(false); }
        } catch (Throwable e) { e.printStackTrace(); log("SERVER FAIL " + e); step = 9; s.halt(false); }
    }
    static void client() { if (CLIENT) ClientSide.tick(); }
    private static final class ClientSide {
        static int c;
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
                if (k == 0) { Compat.command("gamemode creative"); Compat.command("villagewand give"); Compat.command("tp @s 0 125 -62 0 42"); Compat.command("time set 3000"); Compat.command("weather clear"); }
                else if (k >= 1 && k <= 8) { Settings s = new Settings(); s.set(K.MODE, k - 1); s.set(K.STYLE, new int[]{7, 5, 0, 6, 5, 0, 0, 7}[k - 1]); s.set(K.T_OP, 5); s.set(K.T_POWER, 7); s.set(K.TREE_COUNT, 6); s.set(K.SEED, 4242 + k); s.set(K.V_RADIUS, 34); Compat.setScreen(new WandScreen(s.toString())); }
                else if (k == 9) { Compat.setScreen(null); Compat.command("villagewand cfg 1,5"); }
                else if (k == 10) { mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND); }
                else if (k == 11) { net.minecraft.world.phys.BlockHitResult h = Wand.look(mc.player); log("at " + mc.player.position() + " hit " + (h == null ? "none" : h.getBlockPos())); log("held cfg " + Compat.getCfg(Wand.held(mc.player))); log("CLIENT DONE"); mc.stop(); }
            }
            if (k <= 1) { mc.player.getAbilities().flying = true; mc.player.onUpdateAbilities(); mc.options.hideGui = false; }
            if (r == 45) { shot(mc, k); log("SHOT " + k); }
        }
    }
}
