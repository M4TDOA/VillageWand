package villagewand.core;

import java.util.ArrayList;
import java.util.List;

/** Furniture for each building kind. */
final class Interior {
    private Interior() {}

    static String[] goods(Kind k) {
        switch (k) {
            case BAKERY: return a("hay_block[axis=y]", "composter", "barrel[facing=up]", "pumpkin");
            case BLACKSMITH: return a("anvil[facing=north]", "grindstone[face=floor,facing=north]", "cauldron", "barrel[facing=up]", "iron_block");
            case BUTCHER: return a("smoker[facing=north]", "barrel[facing=up]", "hay_block[axis=y]");
            case LIBRARY: return a("chiseled_bookshelf[facing=north]", "lectern[facing=north]", "potted_fern");
            case FLETCHER: return a("fletching_table", "target", "barrel[facing=up]");
            case CARTOGRAPHER: return a("cartography_table", "barrel[facing=up]", "potted_bamboo");
            case MASON: return a("stonecutter[facing=north]", "chiseled_stone_bricks", "polished_andesite", "bricks");
            case WEAVER: return a("loom[facing=north]", "white_wool", "blue_wool", "yellow_wool", "red_wool");
            case APOTHECARY: return a("cauldron", "potted_brown_mushroom", "potted_red_mushroom", "potted_allium", "barrel[facing=up]");
            case TAVERN: return a("barrel[facing=up]", "barrel[facing=north]", "spruce_stairs[facing=south]");
            case FISHMONGER: return a("barrel[facing=up]", "cauldron", "dried_kelp_block", "blue_ice");
            case FLORIST: return a("potted_poppy", "potted_allium", "potted_blue_orchid", "potted_red_tulip", "potted_cornflower", "flowering_azalea_leaves[persistent=true]");
            case TOOLSMITH: return a("smithing_table", "grindstone[face=floor,facing=north]", "barrel[facing=up]");
            default: return a("barrel[facing=up]", "pumpkin", "melon", "hay_block[axis=y]", "composter");
        }
    }
    private static String[] a(String... s) { return s; }

    /** Work blocks against the walls; "F" is replaced by the direction into the room. */
    private static String[] work(Kind k) {
        switch (k) {
            case BAKERY: return a("furnace[facing=F]", "smoker[facing=F]", "furnace[facing=F]", "barrel[facing=up]", "crafting_table", "hay_block[axis=y]", "composter");
            case BLACKSMITH: return a("blast_furnace[facing=F]", "blast_furnace[facing=F]", "anvil[facing=F]", "cauldron", "grindstone[face=floor,facing=F]", "barrel[facing=up]", "smithing_table");
            case BUTCHER: return a("smoker[facing=F]", "smoker[facing=F]", "barrel[facing=up]", "cauldron", "crafting_table");
            case LIBRARY: return a("bookshelf^bookshelf", "bookshelf^bookshelf", "lectern[facing=F]", "bookshelf^bookshelf", "chiseled_bookshelf[facing=F]^bookshelf", "enchanting_table");
            case FLETCHER: return a("fletching_table", "target", "barrel[facing=up]", "crafting_table", "chest[facing=F]");
            case CARTOGRAPHER: return a("cartography_table", "bookshelf^bookshelf", "lectern[facing=F]", "chest[facing=F]", "loom[facing=F]");
            case MASON: return a("stonecutter[facing=F]", "furnace[facing=F]", "polished_andesite", "bricks", "chest[facing=F]");
            case WEAVER: return a("loom[facing=F]", "loom[facing=F]", "white_wool^blue_wool", "red_wool^yellow_wool", "chest[facing=F]");
            case APOTHECARY: return a("brewing_stand", "cauldron", "bookshelf^bookshelf", "chest[facing=F]", "barrel[facing=up]^potted_red_mushroom");
            case TAVERN: return a("barrel[facing=F]^barrel[facing=F]", "barrel[facing=F]^barrel[facing=F]", "smoker[facing=F]", "cauldron", "barrel[facing=up]");
            case FISHMONGER: return a("barrel[facing=up]", "barrel[facing=up]", "smoker[facing=F]", "cauldron", "dried_kelp_block");
            case FLORIST: return a("composter", "moss_block^potted_poppy", "moss_block^potted_allium", "moss_block^potted_fern", "chest[facing=F]");
            case GENERAL: return a("barrel[facing=F]^barrel[facing=F]", "chest[facing=F]", "bookshelf", "crafting_table", "barrel[facing=up]", "composter");
            case TOOLSMITH: return a("smithing_table", "grindstone[face=floor,facing=F]", "anvil[facing=F]", "furnace[facing=F]", "chest[facing=F]");
            case BARN: case STABLE: return a("hay_block[axis=y]^hay_block[axis=x]", "hay_block[axis=y]", "composter", "barrel[facing=up]", "cauldron");
            case WAREHOUSE: return a("barrel[facing=F]^barrel[facing=F]", "chest[facing=F]", "barrel[facing=up]^barrel[facing=up]", "hay_block[axis=y]");
            case WINDMILL: return a("hay_block[axis=y]", "barrel[facing=up]", "composter", "grindstone[face=floor,facing=F]");
            case TOWNHALL: return a("bookshelf^bookshelf", "lectern[facing=F]", "cartography_table", "chest[facing=F]");
            default: return a("furnace[facing=F]", "crafting_table", "chest[facing=F]", "smoker[facing=F]", "barrel[facing=up]", "bookshelf^bookshelf", "cauldron", "loom[facing=F]", "barrel[facing=up]^potted_fern");
        }
    }
    private static final String[] BED = {"chest[facing=F]", "bookshelf", "barrel[facing=up]^potted_azure_bluet", "crafting_table", "bookshelf^bookshelf"};

