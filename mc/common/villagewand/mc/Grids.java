package villagewand.mc;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.LevelResource;
import villagewand.core.Grid;

/** Remembers grid buildings in the world folder, one file for each dimension. */
final class Grids {
    private Grids() {}
    private static final Map<Path, Grid> LOADED = new HashMap<>();
    static void clear() { LOADED.clear(); }
    private static Path file(ServerLevel l) { return l.getServer().getWorldPath(LevelResource.ROOT).resolve("villagewand").resolve(l.dimension().toString().replaceAll("[^a-z0-9_]+", "-") + ".txt"); }
    static Grid of(ServerLevel l) {
        return LOADED.computeIfAbsent(file(l), f -> { try { if (Files.exists(f)) return Grid.load(new String(Files.readAllBytes(f), StandardCharsets.UTF_8)); } catch (IOException e) { e.printStackTrace(); } return new Grid(); });
    }
    static void save(ServerLevel l) {
        Path f = file(l), t = f.resolveSibling(f.getFileName() + ".tmp");
        try { Files.createDirectories(f.getParent()); Files.write(t, of(l).save().getBytes(StandardCharsets.UTF_8)); Files.move(t, f, StandardCopyOption.REPLACE_EXISTING); } catch (IOException e) { e.printStackTrace(); }
    }
}
