package gregtech.common.pollution.pvnrt;

import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import com.gtnewhorizons.pvnrt.api.GasStash;
import com.gtnewhorizons.pvnrt.api.GasState;
import com.gtnewhorizons.pvnrt.api.GasWorld;

import gregtech.GTMod;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.pollution.Exhaust;
import gregtech.common.pollution.PollutionConfig;

@ParametersAreNonnullByDefault
public final class ExhaustVenting {

    private static final double PASCALS_PER_KILOPASCAL = 1000;

    private ExhaustVenting() {}

    public static boolean canVent(IGregTechTileEntity base) {
        return canVent(base.getWorld(), base.getXCoord(), base.getYCoord(), base.getZCoord());
    }

    public static boolean canVent(World world, int x, int y, int z) {
        if (world.isRemote || !GTMod.proxy.mPollution) return true;
        GasWorld gas = GasWorld.get(world);
        ChunkCoordinates vent = VentPosition.find(world, gas, x, y, z);
        if (vent == null) return false;
        GasState air = gas.getGasAt(vent.posX, vent.posY, vent.posZ);
        return air != null && air.getPressure() <= PollutionConfig.pvnrtMaxVentPressure * PASCALS_PER_KILOPASCAL;
    }

    public static void vent(IGregTechTileEntity base, Exhaust exhaust) {
        vent(base.getWorld(), base.getXCoord(), base.getYCoord(), base.getZCoord(), exhaust);
    }

    public static void vent(World world, int x, int y, int z, Exhaust exhaust) {
        if (world.isRemote || !GTMod.proxy.mPollution || exhaust.isEmpty()) return;
        GasWorld gas = GasWorld.get(world);
        ChunkCoordinates vent = VentPosition.find(world, gas, x, y, z);
        if (vent == null) return;
        double temperature = gas.getAir(x, y, z)
            .getTemperature();
        GasStash stash = GasStash.empty();
        exhaust.forEach((type, micromoles) -> stash.absorb(GasStash.create(type, micromoles, temperature)));
        gas.vent(vent.posX, vent.posY, vent.posZ, stash);
    }
}
