package gregtech.common;

import java.util.Arrays;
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
    // The grid has a border of 1 block that is always marked as used, which keeps clusters within their radius
    private static final int GRID_RADIUS = CLUSTER_RADIUS + 1;
    private static final int GRID_WIDTH = 2 * GRID_RADIUS + 1;
    private static final int[] NEIGHBOR_DELTAS = { 1, -1, GRID_WIDTH, -GRID_WIDTH, GRID_WIDTH * GRID_WIDTH,
        -GRID_WIDTH * GRID_WIDTH };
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

        final boolean[] used = createGrid();
        final int[] cluster = new int[MAX_CLUSTER_SIZE];

        for (int i = 0; i < clusters; i++) {
            final int x = minX + random.nextInt(16);
            final int y = random.nextInt(height);
            final int z = minZ + random.nextInt(16);
            final int size = MIN_CLUSTER_SIZE + random.nextInt(MAX_CLUSTER_SIZE - MIN_CLUSTER_SIZE + 1);

            final IOreMaterial material = materialsByDrop
                .computeIfAbsent(dropMap.nextOre(random), drop -> OreManager.getMaterial(drop.getItemStack()));
            if (material == null) continue;

            growCluster(random, size, used, cluster);

            for (int j = 0; j < size; j++) {
                final int index = cluster[j];
                final int oreX = x + index / (GRID_WIDTH * GRID_WIDTH) - GRID_RADIUS;
                final int oreY = y + index / GRID_WIDTH % GRID_WIDTH - GRID_RADIUS;
                final int oreZ = z + index % GRID_WIDTH - GRID_RADIUS;
                // Flag 2 skips neighbor updates, which are slow at this ore count and would make nearby lava flow
                OreManager.setOreForWorldGen(world, oreX, oreY, oreZ, null, material, false, 2);
            }
        }

        return true;
    }

    /** Grows a connected blob from the grid's center and writes the grid indices of its blocks to {@code cluster}. */
    private static void growCluster(Random random, int size, boolean[] used, int[] cluster) {
        cluster[0] = gridIndex(GRID_RADIUS, GRID_RADIUS, GRID_RADIUS);
        used[cluster[0]] = true;

        int count = 1;
        while (count < size) {
            final int next = cluster[random.nextInt(count)] + NEIGHBOR_DELTAS[random.nextInt(6)];
            if (used[next]) continue;

            used[next] = true;
            cluster[count++] = next;
        }

        // Leaves the grid ready for the next cluster
        for (int i = 0; i < size; i++) {
            used[cluster[i]] = false;
        }
    }

    private static boolean[] createGrid() {
        final boolean[] used = new boolean[GRID_WIDTH * GRID_WIDTH * GRID_WIDTH];
        Arrays.fill(used, true);
        for (int x = 1; x < GRID_WIDTH - 1; x++) {
            for (int y = 1; y < GRID_WIDTH - 1; y++) {
                final int start = gridIndex(x, y, 1);
                Arrays.fill(used, start, start + GRID_WIDTH - 2, false);
            }
        }
        return used;
    }

    private static int gridIndex(int x, int y, int z) {
        return (x * GRID_WIDTH + y) * GRID_WIDTH + z;
    }
}
