package gregtech.common.pollution;

import net.minecraft.world.World;

import gregtech.api.pollution.FuelExhaust;

public class PollutionHelper {

    /**
     * Pollutes once a second at the furnace. Called every tick while it burns.
     */
    public static void furnaceAddPollutionOnUpdate(World world, int x, int y, int z, int pollutionAmount) {
        if (!world.isRemote && (world.getTotalWorldTime() % 20) == 0) {
            Pollution.addPollution(world, x, y, z, pollutionAmount, FuelExhaust.COAL);
        }
    }
}
