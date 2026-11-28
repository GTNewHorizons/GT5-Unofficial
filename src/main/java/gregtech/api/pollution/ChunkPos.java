package gregtech.api.pollution;

import net.minecraft.world.ChunkCoordIntPair;

final class ChunkPos {

    static final int CHUNK_SIZE = 16;

    private ChunkPos() {}

    static int fromBlock(int blockCoord) {
        return blockCoord >> 4;
    }

    static long key(int chunkX, int chunkZ) {
        return ChunkCoordIntPair.chunkXZ2Int(chunkX, chunkZ);
    }

    static long keyOfBlock(int blockX, int blockZ) {
        return key(fromBlock(blockX), fromBlock(blockZ));
    }

    static int xOf(long key) {
        return (int) key;
    }

    static int zOf(long key) {
        return (int) (key >>> 32);
    }

    static int chunksToCover(int blocks) {
        return (blocks + CHUNK_SIZE - 1) / CHUNK_SIZE;
    }
}
