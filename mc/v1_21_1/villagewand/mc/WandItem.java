package villagewand.mc;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class WandItem extends Item {
    public WandItem(Properties p) { super(p); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) { ItemStack s = player.getItemInHand(hand); Wand.use(level, player, s); return InteractionResultHolder.sidedSuccess(s, level.isClientSide); }
    @Override public boolean isFoil(ItemStack s) { return true; }
}
