package villagewand.mc;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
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
    private static String key = ""; private static Blueprint print; private static int time;

    public static void tick() {
        Hook.client(); Minecraft mc = Minecraft.getInstance(); LocalPlayer p = mc.player; if (p == null || mc.level == null || ++time % 5 != 0) return;
        if (Wand.quiet > 0) { Wand.quiet -= 5; return; }
        ItemStack st = Wand.held(p); if (st.isEmpty() || !Wand.allowed(p)) return; BlockHitResult hit = Wand.look(p); if (hit == null) return;
        Settings s = Settings.parse(Compat.getCfg(st)); int m = s.get(K.MODE); BlockPos at = hit.getBlockPos(); Level l = mc.level; double y = at.getY() + 1.15;
        if (Tool.onGrid(s)) { // the grid cells the next piece will fill
            int n = s.get(K.G_SIZE); net.minecraft.core.Direction side = hit.getDirection(); boolean add = s.get(K.G_ACTION) == 0; int cx = Math.floorDiv(at.getX() + (add ? side.getStepX() : 0), n), cz = Math.floorDiv(at.getZ() + (add ? side.getStepZ() : 0), n);
            List<int[]> cells = add ? villagewand.core.Grid.piece(s, cx, cz, Wand.dir(p)) : java.util.Collections.singletonList(new int[]{cx, cz}); ParticleOptions c = add ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.FLAME;
            for (int[] q : cells) for (int i = 0; i <= n; i++) { double x0 = q[0] * n, z0 = q[1] * n; dot(l, c, x0 + i, y, z0); dot(l, c, x0 + i, y, z0 + n); dot(l, c, x0, y, z0 + i); dot(l, c, x0 + n, y, z0 + i); if (i > 0 && i <= 4) for (int k = 0; k < 4; k++) dot(l, c, x0 + (k & 1) * n, y + i, z0 + (k >> 1) * n); }
        } else if (m >= 1 && m <= 3) {
            String k = s.toString(); if (!k.equals(key)) { key = k; print = Building.generate(Tool.building(s)); }
            Dir f = Tool.facing(s, Wand.dir(p)); List<int[]> cells = Placer.cells(print, at.getX(), at.getZ(), f); java.util.HashSet<Long> set = new java.util.HashSet<>(); for (int[] c : cells) set.add(Plan.key(c[0], 0, c[1]));
            int top = Math.min(40, print.bounds(false)[4]); Plan w = new Plan(new WorldAdapter(l));
            for (int[] c : cells) for (Dir d : Dir.ALL) if (!set.contains(Plan.key(c[0] + d.dx, 0, c[1] + d.dz))) {
                int g = w.ground(c[0], c[1], at.getY()); double px = c[0] + .5 + d.dx * .5, pz = c[1] + .5 + d.dz * .5; dot(l, ParticleTypes.HAPPY_VILLAGER, px, Math.max(g, at.getY()) + 1.15, pz);
                Dir e = d.turn(1); if (!set.contains(Plan.key(c[0] + e.dx, 0, c[1] + e.dz))) for (int h = 1; h <= top; h += 2) dot(l, ParticleTypes.HAPPY_VILLAGER, c[0] + .5 + (d.dx + e.dx) * .5, y + h, c[1] + .5 + (d.dz + e.dz) * .5);
            }
            for (int i = 0; i < 3; i++) dot(l, ParticleTypes.FLAME, at.getX() + .5 + f.dx * i * .6, y, at.getZ() + .5 + f.dz * i * .6); // front door
        } else if (m == 4 || m == 5) {
            ring(l, at, m == 4 ? s.get(K.P_WIDTH) / 2.0 : s.get(K.R_WIDTH) / 2.0, y);
            if (s.on(K.HAS)) { double dx = at.getX() - s.get(K.PX), dz = at.getZ() - s.get(K.PZ), dy = at.getY() - s.get(K.PY), len = Math.hypot(dx, dz); if (len < 256) for (double t = 0; t < len; t += 1.5) dot(l, ParticleTypes.END_ROD, s.get(K.PX) + .5 + dx * t / len, s.get(K.PY) + 1.6 + dy * t / len, s.get(K.PZ) + .5 + dz * t / len); }
        } else ring(l, at, m == 0 ? s.get(K.V_RADIUS) : m == 6 ? s.get(K.T_RADIUS) : s.get(K.TREE_COUNT) == 1 ? 1 : s.get(K.TREE_SPREAD), y);
    }
    private static void ring(Level l, BlockPos c, double r, double y) {
        int n = (int) Math.max(12, Math.min(160, r * 5)); Plan w = new Plan(new WorldAdapter(l)); for (int i = 0; i < n; i++) { double a = Math.PI * 2 * i / n, x = c.getX() + .5 + Math.cos(a) * r, z = c.getZ() + .5 + Math.sin(a) * r; dot(l, ParticleTypes.HAPPY_VILLAGER, x, w.ground((int) Math.floor(x), (int) Math.floor(z), c.getY()) + 1.2, z); }
    }
    private static void dot(Level l, ParticleOptions t, double x, double y, double z) { l.addParticle(t, x, y, z, 0, 0, 0); }
}
