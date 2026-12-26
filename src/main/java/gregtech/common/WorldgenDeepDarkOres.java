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

/** Scatters the ores of the Deep Dark void miner through the stone of the Deep Dark, with the same weights. */
public class WorldgenDeepDarkOres extends GTWorldgen {

    private static final double ORE_FRACTION = 0.25;
    // Extra Utilities runs the world generators twice per Deep Dark chunk
    private static final double ORE_CHANCE_PER_PASS = 1 - Math.sqrt(1 - ORE_FRACTION);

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
        final int maxY = world.getHeight() - 1;

        for (int x = minX; x < minX + 16; x++) {
            for (int z = minZ; z < minZ + 16; z++) {
                for (int y = 1; y < maxY; y++) {
                    if (random.nextDouble() >= ORE_CHANCE_PER_PASS) continue;

                    final IOreMaterial material = materialsByDrop
                        .computeIfAbsent(dropMap.nextOre(random), drop -> OreManager.getMaterial(drop.getItemStack()));
                    if (material == null) continue;

                    OreManager.setOreForWorldGen(world, x, y, z, null, material, false);
                }
            }
        }

        return true;
    }
}
