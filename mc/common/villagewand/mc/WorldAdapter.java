package villagewand.mc;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import villagewand.core.WorldView;

/** Lets the engine read a Minecraft level, and turns engine block names into block states. */
public final class WorldAdapter implements WorldView {
    // the server and the menu preview use these from different threads
    private static final Map<Block, String> IDS = new ConcurrentHashMap<>();
    private static final Map<String, BlockState> STATES = new HashMap<>();
    private final Level level;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    public WorldAdapter(Level l) { level = l; }

    @Override public String id(int x, int y, int z) {
        if (y < minY() || y >= maxY()) return "air";
        return IDS.computeIfAbsent(level.getBlockState(pos.set(x, y, z)).getBlock(), Compat::blockId);
    }
    @Override public int minY() { return Compat.minY(level); }
    @Override public int maxY() { return Compat.minY(level) + level.getHeight(); }

    /** Falls back to an older or similar block when this version lacks one; null when nothing fits. */
    public static synchronized BlockState state(Level level, String s) {
        if (STATES.containsKey(s)) return STATES.get(s);
        BlockState r = parse(level, s);
        if (r == null) { String a = villagewand.core.Blocks.alternative(s); if (a != null) r = parse(level, a); }
        if (r == null && s.indexOf('[') > 0) r = parse(level, villagewand.core.Blocks.id(s));
        if (r == null) System.err.println("[VillageWand] unknown block " + s);
        STATES.put(s, r);
        return r;
    }
    private static BlockState parse(Level level, String s) {
        if (s.equals("air")) return Blocks.AIR.defaultBlockState();
        try { return BlockStateParser.parseForBlock(level.registryAccess().lookupOrThrow(Registries.BLOCK), "minecraft:" + s, false).blockState(); }
        catch (Exception e) { return null; }
    }
}
