package gregtech.common.pollution;

import net.minecraft.world.World;

import gregtech.api.pollution.FuelExhaust;

public class PollutionHelper {

    /**
     * Helper for emitting pollution from basic furnace blocks while they burn
     */
    public static void furnaceAddPollutionOnUpdate(World world, int x, int y, int z, double pollutionAmount) {
        if (!world.isRemote && (world.getTotalWorldTime() % 20) == 0) {
            Pollution.addPollution(world, x, y, z, pollutionAmount, FuelExhaust.COAL);
        }
    }
}
