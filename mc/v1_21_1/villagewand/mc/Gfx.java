package villagewand.mc;

import java.util.HashMap;
import java.util.Map;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.texture.DynamicTexture;

/** Drawing helpers for the menu (1.21.1). */
public final class Gfx {
    private static final Map<String, ItemStack> STACKS = new HashMap<>();
    private final GuiGraphics g; Gfx(GuiGraphics g) { this.g = g; }
    void fill(int a, int b, int c, int d, int col) { g.fill(a, b, c, d, col); }
    void text(String s, int x, int y, int col, boolean shadow) { g.drawString(Minecraft.getInstance().font, s, x, y, col, shadow); }
    /** false when this Minecraft version does not have the item */
    static boolean has(String id) { return BuiltInRegistries.ITEM.containsKey(ResourceLocation.withDefaultNamespace(id)); }
    private static String pick(String id) { if (has(id)) return id; String a = villagewand.core.Blocks.alternative(id); return a == null ? id : villagewand.core.Blocks.id(a); }
    void item(String id, int x, int y) { g.renderItem(STACKS.computeIfAbsent(id, k -> { ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(pick(k)))); return s.isEmpty() ? new ItemStack(Items.PAPER) : s; }), x, y); }
    private static final Map<String, DynamicTexture> TEX = new HashMap<>();
    static void upload(String name, int[] px, int w, int h) {
        NativeImage n = new NativeImage(w, h, false); for (int i = 0; i < px.length; i++) { int c = px[i]; n.setPixelRGBA(i % w, i / w, c & 0xFF00FF00 | (c & 255) << 16 | c >> 16 & 255); }
        DynamicTexture t = new DynamicTexture(n); t.setFilter(true, false); TEX.put(name, t); Minecraft.getInstance().getTextureManager().register(Compat.id(name), t);
    }
    void image(String name, int x, int y, int w, int h, int u, int v, int uw, int vh, int tw, int th) { RenderSystem.enableBlend(); g.blit(Compat.id(name), x, y, w, h, (float) u, (float) v, uw, vh, tw, th); RenderSystem.disableBlend(); }
}
