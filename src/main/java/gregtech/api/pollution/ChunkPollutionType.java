package gregtech.api.pollution;

import java.util.Locale;

import net.minecraft.world.World;

import gregtech.api.util.GTUtility;

/** Pollution of a whole region's air, in ppm above clean air. */
public interface ChunkPollutionType extends PollutionType {

    double getChunkValue(World world, int chunkX, int chunkZ);

    default int getPpm(World world, int chunkX, int chunkZ) {
        return GTUtility.safeInt(Math.round(getChunkValue(world, chunkX, chunkZ)), 0);
    }

    @Override
    default String formatValue(World world, int x, int y, int z) {
        return String.format(Locale.ROOT, "%.1f ppm", getValue(world, x, y, z));
    }

    void addPpm(World world, int chunkX, int chunkZ, double ppm);

    void setPpm(World world, int chunkX, int chunkZ, double ppm);

    /** In the points machines use. A negative amount is taken out of the region instead. */
    void release(World world, int x, int y, int z, double pollution);
}
