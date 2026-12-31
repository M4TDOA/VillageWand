package villagewand.mc;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class WandItem extends Item {
    public WandItem(Properties p) { super(p); }
    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) { ItemStack s = player.getItemInHand(hand); Wand.use(level, player, s); return InteractionResult.SUCCESS; }
    @Override public boolean isFoil(ItemStack s) { return true; }
}
