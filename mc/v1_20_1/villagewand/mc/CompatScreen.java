package villagewand.mc;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Hides the drawing differences between versions (1.20.1). */
public abstract class CompatScreen extends Screen {
    protected CompatScreen(String t) { super(Component.literal(t)); }
    protected abstract void build(); protected abstract void back(Gfx g); protected abstract void front(Gfx g);
    protected void add(AbstractWidget w) { addRenderableWidget(w); }
    @Override protected void init() { build(); }
    @Override public void render(GuiGraphics g, int mx, int my, float pt) { renderBackground(g); Gfx q = new Gfx(g); back(q); super.render(g, mx, my, pt); front(q); }
}