    static void furnish(Blueprint b, Style st, Rng r, Kind kind, int size, boolean[][][] in, int maxF, String floor, String post, String trim, String fence, String colors, int detail) {
        String[] cols = colors.split(","); int H = Building.H; String col = r.pick(cols);
        for (int l = 0; l < maxF; l++) {
            List<int[]> wallCells = new ArrayList<>(), all = new ArrayList<>();
            for (int i = 1; i < Building.SPAN - 1; i++) for (int j = 1; j < Building.SPAN - 1; j++) if (in[i][j][l]) {
                int x = i - Building.OFF, z = j - Building.OFF; all.add(new int[]{x, z});
                if (l == 0 && Math.abs(x - b.doorX) <= 1 && z - b.innerZ <= 2 && z > b.innerZ) continue;
                for (Dir d : new Dir[]{Dir.SOUTH, Dir.WEST, Dir.EAST, Dir.NORTH}) if (!in[i + d.dx][j + d.dz][l] && in[i - d.dx][j - d.dz][l]) { wallCells.add(new int[]{x, z, d.ordinal()}); break; }
            }
            if (all.isEmpty()) continue;
            for (int i = wallCells.size() - 1; i > 0; i--) { int j = r.i(i + 1); int[] t = wallCells.get(i); wallCells.set(i, wallCells.get(j)); wallCells.set(j, t); }
            int y = l * H + 1;
            boolean sleep = kind.group == 0 && (l > 0 || maxF == 1) || kind.group == 1 && l > 0 || kind == Kind.WINDMILL && l == 1;
            int beds = !sleep ? 0 : Math.min(1 + all.size() / 22, 4);
            for (int[] c : wallCells) {
                if (beds <= 0) break; Dir w = Dir.ALL[c[2]], in1 = w.opposite(); int fx = c[0] + in1.dx, fz = c[1] + in1.dz;
                if (!b.free(c[0], y, c[1]) || !b.free(fx, y, fz) || !in[fx + Building.OFF][fz + Building.OFF][l] || l == 0 && Math.abs(fx - b.doorX) <= 1 && fz - b.innerZ <= 2) continue;
                b.set(c[0], y, c[1], col + "_bed[facing=" + w.id() + ",part=head]"); b.set(fx, y, fz, col + "_bed[facing=" + w.id() + ",part=foot]"); beds--; b.beds++;
            }
            String[] items = l == 0 ? work(kind) : BED; int k = 0, max = Math.max(detail == 0 ? 3 : items.length, (int) (wallCells.size() * (kind == Kind.LIBRARY || kind == Kind.WAREHOUSE ? .8 : .2 + detail * .13)));
            if (l > 0 && kind == Kind.LIBRARY) items = work(kind);
            if (kind == Kind.CHURCH) items = new String[0];
            for (int[] c : wallCells) {
                if (items.length == 0 || k >= max) break; if (!b.free(c[0], y, c[1])) continue;
                String s = k < items.length ? items[k] : r.pick(items); k++;
                String f = Dir.ALL[c[2]].opposite().id(); String[] p = s.replace("=F", "=" + f).split("\\^");
                b.set(c[0], y, c[1], p[0]); if (p.length > 1 && b.free(c[0], y + 1, c[1])) b.set(c[0], y + 1, c[1], p[1]);
            }
            // rugs, tables and lamps in the middle
            int[] bb = {99, 99, -99, -99}; for (int[] c : all) { bb[0] = Math.min(bb[0], c[0]); bb[1] = Math.min(bb[1], c[1]); bb[2] = Math.max(bb[2], c[0]); bb[3] = Math.max(bb[3], c[1]); }
            for (int x = bb[0]; x <= bb[2]; x++) for (int z = bb[1]; z <= bb[3]; z++) {
                if (!in[x + Building.OFF][z + Building.OFF][l]) continue; int dx = x - bb[0], dz = z - bb[1];
                if (dx % 5 == 2 && dz % 5 == 2 || all.size() < 9 && dx == (bb[2] - bb[0]) / 2 && dz == (bb[3] - bb[1]) / 2) {
                    if (st.light.equals("sea_lantern")) b.set(x, l * H + H, z, "sea_lantern"); else if (b.free(x, l * H + H - 1, z)) b.set(x, l * H + H - 1, z, st.light + "[hanging=true]");
                }
            }
            int cx = (bb[0] + bb[2]) / 2, cz = (bb[1] + bb[3]) / 2, rw = Math.max(0, (bb[2] - bb[0]) / 2 - 2), rd = Math.max(0, (bb[3] - bb[1]) / 2 - 1);
            if (kind == Kind.CHURCH && l == 0) {
                String f = fence; 
                for (int z = bb[1] + 4; z <= bb[3] - 4; z += 2) for (int x = bb[0]; x <= bb[2]; x++) if (in[x + Building.OFF][z + Building.OFF][l] && Math.abs(x - b.doorX) > 1 && b.free(x, y, z)) b.set(x, y, z, trim + "_stairs[facing=north]");
                for (int z = b.innerZ + 1; z <= bb[3] - 2; z++) if (in[b.doorX + Building.OFF][z + Building.OFF][l] && b.free(b.doorX, y, z)) b.set(b.doorX, y, z, col + "_carpet");
                for (int i = -1; i <= 1; i++) if (in[b.doorX + i + Building.OFF][bb[3] - 1 + Building.OFF][l]) { b.set(b.doorX + i, y, bb[3] - 1, i == 0 ? "lectern[facing=north]" : "chiseled_stone_bricks"); if (i != 0) b.set(b.doorX + i, y + 1, bb[3] - 1, "candle[candles=3,lit=true]"); }
                b.setIfEmpty(b.doorX + 2, y, bb[3] - 1, "brewing_stand");
                // open nave: remove the upper floor
                for (int x = bb[0]; x <= bb[2]; x++) for (int z = bb[1]; z <= bb[3]; z++) if (in[x + Building.OFF][z + Building.OFF][0] && maxF > 1 && in[x + Building.OFF][z + Building.OFF][1] && (maxF < 3 || !in[x + Building.OFF][z + Building.OFF][2])) b.set(x, H, z, "air");
                break;
            }
            if (kind == Kind.BARN || kind == Kind.STABLE || kind == Kind.WAREHOUSE) {
                if (kind != Kind.WAREHOUSE && l == 0) for (int x = bb[0] + 3; x < bb[2] - 1; x += 3) if (Math.abs(x - b.doorX) > 1) for (int z = cz; z <= bb[3]; z++) if (in[x + Building.OFF][z + Building.OFF][0] && b.free(x, y, z)) b.set(x, y, z, fence + "_fence");
                continue;
            }
            boolean rug = r.chance(.7);
            if (kind == Kind.TAVERN && l == 0) {
                for (int x = bb[0] + 2; x < bb[2] - 1; x += 4) for (int z = bb[1] + 2; z < bb[3]; z += 3) if (in[x + Building.OFF][z + Building.OFF][0] && Math.abs(x - b.doorX) > 1 && b.free(x, y, z)) table(b, in, x, y, z, l, trim, fence, col);
            } else if (rug) for (int x = cx - rw; x <= cx + rw; x++) for (int z = cz - rd; z <= cz + rd; z++) if (in[x + Building.OFF][z + Building.OFF][l] && b.free(x, y, z)) b.set(x, y, z, (x == cx - rw || x == cx + rw || z == cz - rd || z == cz + rd ? col : cols[0]) + "_carpet");
            if (l == 0 && kind.group == 0 && all.size() >= 20 && Math.abs(cx - b.doorX) > 0) table(b, in, cx, y, cz, l, trim, fence, col);
        }
    }
    private static void table(Blueprint b, boolean[][][] in, int x, int y, int z, int l, String trim, String fence, String col) {
        if (!clear(b, x, y, z)) return;
        b.set(x, y, z, fence + "_fence"); b.set(x, y + 1, z, col + "_carpet");
        for (Dir d : new Dir[]{Dir.EAST, Dir.WEST}) if (in[x + d.dx + Building.OFF][z + d.dz + Building.OFF][l] && clear(b, x + d.dx, y, z + d.dz)) b.set(x + d.dx, y, z + d.dz, trim + "_stairs[facing=" + d.id() + "]");
    }
    private static boolean clear(Blueprint b, int x, int y, int z) { String s = b.get(x, y, z); return s == null || s.equals("air") || s.endsWith("_carpet"); }
}
