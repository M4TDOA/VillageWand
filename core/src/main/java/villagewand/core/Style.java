package villagewand.core;

/** Block palettes. Options are separated by ';', mixes inside an option by ','. */
public final class Style implements Cloneable {
    public final String name, icon;
    public String[] base, wall, infill, post, floor, roof, trim, fence, door, pane, path, tree, chimney;
    public String light = "lantern", colors = "white,red", flowers = "poppy,dandelion,azure_bluet,oxeye_daisy";
    /** relative chance of roof shapes: gable, hip, gambrel, saltbox, shed, flat, pagoda, spire */
    public int[] roofs = {6, 2, 1, 1, 0, 0, 0, 0};
    /** relative chance of pitch: shallow, normal, steep */
    public int[] pitch = {1, 5, 2};
    /** relative chance of wall patterns: plain, stone base, timber frame, log cabin, bands, posts */
    public int[] walls = {2, 3, 3, 1, 0, 2};
    public int raise = 0, overhang = 1;
    public boolean snow;
    /** terrain top blocks for painting */
    public String ground = "grass_block";

    private Style(String n, String icon) { name = n; this.icon = icon; }
    private static String[] o(String s) { return s.split(";"); }
    private static int[] w(int... a) { return a; }

    public static final Style[] ALL = {
        s("Plains", "oak_planks", "cobblestone;cobblestone,cobblestone,mossy_cobblestone;stone_bricks", "oak_planks;birch_planks;stripped_oak_wood", "white_terracotta;oak_planks;birch_planks;calcite",
          "oak_log;stripped_oak_log;spruce_log", "oak_planks;spruce_planks", "oak;spruce;dark_oak;brick;cobblestone", "oak;spruce", "oak", "oak;spruce", "glass_pane", "dirt_path;dirt_path,dirt_path,coarse_dirt;gravel,dirt_path,cobblestone", "oak;birch", "cobblestone;bricks"),
        s("Taiga", "spruce_planks", "cobblestone;mossy_cobblestone,cobblestone;stone_bricks,mossy_stone_bricks", "spruce_planks;stripped_spruce_wood;dark_oak_planks", "stripped_spruce_wood;oak_planks;mud_bricks",
          "spruce_log;stripped_spruce_log;dark_oak_log", "spruce_planks;oak_planks", "spruce;dark_oak;cobblestone;cobbled_deepslate", "spruce;dark_oak", "spruce", "spruce;dark_oak", "glass_pane", "dirt_path,coarse_dirt;podzol,dirt_path,gravel", "spruce;big_spruce", "cobblestone")
          .shape(w(7,2,2,2,0,0,0,0), w(0,4,5), w(1,4,2,4,0,2)).flowers("fern,sweet_berry_bush,poppy,oxeye_daisy"),
        s("Desert", "sandstone", "sandstone;cut_sandstone;smooth_sandstone", "sandstone,smooth_sandstone;smooth_sandstone;cut_sandstone;white_terracotta", "smooth_sandstone;orange_terracotta;terracotta;light_gray_terracotta",
          "cut_sandstone;stripped_jungle_log;stripped_acacia_log;chiseled_sandstone", "smooth_sandstone;orange_terracotta;jungle_planks", "smooth_sandstone;sandstone;brick;acacia", "smooth_sandstone;sandstone", "jungle;acacia", "jungle;acacia", "glass_pane;orange_stained_glass_pane;air", "smooth_sandstone,sandstone;sandstone,sand,cut_sandstone", "palm;cactus", "sandstone")
          .shape(w(0,1,0,0,1,9,0,0), w(3,3,0), w(4,2,1,0,4,3)).colors("orange,cyan,white,yellow").flowers("dead_bush,dead_bush,cactus").ground("sand"),
        s("Savanna", "acacia_planks", "mud_bricks;packed_mud;red_sandstone;terracotta", "acacia_planks;orange_terracotta;yellow_terracotta;mud_bricks", "yellow_terracotta;terracotta;white_terracotta;packed_mud",
          "acacia_log;stripped_acacia_log", "acacia_planks;jungle_planks", "acacia;mud_brick;brick;jungle", "acacia;mud_brick", "acacia", "acacia", "glass_pane;orange_stained_glass_pane", "dirt_path,coarse_dirt;coarse_dirt,packed_mud,dirt_path", "acacia", "mud_bricks;terracotta")
          .shape(w(3,4,0,1,2,3,0,0), w(4,4,0), w(3,3,3,0,3,2)).colors("orange,yellow,red"),
        s("Snowy", "snow_block", "stone_bricks;cobblestone;packed_ice,stone_bricks,stone_bricks;polished_diorite", "spruce_planks;stripped_spruce_wood;snow_block,white_concrete;polished_diorite", "snow_block;white_terracotta;light_gray_terracotta;calcite",
          "spruce_log;stripped_spruce_log;dark_oak_log", "spruce_planks", "spruce;dark_oak;stone_brick;dark_prismarine", "spruce;stone_brick", "spruce", "spruce", "light_blue_stained_glass_pane;glass_pane", "gravel,dirt_path;stone_bricks,gravel,cobblestone", "spruce;big_spruce", "stone_bricks;cobblestone")
          .shape(w(7,3,1,2,0,0,0,1), w(0,3,6), w(2,4,3,2,0,2)).colors("light_blue,white,blue").flowers("fern,azure_bluet").snowy(),
        s("Medieval", "cobblestone", "cobblestone,cobblestone,andesite;stone_bricks,cracked_stone_bricks,stone_bricks;cobblestone,mossy_cobblestone", "cobblestone,andesite;stone_bricks,cobblestone;bricks", "white_terracotta;calcite;smooth_sandstone;mushroom_stem;diorite",
          "dark_oak_log;stripped_dark_oak_log;spruce_log;stripped_spruce_log;oak_log", "spruce_planks;oak_planks;dark_oak_planks", "dark_oak;spruce;brick;deepslate_tile;stone_brick", "dark_oak;spruce", "spruce;dark_oak", "spruce;dark_oak;oak", "glass_pane;brown_stained_glass_pane", "cobblestone,gravel,andesite;gravel,cobblestone,dirt_path;stone_bricks,cobblestone,cracked_stone_bricks", "oak;dark_oak", "cobblestone;bricks;stone_bricks")
          .shape(w(9,1,1,2,0,0,0,0), w(0,4,6), w(0,2,10,0,0,1)).colors("red,yellow,blue"),
        s("Nordic", "stripped_spruce_log", "cobblestone,stone;cobbled_deepslate,deepslate;mossy_cobblestone,cobblestone", "spruce_planks;dark_oak_planks;stripped_dark_oak_wood", "stripped_spruce_wood;spruce_planks;mud_bricks",
          "dark_oak_log;spruce_log;stripped_dark_oak_log", "dark_oak_planks;spruce_planks", "spruce;dark_oak;deepslate_tile;mossy_cobblestone", "dark_oak;spruce", "dark_oak;spruce", "dark_oak;spruce", "glass_pane;gray_stained_glass_pane", "gravel,coarse_dirt;coarse_dirt,podzol,gravel", "spruce;birch", "cobblestone;cobbled_deepslate")
          .shape(w(10,0,1,1,0,0,2,0), w(0,2,9), w(1,3,1,7,0,2)).colors("red,white,black").flowers("fern,cornflower"),
        s("Japanese", "cherry_planks", "stone_bricks;polished_andesite;smooth_stone", "white_concrete;calcite;cherry_planks;white_terracotta", "white_concrete;white_terracotta;calcite;birch_planks",
          "dark_oak_log;stripped_dark_oak_log;stripped_cherry_log;mangrove_log", "spruce_planks;bamboo_mosaic;cherry_planks", "dark_oak;deepslate_tile;dark_prismarine;crimson;blackstone", "dark_oak;cherry;mangrove", "dark_oak;cherry;bamboo", "cherry;dark_oak;bamboo", "white_stained_glass_pane;glass_pane", "gravel,stone,andesite;stone_bricks,gravel;smooth_stone,gravel", "cherry", "stone_bricks")
          .shape(w(1,3,0,0,0,0,10,0), w(5,3,0), w(1,1,9,0,0,2)).colors("red,white,pink").flowers("pink_tulip,pink_petals,allium,peony").up(1),
        s("Mediterranean", "terracotta", "smooth_sandstone;calcite;stone_bricks;sandstone", "white_concrete;calcite;smooth_quartz,calcite;yellow_terracotta;white_terracotta", "white_concrete;smooth_sandstone;pink_terracotta;yellow_terracotta",
          "smooth_quartz;cut_sandstone;stripped_birch_log;white_concrete", "terracotta;smooth_sandstone;birch_planks", "brick;granite;acacia;brick", "brick;smooth_sandstone;birch", "birch;acacia;jungle", "birch;jungle;warped", "glass_pane;light_blue_stained_glass_pane", "smooth_sandstone,calcite;polished_diorite,calcite;bricks,terracotta,granite", "cypress;olive", "calcite;bricks")
          .shape(w(4,6,0,1,1,3,0,0), w(8,2,0), w(7,3,0,0,1,2)).colors("blue,white,yellow").flowers("allium,cornflower,blue_orchid,lilac"),
        s("Gothic", "deepslate_bricks", "deepslate_bricks,cracked_deepslate_bricks;polished_blackstone_bricks;cobbled_deepslate", "stone_bricks;deepslate_bricks,deepslate_tiles;tuff_bricks;stone_bricks,cracked_stone_bricks", "stone_bricks;calcite;light_gray_concrete;tuff_bricks;white_terracotta",
          "polished_deepslate;dark_oak_log;polished_blackstone;polished_basalt", "dark_oak_planks;polished_deepslate", "deepslate_tile;polished_blackstone_brick;dark_oak;deepslate_brick", "deepslate_brick;blackstone", "dark_oak", "dark_oak", "purple_stained_glass_pane;red_stained_glass_pane;gray_stained_glass_pane", "cobbled_deepslate,deepslate_bricks,gravel;tuff,cobbled_deepslate", "dark_oak;dead", "deepslate_bricks")
          .shape(w(8,2,0,0,0,0,0,3), w(0,1,10), w(3,3,3,0,1,5)).colors("purple,black,red").flowers("wither_rose,red_tulip,fern").light("soul_lantern"),
        s("Swamp", "mangrove_planks", "mud_bricks;packed_mud,mud_bricks;mossy_cobblestone", "mangrove_planks;spruce_planks;oak_planks,mangrove_planks", "mud_bricks;packed_mud;oak_planks",
          "mangrove_log;stripped_mangrove_log;dark_oak_log", "mangrove_planks;spruce_planks", "mangrove;spruce;mud_brick;dark_oak", "mangrove;spruce", "mangrove", "mangrove;spruce", "glass_pane;green_stained_glass_pane", "mud,coarse_dirt,podzol;mangrove_planks,spruce_planks", "willow;oak", "mud_bricks;mossy_cobblestone")
          .shape(w(6,2,1,3,2,0,0,0), w(1,4,4), w(3,2,3,2,0,3)).colors("green,brown,lime").flowers("blue_orchid,fern,brown_mushroom").up(2),
        s("Jungle", "bamboo_planks", "mossy_cobblestone,cobblestone;mossy_stone_bricks,stone_bricks;stripped_jungle_wood", "bamboo_planks;jungle_planks;bamboo_mosaic,bamboo_planks", "bamboo_planks;stripped_jungle_wood;jungle_planks",
          "jungle_log;stripped_jungle_log;bamboo_block;stripped_bamboo_block", "bamboo_mosaic;jungle_planks", "bamboo;jungle;bamboo_mosaic;mossy_cobblestone", "jungle;bamboo", "bamboo;jungle", "bamboo;jungle", "air;glass_pane;lime_stained_glass_pane", "podzol,coarse_dirt,moss_block;mossy_cobblestone,cobblestone,dirt_path", "jungle;palm", "mossy_cobblestone")
          .shape(w(5,4,0,1,2,0,2,0), w(1,4,4), w(3,1,3,2,0,4)).colors("lime,yellow,green").flowers("blue_orchid,fern,orange_tulip").up(1),
        s("Modern", "white_concrete", "gray_concrete;light_gray_concrete;polished_andesite", "white_concrete;smooth_quartz;light_gray_concrete", "gray_concrete;dark_oak_planks;birch_planks;black_concrete;spruce_planks",
          "white_concrete;gray_concrete;quartz_pillar;stripped_birch_log", "birch_planks;polished_andesite;smooth_quartz;oak_planks", "smooth_quartz;polished_andesite;dark_oak", "smooth_quartz;polished_andesite;dark_oak", "dark_oak;birch", "birch;dark_oak;warped", "light_gray_stained_glass_pane;glass_pane;black_stained_glass_pane;light_blue_stained_glass_pane", "light_gray_concrete,polished_andesite;smooth_stone;gray_concrete", "birch;oak", "gray_concrete")
          .shape(w(1,1,0,0,3,12,0,0), w(6,1,0), w(6,1,0,0,4,4)).colors("white,light_gray,cyan").flowers("allium,azure_bluet,white_tulip").light("sea_lantern"),
        s("Elven", "birch_planks", "calcite,diorite;polished_diorite;mossy_stone_bricks,stone_bricks", "birch_planks;calcite;smooth_quartz;pale_oak_planks", "calcite;stripped_birch_wood;pink_terracotta;white_terracotta",
          "birch_log;stripped_birch_log;quartz_pillar;stripped_cherry_log", "birch_planks;cherry_planks;moss_block", "dark_prismarine;prismarine;warped;purpur;waxed_oxidized_cut_copper", "birch;smooth_quartz;cherry", "birch;cherry", "birch;cherry", "light_blue_stained_glass_pane;magenta_stained_glass_pane;glass_pane", "moss_block,calcite,gravel;calcite,polished_diorite;grass_block,dirt_path", "birch;cherry", "calcite")
          .shape(w(5,2,0,0,0,0,4,5), w(0,3,7), w(3,2,3,0,0,5)).colors("cyan,magenta,white").flowers("allium,lily_of_the_valley,blue_orchid,pink_tulip"),
        s("Steampunk", "copper_block", "bricks;stone_bricks;polished_andesite,andesite;polished_deepslate", "bricks;bricks,bricks,granite;waxed_cut_copper;brown_terracotta", "waxed_cut_copper;spruce_planks;brown_terracotta;bricks",
          "stripped_dark_oak_log;polished_basalt;waxed_copper_block;dark_oak_log", "spruce_planks;dark_oak_planks", "waxed_cut_copper;waxed_exposed_cut_copper;waxed_weathered_cut_copper;waxed_oxidized_cut_copper;dark_oak;deepslate_tile", "waxed_cut_copper;dark_oak", "dark_oak;spruce", "spruce;dark_oak", "orange_stained_glass_pane;glass_pane;brown_stained_glass_pane", "bricks,granite,gravel;polished_andesite,andesite,gravel", "oak;dead", "bricks;polished_basalt")
          .shape(w(4,2,4,1,1,1,0,2), w(1,4,3), w(2,3,4,0,3,4)).colors("orange,brown,black"),
        s("Nether", "nether_bricks", "blackstone,polished_blackstone;nether_bricks;polished_blackstone_bricks", "crimson_planks;warped_planks;nether_bricks,cracked_nether_bricks;red_nether_bricks", "warped_planks;crimson_planks;polished_blackstone;red_nether_bricks",
          "crimson_stem;warped_stem;polished_basalt;stripped_crimson_stem", "crimson_planks;warped_planks;polished_blackstone", "crimson;warped;nether_brick;red_nether_brick;blackstone", "crimson;warped;nether_brick", "crimson;warped", "crimson;warped", "red_stained_glass_pane;orange_stained_glass_pane;cyan_stained_glass_pane", "blackstone,gilded_blackstone,basalt,blackstone;nether_bricks,netherrack;soul_soil,blackstone", "crimson;warped", "nether_bricks;blackstone")
          .shape(w(5,2,1,1,0,1,3,4), w(1,3,5), w(3,2,4,1,0,4)).colors("red,black,cyan").flowers("crimson_roots,warped_roots,crimson_fungus").light("soul_lantern"),
        s("Castle", "stone_bricks", "stone_bricks,mossy_stone_bricks,cracked_stone_bricks,stone_bricks;cobblestone,stone_bricks;deepslate_bricks", "stone_bricks,stone_bricks,stone_bricks,cracked_stone_bricks;stone_bricks,andesite;cobblestone,stone_bricks,stone_bricks", "stone_bricks;polished_andesite;tuff_bricks",
          "polished_andesite;stone_bricks;chiseled_stone_bricks;dark_oak_log", "polished_andesite;dark_oak_planks;spruce_planks", "deepslate_tile;stone_brick;dark_oak;dark_prismarine", "stone_brick", "dark_oak;spruce", "dark_oak;spruce", "glass_pane;iron_bars;blue_stained_glass_pane", "stone_bricks,cobblestone,cracked_stone_bricks;gravel,stone_bricks", "oak;dark_oak", "stone_bricks")
          .shape(w(2,2,0,0,0,7,0,4), w(0,2,6), w(5,3,0,0,2,5)).colors("blue,yellow,red"),
        s("Pale garden", "pale_oak_planks", "stone_bricks;tuff_bricks;polished_diorite;cobblestone,diorite", "pale_oak_planks;stripped_pale_oak_wood;calcite", "white_terracotta;calcite;pale_oak_planks;light_gray_terracotta",
          "pale_oak_log;stripped_pale_oak_log;dark_oak_log", "pale_oak_planks;dark_oak_planks", "pale_oak;tuff_brick;deepslate_tile;dark_oak", "pale_oak;tuff_brick", "pale_oak", "pale_oak", "light_gray_stained_glass_pane;glass_pane", "gravel,tuff,pale_moss_block;pale_moss_block,dirt_path", "pale_oak;dead", "tuff_bricks;stone_bricks")
          .shape(w(6,2,2,1,0,0,1,2), w(0,4,4), w(2,3,5,1,0,3)).colors("light_gray,white,orange").flowers("closed_eyeblossom,white_tulip,azure_bluet"),
    };

