package villagewand.core;

import java.util.HashMap;
import java.util.Map;

/** Helpers on block state strings such as "oak_stairs[facing=north]". */
public final class Blocks {
    private Blocks() {}
    public static final String AIR = "air";

    public static String id(String s) {
        int i = s.indexOf('['); if (i >= 0) s = s.substring(0, i);
        return s.startsWith("minecraft:") ? s.substring(10) : s;
    }

    private static final Map<String, String>[] ROT = rotCaches();
    @SuppressWarnings("unchecked") private static Map<String, String>[] rotCaches() {
        Map<String, String>[] m = new Map[4];
        for (int i = 0; i < 4; i++) m[i] = new java.util.concurrent.ConcurrentHashMap<>();
        return m;
    }
    /** Rotate a state clockwise by n quarter turns. */
    public static String rotate(String s, int n) {
        n &= 3;
        if (n == 0 || s.indexOf('[') < 0) return s;
        final int q = n;
        return ROT[n].computeIfAbsent(s, k -> rot(k, q));
    }
    private static String rot(String s, int n) {
        int b = s.indexOf('[');
        StringBuilder o = new StringBuilder(s.substring(0, b + 1));
        String[] ps = s.substring(b + 1, s.length() - 1).split(",");
        for (int i = 0; i < ps.length; i++) {
            String[] kv = ps[i].split("=");
            String k = kv[0], v = kv[1];
            if (k.equals("facing")) {
                for (Dir d : Dir.ALL) if (d.id().equals(v)) { v = d.turn(n).id(); break; }
            } else if (k.equals("axis") && (n & 1) == 1) {
                v = v.equals("x") ? "z" : v.equals("z") ? "x" : v;
            } else if (k.equals("rotation")) {
                v = String.valueOf((Integer.parseInt(v) + 4 * n) & 15);
            }
            if (i > 0) o.append(',');
            o.append(k).append('=').append(v);
        }
        return o.append(']').toString();
    }

    // --- classification, cached by id ---
    public static final int SOLID = 0, EMPTY = 1, PLANT = 2, TREE = 3, FLUID = 4, NATURAL = 5, PROTECTED = 6;
    private static final Map<String, Integer> KIND = new java.util.concurrent.ConcurrentHashMap<>();
    public static int kind(String state) { return KIND.computeIfAbsent(id(state), Blocks::classify); }

    private static boolean any(String s, String... e) { for (String x : e) if (s.equals(x)) return true; return false; }
    private static int classify(String i) {
        if (any(i, "air", "cave_air", "void_air", "light", "structure_void")) return EMPTY;
        if (any(i, "water", "lava", "bubble_column")) return FLUID;
        if (any(i, "bedrock", "barrier", "chest", "trapped_chest", "barrel", "ender_chest", "spawner", "trial_spawner", "vault",
                "beacon", "end_portal_frame", "end_portal", "nether_portal", "command_block", "chain_command_block",
                "repeating_command_block", "structure_block", "jigsaw", "end_gateway") || i.endsWith("shulker_box")) return PROTECTED;
        if (any(i, "kelp", "kelp_plant", "seagrass", "tall_seagrass", "sea_pickle")) return FLUID;
        if (i.endsWith("_leaves") || i.endsWith("_log") && !i.startsWith("stripped") || i.endsWith("_wood") && !i.startsWith("stripped")
                || any(i, "mangrove_roots", "vine", "cocoa", "bee_nest", "bamboo", "bamboo_sapling", "mushroom_stem",
                "red_mushroom_block", "brown_mushroom_block", "pale_hanging_moss", "hanging_roots", "creaking_heart")) return TREE;
        if (any(i, "snow", "grass", "short_grass", "tall_grass", "fern", "large_fern", "dead_bush", "bush", "firefly_bush",
                "leaf_litter", "wildflowers", "pink_petals", "moss_carpet", "pale_moss_carpet", "short_dry_grass", "tall_dry_grass",
                "dandelion", "poppy", "blue_orchid", "allium", "azure_bluet", "cornflower", "lily_of_the_valley", "wither_rose",
                "sunflower", "lilac", "rose_bush", "peony", "torchflower", "oxeye_daisy", "lily_pad", "sugar_cane", "cactus",
                "cactus_flower", "sweet_berry_bush", "brown_mushroom", "red_mushroom", "crimson_roots", "warped_roots",
                "crimson_fungus", "warped_fungus", "nether_sprouts", "azalea", "flowering_azalea", "big_dripleaf", "big_dripleaf_stem",
                "small_dripleaf", "spore_blossom", "glow_lichen", "closed_eyeblossom", "open_eyeblossom", "golden_dandelion", "fire")
                || i.endsWith("_tulip") || i.endsWith("_sapling") || i.equals("mangrove_propagule")) return PLANT;
        if (any(i, "grass_block", "dirt", "coarse_dirt", "rooted_dirt", "podzol", "mycelium", "mud", "muddy_mangrove_roots", "clay", "gravel",
                "sand", "red_sand", "sandstone", "red_sandstone", "stone", "granite", "diorite", "andesite", "tuff", "calcite", "deepslate",
                "dripstone_block", "pointed_dripstone", "snow_block", "powder_snow", "ice", "packed_ice", "blue_ice", "moss_block", "pale_moss_block",
                "terracotta", "netherrack", "soul_sand", "soul_soil", "basalt", "blackstone", "magma_block", "end_stone", "obsidian",
                "crimson_nylium", "warped_nylium", "dirt_path", "infested_stone", "suspicious_sand", "suspicious_gravel",
                "white_terracotta", "orange_terracotta", "yellow_terracotta", "brown_terracotta", "red_terracotta", "light_gray_terracotta")
                || i.endsWith("_ore")) return NATURAL;
        return SOLID;
    }

