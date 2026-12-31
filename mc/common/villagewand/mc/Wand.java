package villagewand.mc;

import java.util.List;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import villagewand.core.Dir;
import villagewand.core.Grid;
import villagewand.core.Plan;
import villagewand.core.Settings;
import villagewand.core.Settings.K;
import villagewand.core.Tool;

/** Shared behaviour of the wand on every loader. */
public final class Wand {
    private Wand() {}
    public static final String ID = "villagewand", ITEM = "village_wand";
    public static final double REACH = 128;
    public static Item item;
    /** set by the client entry point */
    public static Runnable openMenu = () -> {};
    /** ticks during which the outline stays hidden, so it does not cover what was just built */
    public static int quiet;

    public static BlockHitResult look(Player p) {
        HitResult h = p.pick(REACH, 1f, false); return h instanceof BlockHitResult && h.getType() == HitResult.Type.BLOCK ? (BlockHitResult) h : null;
    }
    public static Dir dir(Player p) { return Dir.valueOf(p.getDirection().name()); }
    public static boolean allowed(Player p) { return p.getAbilities().instabuild; }

    public static void use(Level level, Player player, ItemStack stack) {
        if (Compat.client(level)) { if (player.isShiftKeyDown()) openMenu.run(); else { int m = Settings.parse(Compat.getCfg(stack)).get(K.MODE); quiet = m < 4 ? 50 : 0; } return; }
        if (player.isShiftKeyDown() || !(player instanceof ServerPlayer)) return;
        if (!allowed(player)) { Compat.overlay(player, "The Village Wand only builds in Creative mode"); return; }
        BlockHitResult hit = look(player); if (hit == null) { Compat.overlay(player, "Aim at the ground. Sneak + right-click opens the menu"); return; }
        run((ServerPlayer) player, (ServerLevel) level, stack, hit.getBlockPos(), hit.getDirection());
    }
    public static int run(ServerPlayer player, ServerLevel level, ItemStack stack, BlockPos at, Direction side) {
        String cfg = Compat.getCfg(stack); Settings s = Settings.parse(cfg); int mode = s.get(K.MODE); if (mode == 4 || mode == 5) { Lines.click(player.getUUID(), level, s, at.getX(), at.getY(), at.getZ()); return 0; } int speed = s.get(K.MODE) == 6 ? 0 : s.get(K.ANIM); Jobs.flush();
        Plan plan = new Plan(new WorldAdapter(level)); Grid grid = Tool.onGrid(s) ? Grids.of(level) : null; List<Object> before = grid == null ? null : grid.snapshot();
        Tool.use(plan, s, at.getX(), at.getY(), at.getZ(), dir(player), side.getStepX(), side.getStepY(), side.getStepZ(), grid); int n = Jobs.submit(player.getUUID(), level, plan, speed, grid, before);
        if (grid != null) Grids.save(level);
        String now = s.toString(); if (!now.equals(cfg)) Compat.setCfg(stack, now);
        Compat.overlay(player, plan.message + (n > 0 ? " (" + n + " blocks)" : "")); return n;
    }
    public static ItemStack held(Player p) {
        for (InteractionHand h : InteractionHand.values()) if (p.getItemInHand(h).getItem() == item) return p.getItemInHand(h);
        return ItemStack.EMPTY;
    }

    public static void commands(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal(ID)
            .then(Commands.literal("undo").executes(c -> history(c.getSource(), true)))
            .then(Commands.literal("redo").executes(c -> history(c.getSource(), false)))
            .then(Commands.literal("finish").executes(c -> { ServerPlayer p = c.getSource().getPlayer(); if (p == null) return 0; Lines.finish(p.getUUID()); ItemStack s = held(p); if (!s.isEmpty()) { Settings q = Settings.parse(Compat.getCfg(s)); q.set(K.HAS, 0); Compat.setCfg(s, q.toString()); } return 1; }))
            .then(Commands.literal("give").executes(c -> { ServerPlayer p = c.getSource().getPlayer(); if (p == null || !allowed(p)) return 0; p.getInventory().add(new ItemStack(item)); return 1; }))
            .then(Commands.literal("cfg").then(Commands.argument("v", Compat.text()).executes(c -> {
                ServerPlayer p = c.getSource().getPlayer(); if (p == null) return 0; ItemStack s = held(p); if (s.isEmpty()) return 0;
                Settings old = Settings.parse(Compat.getCfg(s)), now = Settings.parse(StringArgumentType.getString(c, "v")); for (K k : new K[]{K.HAS, K.PX, K.PY, K.PZ}) now.set(k, old.get(k)); Compat.setCfg(s, now.toString()); if (allowed(p)) Lines.changed(p.getUUID(), now); return 1; }))));
    }
    private static int history(CommandSourceStack src, boolean undo) {
        ServerPlayer p = src.getPlayer(); if (p == null) return 0; if (!allowed(p)) { Compat.overlay(p, "Creative mode only"); return 0; }
        int speed = Math.min(1, Settings.parse(Compat.getCfg(held(p))).get(K.ANIM));
        if (undo ? Lines.undo(p.getUUID()) : Lines.redo(p.getUUID())) return 1;
        boolean ok = undo ? Jobs.undo(p.getUUID(), speed) : Jobs.redo(p.getUUID(), speed); if (ok) Grids.save(src.getLevel()); Compat.overlay(p, ok ? (undo ? "Undone" : "Redone") : (undo ? "Nothing to undo" : "Nothing to redo")); return ok ? 1 : 0;
    }
}
