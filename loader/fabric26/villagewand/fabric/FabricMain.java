package villagewand.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import villagewand.mc.Compat;
import villagewand.mc.Jobs;
import villagewand.mc.Wand;

public final class FabricMain implements ModInitializer {
    @Override public void onInitialize() {
        Registry.register(BuiltInRegistries.ITEM, Compat.id(Wand.ITEM), Compat.newItem());
        CreativeModeTabEvents.modifyOutputEvent(Compat.TOOLS).register(e -> e.accept(Wand.item));
        CommandRegistrationCallback.EVENT.register((d, r, e) -> Wand.commands(d));
        ServerTickEvents.END_SERVER_TICK.register(Jobs::tick);
    }
}