    /** Connecting blocks need a neighbour pass after placement. */
    public static boolean connects(String s) {
        String i = id(s);
        return i.endsWith("_fence") || i.endsWith("_wall") && !i.contains("torch") || i.endsWith("_pane") || i.endsWith("_bars")
                || i.endsWith("_stairs") || i.endsWith("fence_gate");
    }
    /** Blocks that hang on something: placed after the solid ones. */
    public static boolean attached(String s) {
        String i = id(s);
        return kind(s) == PLANT || i.contains("torch") || i.endsWith("lantern") || i.endsWith("_door") || i.endsWith("_bed") || i.endsWith("carpet")
                || i.startsWith("potted") || i.equals("flower_pot") || i.equals("ladder") || i.endsWith("banner") || i.equals("bell")
                || i.equals("wheat") || i.equals("carrots") || i.equals("potatoes") || i.equals("beetroots") || i.endsWith("candle")
                || i.endsWith("trapdoor") || i.endsWith("button") || i.endsWith("chain") || i.equals("vine") || i.equals("lever");
    }
    /** Older/newer names and replacements when a version lacks a block. */
    private static final Map<String, String> ALT = new HashMap<>();
    static {
        ALT.put("short_grass", "grass"); ALT.put("iron_chain", "chain"); ALT.put("tuff_bricks", "stone_bricks");
        ALT.put("tuff_brick_stairs", "stone_brick_stairs"); ALT.put("tuff_brick_slab", "stone_brick_slab");
        ALT.put("tuff_brick_wall", "stone_brick_wall"); ALT.put("chiseled_tuff", "chiseled_stone_bricks"); ALT.put("polished_tuff", "polished_andesite");
        ALT.put("leaf_litter", "air"); ALT.put("wildflowers", "air"); ALT.put("bush", "fern"); ALT.put("firefly_bush", "fern");
        ALT.put("waxed_copper_bulb", "glowstone"); ALT.put("waxed_oxidized_copper_bulb", "sea_lantern"); ALT.put("pale_moss_block", "moss_block");
        ALT.put("pale_moss_carpet", "moss_carpet"); ALT.put("closed_eyeblossom", "white_tulip");
    }
    public static String alternative(String state) {
        String i = id(state), props = state.indexOf('[') < 0 ? "" : state.substring(state.indexOf('['));
        String a = ALT.get(i);
        if (a == null && i.startsWith("pale_oak_")) a = "birch_" + i.substring(9);
        if (a == null && i.startsWith("stripped_pale_oak_")) a = "stripped_birch_" + i.substring(18);
        return a == null ? null : a.equals("air") ? a : a + props;
    }
}
