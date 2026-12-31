package villagewand.mc;

/** Empty in released builds; the self-test build swaps in a version that drives the game. */
final class Hook { private Hook() {} static void server(Object s) {} static void client() {} static boolean hold() { return false; } }
