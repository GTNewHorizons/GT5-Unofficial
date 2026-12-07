package gregtech.common.pollution.pvnrt;

import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import com.gtnewhorizons.pvnrt.api.GasStash;
import com.gtnewhorizons.pvnrt.api.GasState;
import com.gtnewhorizons.pvnrt.api.GasWorld;
import com.gtnewhorizons.pvnrt.volumes.VolumeTicker;

import gregtech.GTMod;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.pollution.Exhaust;
import gregtech.common.pollution.PollutionConfig;

@ParametersAreNonnullByDefault
public final class ExhaustVenting {

    private static final double PASCALS_PER_KILOPASCAL = 1000;

    private ExhaustVenting() {}

    public static boolean canVent(IGregTechTileEntity base) {
        World world = base.getWorld();
        if (world.isRemote || !GTMod.proxy.mPollution) return true;
        GasWorld gas = GasWorld.get(world);
        ChunkCoordinates vent = VentPosition.find(world, gas, base.getXCoord(), base.getYCoord(), base.getZCoord());
        if (vent == null) return false;
        GasState air = gas.getGasAt(vent.posX, vent.posY, vent.posZ);
        return air != null && air.getPressure() <= PollutionConfig.pvnrtMaxVentPressure * PASCALS_PER_KILOPASCAL;
    }

    public static void vent(IGregTechTileEntity base, Exhaust exhaust) {
        World world = base.getWorld();
        if (world.isRemote || !GTMod.proxy.mPollution || exhaust.isEmpty()) return;
        int x = base.getXCoord();
        int y = base.getYCoord();
        int z = base.getZCoord();
        GasWorld gas = GasWorld.get(world);
        ChunkCoordinates vent = VentPosition.find(world, gas, x, y, z);
        if (vent == null) return;
        double temperature = VolumeTicker.get(world)
            .getState().atmosphere.getAir(x >> 4, y >> 4, z >> 4)
                .getTemperature();
        GasStash stash = GasStash.empty();
        exhaust.forEach((type, micromoles) -> stash.absorb(GasStash.create(type, micromoles, temperature)));
        gas.vent(vent.posX, vent.posY, vent.posZ, stash);
    }
}
