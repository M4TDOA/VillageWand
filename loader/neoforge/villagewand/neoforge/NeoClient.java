package villagewand.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import villagewand.mc.Ghost;
import villagewand.mc.Wand;
import villagewand.mc.WandScreen;

@Mod(value = Wand.ID, dist = Dist.CLIENT)
public final class NeoClient {
    public NeoClient() { Wand.openMenu = WandScreen::open; NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> Ghost.tick()); }
}
