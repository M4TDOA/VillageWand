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
    private static final Identifier IMAGE = Identifier.fromNamespaceAndPath(Wand.ID, "preview"); private static final Map<String, ItemStack> STACKS = new HashMap<>(); private static TextureResources tex;
    private final GuiGraphicsExtractor g; Gfx(GuiGraphicsExtractor g) { this.g = g; }
    void fill(int a, int b, int c, int d, int col) { g.fill(a, b, c, d, col); }
    void text(String s, int x, int y, int col, boolean shadow) { g.text(Minecraft.getInstance().font, s, x, y, col, shadow); }
    /** false when this Minecraft version does not have the item */
    static boolean has(String id) { return BuiltInRegistries.ITEM.containsKey(Identifier.withDefaultNamespace(id)); }
    private static String pick(String id) { if (has(id)) return id; String a = villagewand.core.Blocks.alternative(id); return a == null ? id : villagewand.core.Blocks.id(a); }
    void item(String id, int x, int y) { g.item(STACKS.computeIfAbsent(id, k -> { ItemStack s = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(pick(k)))); return s.isEmpty() ? new ItemStack(Items.PAPER) : s; }), x, y); }
    static boolean hasImage() { return tex != null; }
    static void upload(int[] px, int w, int h) {
        NativeImage n = new NativeImage(w, h, false); for (int i = 0; i < px.length; i++) n.setPixel(i % w, i / w, px[i]);
        TextureManager m = Minecraft.getInstance().getTextureManager(); if (tex != null) m.release(IMAGE);
        tex = TextureResources.from2dImage(() -> "VillageWand preview", n); m.registerProvider(IMAGE, new ExternalTextureProvider(tex));
    }
    void image(int x, int y, int w, int h) { g.blit(GuiPipeline.TEXTURED, IMAGE, x, y, 0f, 0f, w, h, 208, 208, 208, 208); }
}
