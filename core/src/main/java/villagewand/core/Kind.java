package villagewand.core;

/** Every structure the tool can build. */
public enum Kind {
    COTTAGE("Cottage", "oak_door", 0), HOUSE("House", "red_bed", 0), FARMHOUSE("Farmhouse", "hay_block", 0), TOWNHOUSE("Townhouse", "bricks", 0),
    LONGHOUSE("Longhouse", "campfire", 0), MANOR("Manor", "bookshelf", 0), TOWERHOUSE("Tower house", "ladder", 0),

    BAKERY("Bakery", "bread", 1), BLACKSMITH("Blacksmith", "anvil", 1), BUTCHER("Butcher", "smoker", 1), LIBRARY("Library", "lectern", 1),
    FLETCHER("Fletcher", "fletching_table", 1), CARTOGRAPHER("Cartographer", "cartography_table", 1), MASON("Mason", "stonecutter", 1),
    WEAVER("Weaver", "loom", 1), APOTHECARY("Apothecary", "brewing_stand", 1), TAVERN("Tavern", "barrel", 1), FISHMONGER("Fishmonger", "cod", 1),
    FLORIST("Florist", "poppy", 1), GENERAL("General store", "emerald", 1), TOOLSMITH("Toolsmith", "smithing_table", 1),

    TOWNHALL("Town hall", "bell", 2), CHURCH("Church", "candle", 2), BARN("Barn", "wheat", 2), STABLE("Stable", "saddle", 2),
    WINDMILL("Windmill", "white_wool", 2), WATCHTOWER("Watchtower", "spyglass", 2), WAREHOUSE("Warehouse", "chest", 2),
    WELL("Well", "water_bucket", 2), FOUNTAIN("Fountain", "prismarine", 2), FARM("Farm plot", "iron_hoe", 2), STALL("Market stall", "red_wool", 2),
    LAMP("Lamp post", "lantern", 2), GARDEN("Garden", "flower_pot", 2), GATE("Gate", "oak_fence_gate", 2);

    public final String label, icon; public final int group;
    Kind(String l, String i, int g) { label = l; icon = i; group = g; }
    public static Kind[] group(int g) {
        java.util.List<Kind> l = new java.util.ArrayList<>();
        for (Kind k : values()) if (k.group == g) l.add(k);
        return l.toArray(new Kind[0]);
    }
}
