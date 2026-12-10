package gregtech.api.pollution;

import net.minecraft.world.World;

public interface ChunkPollutionType extends PollutionType {

    int get(World world, int chunkX, int chunkZ);

    default double getChunkValue(World world, int chunkX, int chunkZ) {
        return get(world, chunkX, chunkZ);
    }

    default boolean has(World world, int chunkX, int chunkZ) {
        return get(world, chunkX, chunkZ) > 0;
    }

    void add(World world, int chunkX, int chunkZ, int delta);

    default void addAt(World world, int x, int y, int z, int delta) {
        add(world, x >> 4, z >> 4, delta);
    }

    void set(World world, int chunkX, int chunkZ, int amount);
}