    private static Style s(String n, String icon, String base, String wall, String infill, String post, String floor, String roof, String trim,
                           String fence, String door, String pane, String path, String tree, String chimney) {
        Style s = new Style(n, icon);
        s.base = o(base); s.wall = o(wall); s.infill = o(infill); s.post = o(post); s.floor = o(floor); s.roof = o(roof); s.trim = o(trim);
        s.fence = o(fence); s.door = o(door); s.pane = o(pane); s.path = o(path); s.tree = o(tree); s.chimney = o(chimney);
        return s;
    }
    private Style shape(int[] roofs, int[] pitch, int[] walls) { this.roofs = roofs; this.pitch = pitch; this.walls = walls; return this; }
    private Style colors(String c) { colors = c; return this; }
    private Style flowers(String c) { flowers = c; return this; }
    private Style light(String c) { light = c; return this; }
    private Style ground(String c) { ground = c; return this; }
    private Style up(int n) { raise = n; return this; }
    private Style snowy() { snow = true; return this; }

    /** This style with the player's own materials. Arrays keep their length so the same seed keeps the same shape. */
    public Style with(int[] parts) {
        if (parts == null) return this; boolean any = false; for (int p : parts) any |= p > 0; if (!any) return this;
        Style s; try { s = (Style) clone(); } catch (CloneNotSupportedException e) { throw new AssertionError(e); }
        for (Part p : Part.values()) {
            int c = p.ordinal() < parts.length ? parts[p.ordinal()] : 0; if (c <= 0 || c >= p.ids.length) continue; String v = p.ids[c];
            switch (p) {
                case WALL: s.wall = all(wall, v); s.infill = all(infill, v); s.walls = walls.clone(); s.walls[0] += s.walls[3]; s.walls[3] = 0; break; // log cabins would hide the choice
                case ROOF: s.roof = all(roof, v); break;
                case FRAME: s.post = all(post, v); break;
                case TRIM: s.trim = all(trim, v); s.fence = all(fence, v); break;
                case DOOR: s.door = all(door, v); break;
                case GLASS: s.pane = all(pane, v); break;
                case BASE: s.base = all(base, v); s.chimney = all(chimney, v); break;
                default: { String[] n = colors.split(","); java.util.Arrays.fill(n, v); s.colors = String.join(",", n); }
            }
        }
        return s;
    }
    private static String[] all(String[] a, String v) { String[] n = new String[a.length]; java.util.Arrays.fill(n, v); return n; }

