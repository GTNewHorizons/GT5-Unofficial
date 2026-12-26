package gregtech.common;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;

import bwcrossmod.galacticgreg.VoidMinerUtility;
import galacticgreg.api.enums.DimensionDef;
import galacticgreg.api.enums.DimensionDef.DimNames;
import gregtech.api.GregTechAPI;
import gregtech.api.interfaces.IOreMaterial;
import gregtech.api.util.GTUtility;
import gregtech.api.world.GTWorldgen;
import gregtech.common.ores.OreManager;

/** Fills the stone of the Deep Dark with clusters of the void miner's ores, using the same weights. */
public class WorldgenDeepDarkOres extends GTWorldgen {

    private static final double ORE_FRACTION = 0.75;
    private static final int MIN_CLUSTER_SIZE = 4;
    private static final int MAX_CLUSTER_SIZE = 64;
    // Clusters centered in the populated area must stay within the 8 block margin around it to not load more chunks
    private static final int CLUSTER_RADIUS = 4;
    private static final int CLUSTER_WIDTH = 2 * CLUSTER_RADIUS + 1;
    // Extra Utilities runs the world generators twice per Deep Dark chunk
    private static final int PASSES = 2;
    // Overlapping clusters placed at random leave a fraction of exp(-clusterBlocks / totalBlocks) uncovered
    private static final double CLUSTERS_PER_BLOCK = -Math.log(1 - ORE_FRACTION) / PASSES
        / ((MIN_CLUSTER_SIZE + MAX_CLUSTER_SIZE) / 2.0);

    private final Map<GTUtility.ItemId, IOreMaterial> materialsByDrop = new HashMap<>();

    public WorldgenDeepDarkOres() {
        super("ore.deepdark", GregTechAPI.sWorldgenList, true);
    }

    @Override
    public boolean executeWorldgen(World world, Random random, String biome, int chunkX, int chunkZ,
        IChunkProvider chunkGenerator, IChunkProvider chunkProvider) {
        if (!DimNames.DEEPDARK.equals(DimensionDef.getDimensionName(world))) return false;

        final VoidMinerUtility.DropMap dropMap = VoidMinerUtility.dropMapsByDimName.get(DimNames.DEEPDARK);
        if (dropMap == null) return false;

        dropMap.isDistributionCached(VoidMinerUtility.extraDropsByDimName.get(DimNames.DEEPDARK));
        if (dropMap.getOres() == null) return false;

        final int minX = chunkX + 8;
        final int minZ = chunkZ + 8;
        final int height = world.getHeight();
        final int clusters = (int) Math.round(16 * 16 * height * CLUSTERS_PER_BLOCK);

        for (int i = 0; i < clusters; i++) {
            final int x = minX + random.nextInt(16);
            final int y = random.nextInt(height);
            final int z = minZ + random.nextInt(16);
            final int size = MIN_CLUSTER_SIZE + random.nextInt(MAX_CLUSTER_SIZE - MIN_CLUSTER_SIZE + 1);

            final IOreMaterial material = materialsByDrop
                .computeIfAbsent(dropMap.nextOre(random), drop -> OreManager.getMaterial(drop.getItemStack()));
            if (material == null) continue;

            for (final int[] offset : growCluster(random, size)) {
                // Flag 2 skips neighbor updates, which are slow at this ore count and would make nearby lava flow
                OreManager
                    .setOreForWorldGen(world, x + offset[0], y + offset[1], z + offset[2], null, material, false, 2);
            }
        }

        return true;
    }

    /** Grows a connected blob from the origin and returns the {x, y, z} offsets of its blocks. */
    private static int[][] growCluster(Random random, int size) {
        final int[][] offsets = new int[size][];
        final boolean[] used = new boolean[CLUSTER_WIDTH * CLUSTER_WIDTH * CLUSTER_WIDTH];

        offsets[0] = new int[3];
        used[gridIndex(offsets[0])] = true;

        int count = 1;
        while (count < size) {
            final int[] next = offsets[random.nextInt(count)].clone();
            final int axis = random.nextInt(3);
            next[axis] += random.nextBoolean() ? 1 : -1;

            if (Math.abs(next[axis]) > CLUSTER_RADIUS || used[gridIndex(next)]) continue;

            used[gridIndex(next)] = true;
            offsets[count++] = next;
        }

        return offsets;
    }

    private static int gridIndex(int[] offset) {
        return ((offset[0] + CLUSTER_RADIUS) * CLUSTER_WIDTH + offset[1] + CLUSTER_RADIUS) * CLUSTER_WIDTH + offset[2]
            + CLUSTER_RADIUS;
    }
}
