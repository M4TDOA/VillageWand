package villagewand.forge;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.DeferredRegister;
import villagewand.mc.Compat;
import villagewand.mc.Ghost;
import villagewand.mc.Jobs;
import villagewand.mc.Wand;
import villagewand.mc.WandScreen;

@Mod(Wand.ID)
public final class ForgeMain {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, Wand.ID);
    static { ITEMS.register(Wand.ITEM, () -> Compat.newItem()); }
    public ForgeMain() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus(); ITEMS.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> { if (e.getTabKey().equals(Compat.TOOLS)) e.accept(Wand.item); });
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> Wand.commands(e.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> { if (e.phase == TickEvent.Phase.END) Jobs.tick(e.getServer()); });
        if (FMLEnvironment.dist == Dist.CLIENT) Client.init();
    }
    private static final class Client {
        static void init() { Wand.openMenu = WandScreen::open; MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> { if (e.phase == TickEvent.Phase.END) Ghost.tick(); }); }
    }
}