    /** Full block that belongs to a stairs/slab family. */
    public static String full(String f) {
        switch (f) {
            case "oak": case "spruce": case "birch": case "jungle": case "acacia": case "dark_oak": case "mangrove": case "cherry":
            case "bamboo": case "crimson": case "warped": case "pale_oak": return f + "_planks";
            case "quartz": return "quartz_block";
            case "purpur": return "purpur_block";
            default:
                if (f.endsWith("brick") || f.endsWith("tile")) return f + "s";
                return f;
        }
    }
    public static boolean wood(String f) { return full(f).endsWith("_planks"); }
    /** Log ids take an axis property. */
    public static boolean pillar(String id) {
        return id.endsWith("_log") || id.endsWith("_stem") && !id.startsWith("mushroom") || id.endsWith("_wood") || id.equals("bamboo_block") || id.equals("stripped_bamboo_block")
                || id.endsWith("basalt") && !id.startsWith("smooth") || id.equals("quartz_pillar") || id.equals("deepslate") || id.equals("hay_block") || id.equals("bone_block");
    }
    /** One block out of a mix, picked by position so mixes look scattered but stay stable. */
    public static String mix(String opt, int x, int y, int z) {
        int c = opt.indexOf(',');
        if (c < 0) return opt;
        String[] a = opt.split(",");
        long h = (x * 73428767L) ^ (y * 912931L) ^ (z * 42317861L); h = (h ^ (h >>> 13)) * 0x9E3779B97F4A7C15L;
        return a[(int) ((h >>> 40) % a.length)];
    }
    public static int weighted(Rng r, int[] w) {
        int t = 0; for (int v : w) t += v;
        int k = r.i(t);
        for (int i = 0; i < w.length; i++) { k -= w[i]; if (k < 0) return i; }
        return 0;
    }
}
