package gregtech.common.pollution.pvnrt;

import java.util.Locale;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import com.gtnewhorizon.gtnhlib.util.CoordinatePacker;
import com.gtnewhorizons.pvnrt.api.GasState;
import com.gtnewhorizons.pvnrt.api.GasWorld;

import gregtech.GTMod;
import gregtech.api.pollution.EmittingPollutionType;
import gregtech.api.util.GTUtility;
import gregtech.common.pollution.PollutionConfig;

@ParametersAreNonnullByDefault
public final class PvnrtHeatPollutionType implements EmittingPollutionType {

    private static final double MILLIJOULES_PER_JOULE = 1_000;
    private static final double MAX_EMITTED_MILLIJOULES = 1e12;
    private static final long NO_SOURCE = Long.MIN_VALUE;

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
    public void emit(World world, int x, int y, int z, double strength) {
        if (world.isRemote || !GTMod.proxy.mPollution || strength == 0) return;
        GasWorld gas = GasWorld.get(world);
        ChunkCoordinates vent = VentPosition.find(world, gas, x, y, z);
        if (vent == null) return;
        gas.heat(vent.posX, vent.posY, vent.posZ, emittedMillijoules(strength), CoordinatePacker.pack(x, y, z));
    }

    @Override
    public double getValue(World world, int x, int y, int z) {
        if (world.isRemote) return 0;
        return aboveAir(world, x, y, z, NO_SOURCE);
    }

    @Override
    public double getValueFromOthers(World world, int x, int y, int z) {
        if (world.isRemote) return 0;
        return aboveAir(world, x, y, z, CoordinatePacker.pack(x, y, z));
    }

    private static double aboveAir(World world, int x, int y, int z, long without) {
        double temperature = ventTemperature(world, x, y, z, without);
        if (Double.isNaN(temperature)) return 0;
        return (temperature - airTemperature(world, x, y, z)) * PollutionConfig.pvnrtHeatPerKelvin;
    }

    @Override
    public String formatValue(World world, int x, int y, int z) {
        if (world.isRemote) return "0.0";
        double temperature = ventTemperature(world, x, y, z, NO_SOURCE);
        if (Double.isNaN(temperature)) return "0.0 (no simulated gas)";
        double aboveAir = temperature - airTemperature(world, x, y, z);
        return String.format(
            Locale.ROOT,
            "%.1f (%+.1f K, %.1f K)",
            aboveAir * PollutionConfig.pvnrtHeatPerKelvin,
            aboveAir,
            temperature);
    }

    private static long emittedMillijoules(double strength) {
        double millijoules = strength * PollutionConfig.pvnrtJoulesPerHeat * MILLIJOULES_PER_JOULE;
        return Math.round(GTUtility.clamp(millijoules, -MAX_EMITTED_MILLIJOULES, MAX_EMITTED_MILLIJOULES));
    }

    private static double ventTemperature(World world, int x, int y, int z, long without) {
        GasWorld gas = GasWorld.get(world);
        ChunkCoordinates vent = VentPosition.find(world, gas, x, y, z);
        if (vent == null) return Double.NaN;
        GasState state = gas.getGasAt(vent.posX, vent.posY, vent.posZ);
        if (!hasGas(state)) return Double.NaN;
        return without == NO_SOURCE ? state.getTemperature()
            : gas.getTemperatureWithout(vent.posX, vent.posY, vent.posZ, without);
    }

    private static double airTemperature(World world, int x, int y, int z) {
        return GasWorld.get(world)
            .getAir(x, y, z)
            .getTemperature();
    }

    private static boolean hasGas(@Nullable GasState state) {
        return state != null && !state.isEmpty();
    }
}
