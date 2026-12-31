package villagewand.mc;

import java.util.HashMap;
import java.util.Map;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureResources;

/** Drawing helpers for the menu (26.4.1). */
public final class Gfx {
    private static final Map<String, ItemStack> STACKS = new HashMap<>();
    private final GuiGraphicsExtractor g; Gfx(GuiGraphicsExtractor g) { this.g = g; }
    void fill(int a, int b, int c, int d, int col) { g.fill(a, b, c, d, col); }
    void text(String s, int x, int y, int col, boolean shadow) { g.text(Minecraft.getInstance().font, s, x, y, col, shadow); }
    /** false when this Minecraft version does not have the item */
    static boolean has(String id) { return BuiltInRegistries.ITEM.containsKey(Identifier.withDefaultNamespace(id)); }
    private static String pick(String id) { if (has(id)) return id; String a = villagewand.core.Blocks.alternative(id); return a == null ? id : villagewand.core.Blocks.id(a); }
    void item(String id, int x, int y) { g.item(STACKS.computeIfAbsent(id, k -> { ItemStack s = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(pick(k)))); return s.isEmpty() ? new ItemStack(Items.PAPER) : s; }), x, y); }
    private static final Map<String, TextureResources> TEX = new HashMap<>();
    static void upload(String name, int[] px, int w, int h) {
        NativeImage n = new NativeImage(w, h, false); for (int i = 0; i < px.length; i++) n.setPixel(i % w, i / w, px[i]); Identifier id = Compat.id(name);
        TextureManager m = Minecraft.getInstance().getTextureManager(); if (TEX.containsKey(name)) m.release(id);
        TextureResources t = TextureResources.from2dImage(() -> "VillageWand " + name, n); TEX.put(name, t); m.registerProvider(id, new ExternalTextureProvider(t));
    }
    void image(String name, int x, int y, int w, int h, int u, int v, int uw, int vh, int tw, int th) { g.blit(GuiPipeline.TEXTURED, Compat.id(name), x, y, (float) u, (float) v, w, h, uw, vh, tw, th); }
}
