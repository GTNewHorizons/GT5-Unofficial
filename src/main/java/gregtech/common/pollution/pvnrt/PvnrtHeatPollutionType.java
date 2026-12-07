package gregtech.common.pollution.pvnrt;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizons.pvnrt.Gases;
import com.gtnewhorizons.pvnrt.api.GasStash;
import com.gtnewhorizons.pvnrt.api.GasState;
import com.gtnewhorizons.pvnrt.api.GasWorld;
import com.gtnewhorizons.pvnrt.volumes.VolumeTicker;

import gregtech.GTMod;
import gregtech.api.pollution.EmittingPollutionType;
import gregtech.api.util.GTUtility;
import gregtech.common.pollution.PollutionConfig;

@ParametersAreNonnullByDefault
public final class PvnrtHeatPollutionType implements EmittingPollutionType {

    private static final int MAX_RADIUS = 64;
    private static final long CARRIER_MICROMOLES = 1_000;
    private static final double MILLIJOULES_PER_JOULE = 1_000;
    private static final double MAX_EMITTED_MILLIJOULES = 1e12;

    private final String id;

    private PvnrtHeatPollutionType(String id) {
        this.id = id;
    }

    public static EmittingPollutionType create(String id) {
        return new PvnrtHeatPollutionType(id);
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public int getMaxRadius() {
        return MAX_RADIUS;
    }

    @Override
    public void emit(World world, int x, int y, int z, double strength, int radius) {
        if (world.isRemote || !GTMod.proxy.mPollution || strength == 0) return;
        GasWorld gas = GasWorld.get(world);
        ChunkCoordinates vent = VentPosition.find(world, gas, x, y, z);
        if (vent == null) return;
        GasStash carrier = GasStash.create(Gases.NITROGEN, CARRIER_MICROMOLES, airTemperature(world, x, y, z));
        carrier.getMixture()
            .addEnergy(emittedMillijoules(strength));
        gas.vent(vent.posX, vent.posY, vent.posZ, carrier);
    }

    @Override
    public boolean remove(World world, int x, int y, int z) {
        return false;
    }

    @Override
    public double getValue(World world, int x, int y, int z) {
        if (world.isRemote) return 0;
        double temperature = temperatureAround(GasWorld.get(world), x, y, z);
        if (Double.isNaN(temperature)) return 0;
        return (temperature - airTemperature(world, x, y, z)) * PollutionConfig.pvnrtHeatPerKelvin;
    }

    @Override
    public String formatValue(World world, int x, int y, int z) {
        if (world.isRemote) return "0.0";
        double temperature = temperatureAround(GasWorld.get(world), x, y, z);
        if (Double.isNaN(temperature)) return "0.0 (no simulated gas)";
        double aboveAir = temperature - airTemperature(world, x, y, z);
        return String
            .format("%.1f (%+.1f K, %.1f K)", aboveAir * PollutionConfig.pvnrtHeatPerKelvin, aboveAir, temperature);
    }

    private static long emittedMillijoules(double strength) {
        double millijoules = strength * PollutionConfig.pvnrtJoulesPerHeat * MILLIJOULES_PER_JOULE;
        return Math.round(GTUtility.clamp(millijoules, -MAX_EMITTED_MILLIJOULES, MAX_EMITTED_MILLIJOULES));
    }

    private static double temperatureAround(GasWorld gas, int x, int y, int z) {
        GasState here = gas.getGasAt(x, y, z);
        if (hasGas(here)) return here.getTemperature();

        double sum = 0;
        int count = 0;
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            GasState beside = gas.getGasAt(x + side.offsetX, y + side.offsetY, z + side.offsetZ);
            if (!hasGas(beside)) continue;
            sum += beside.getTemperature();
            count++;
        }
        return count == 0 ? Double.NaN : sum / count;
    }

    private static double airTemperature(World world, int x, int y, int z) {
        return VolumeTicker.get(world)
            .getState().atmosphere.getAir(x >> 4, y >> 4, z >> 4)
                .getTemperature();
    }

    private static boolean hasGas(@Nullable GasState state) {
        return state != null && !state.isEmpty();
    }
}
