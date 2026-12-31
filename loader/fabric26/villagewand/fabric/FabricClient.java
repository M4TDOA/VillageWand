package villagewand.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import villagewand.mc.Ghost;
import villagewand.mc.Wand;
import villagewand.mc.WandScreen;

public final class FabricClient implements ClientModInitializer {
    @Override public void onInitializeClient() { Wand.openMenu = WandScreen::open; ClientTickEvents.END_CLIENT_TICK.register(c -> Ghost.tick()); }
}
