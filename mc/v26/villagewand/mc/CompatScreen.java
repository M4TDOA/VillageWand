package villagewand.mc;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Hides the drawing differences between versions (26.4.1). */
public abstract class CompatScreen extends Screen {
    protected CompatScreen(String t) { super(Component.literal(t)); }
    protected abstract void build(); protected abstract void back(Gfx g); protected abstract void front(Gfx g);
    protected void add(AbstractWidget w) { addRenderableWidget(w); }
    @Override protected void init() { build(); }
    @Override public void extractBackground(GuiGraphicsExtractor g) { extractTransparentBackground(g); back(new Gfx(g)); }
    @Override public void extractRenderState(GuiGraphicsExtractor g) { super.extractRenderState(g); front(new Gfx(g)); }
}
