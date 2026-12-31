package villagewand.neoforge;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import villagewand.mc.Compat;
import villagewand.mc.Jobs;
import villagewand.mc.Wand;

@Mod(Wand.ID)
public final class NeoMain {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, Wand.ID);
    static { ITEMS.register(Wand.ITEM, () -> Compat.newItem()); }
    public NeoMain(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> { if (e.getTabKey().equals(Compat.TOOLS)) e.accept(Wand.item); });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> Wand.commands(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> Jobs.tick(e.getServer()));
    }
}
