package villagewand.core;

/** What the engine needs to read from a world. */
public interface WorldView {
    /** id of the block, without the minecraft: prefix */
    String id(int x, int y, int z);
    int minY();
    int maxY();
}
