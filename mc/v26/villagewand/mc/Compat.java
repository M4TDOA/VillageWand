package villagewand.mc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.resources.Identifier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;

/** The few calls that differ between Minecraft versions (26.4.1). */
public final class Compat {
    private Compat() {}
    public static Identifier id(String p) { return Identifier.fromNamespaceAndPath(Wand.ID, p); }
    public static final ResourceKey<CreativeModeTab> TOOLS = ResourceKey.create(Registries.CREATIVE_MODE_TAB, tab("tools_and_utilities"));
    private static Identifier tab(String p) { return Identifier.withDefaultNamespace(p); }
    public static Item newItem() { return Wand.item = new WandItem(new Item.Properties().stacksTo(1).setId(ResourceKey.create(Registries.ITEM, id(Wand.ITEM)))); }
    /** Text that runs to the end of a command. */
    public static com.mojang.brigadier.arguments.ArgumentType<String> text() { return net.minecraft.commands.arguments.StringArgument.greedyString(); }
    public static String blockId(Block b) { Identifier k = BuiltInRegistries.BLOCK.getKey(b); return k.getNamespace().equals("minecraft") ? k.getPath() : k.toString(); }
    public static int minY(Level l) { return l.getMinY(); }
    public static boolean client(Level l) { return l.isClientSide(); }
    private static final String TAG = "VillageWand";
    public static String getCfg(ItemStack s) { CustomData d = s.get(DataComponents.CUSTOM_DATA); return d == null ? "" : d.copyTag().getStringOr(TAG, ""); }
    public static void setCfg(ItemStack s, String v) { CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putString(TAG, v)); }
    /** One steady, colored dot of an outline, visible from far away. Client only. */
    public static void dot(Level l, int rgb, float size, double x, double y, double z) { l.addParticle(new net.minecraft.core.particles.DustParticleOptions(rgb, size), true, true, x, y, z, 0, 0, 0); }
    public static void overlay(Player p, String t) { p.sendOverlayMessage(Component.literal(t)); }
    /** The sound and dust of a block being placed or broken by hand. */
    public static void effect(ServerLevel l, BlockPos p, BlockState s, boolean broken, boolean sound) {
        l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), p.getX() + .5, p.getY() + .5, p.getZ() + .5, broken ? 6 : 3, .3, .3, .3, .05);
        if (sound) { BlockSoundSet t = s.getSounds(l); (broken ? t.breakSound() : t.placeSound()).ifPresent(h -> l.playSound(null, p.getX() + .5, p.getY() + .5, p.getZ() + .5, h, SoundSource.BLOCKS, (t.volume() + 1) / 3, t.pitch() * .8f)); }
    }
    public static void summonVillager(ServerLevel l, int x, int y, int z) { MinecraftServer s = l.getServer(); s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withLevel(l).withSuppressedOutput(), "summon minecraft:villager " + x + " " + y + " " + z); }
    /** Client side helpers, kept apart so a dedicated server never loads them. */
    public static void setScreen(Object s) { Client.setScreen(s); }
    public static void command(String c) { Client.command(c); }
    /** 1 while Ctrl+Z is down, 2 for Ctrl+Y or Ctrl+Shift+Z, otherwise 0. Cmd on a Mac. */
    public static int shortcut() { return Client.shortcut(); }
    /** Arrow key that is down: 1 up, 2 down, 3 right, 4 left, otherwise 0. */
    public static int arrow() { return Client.down(com.mojang.blaze3d.platform.InputConstants.KEY_UP) ? 1 : Client.down(com.mojang.blaze3d.platform.InputConstants.KEY_DOWN) ? 2 : Client.down(com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT) ? 3 : Client.down(com.mojang.blaze3d.platform.InputConstants.KEY_LEFT) ? 4 : 0; }
    private static final class Client {
        static boolean down(int k) { return com.mojang.blaze3d.platform.InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), k); }
        static int shortcut() {
            if (!Minecraft.getInstance().hasControlDown()) return 0; boolean z = down(com.mojang.blaze3d.platform.InputConstants.KEY_Z);
            return down(com.mojang.blaze3d.platform.InputConstants.KEY_Y) || z && Minecraft.getInstance().hasShiftDown() ? 2 : z ? 1 : 0;
        }
        static void setScreen(Object s) { Minecraft.getInstance().gui.setScreen((Screen) s); }
        static void command(String c) { if (Minecraft.getInstance().player != null) Minecraft.getInstance().player.connection.sendCommand(c); }
    }
}
