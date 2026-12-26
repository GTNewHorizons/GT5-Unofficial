package gregtech.common.pollution.pvnrt;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import com.gtnewhorizons.pvnrt.Gas;
import com.gtnewhorizons.pvnrt.api.GasStash;
import com.gtnewhorizons.pvnrt.api.GasState;
import com.gtnewhorizons.pvnrt.api.GasWorld;

import gregtech.GTMod;
import gregtech.api.pollution.ChunkPollutionType;
import gregtech.api.pollution.Exhaust;
import gregtech.common.pollution.Pollution;
import gregtech.common.pollution.PollutionConfig;

@ParametersAreNonnullByDefault
public final class PvnrtGasPollutionType implements ChunkPollutionType {

    private static final double PPM = 1_000_000;
    private static final int SKY_Y = 240;

    private final String id;
    private final Gas gas;

    private PvnrtGasPollutionType(String id, Gas gas) {
        this.id = id;
        this.gas = gas;
    }

    public static ChunkPollutionType create(String id, Gas gas) {
        return new PvnrtGasPollutionType(id, gas);
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public double getValue(World world, int x, int y, int z) {
        if (world.isRemote || !GTMod.proxy.mPollution) return 0;
        GasWorld gasWorld = GasWorld.get(world);
        double region = regionValue(gasWorld, x, z);

        double local = ventFraction(world, gasWorld, x, y, z);
        GasState air = gasWorld.getAir(x, y, z);
        if (Double.isNaN(local) || !hasGas(air)) return region;
        return Math.max(0, region + (local - fraction(air)) * PPM);
    }

    @Override
    public double getChunkValue(World world, int chunkX, int chunkZ) {
        if (world.isRemote || !GTMod.proxy.mPollution) return 0;
        return regionValue(GasWorld.get(world), chunkX << 4, chunkZ << 4);
    }

    @Override
    public void addPpm(World world, int chunkX, int chunkZ, double ppm) {
        changeRegion(world, chunkX, chunkZ, Math.round(ppm * micromolesPerPpm(world)));
    }

    @Override
    public void setPpm(World world, int chunkX, int chunkZ, double ppm) {
        long target = Math.round(Math.max(0, ppm) * micromolesPerPpm(world));
        long current = GasWorld.get(world)
            .getPollution(chunkX << 4, chunkZ << 4, gas);
        changeRegion(world, chunkX, chunkZ, target - current);
    }

    @Override
    public void release(World world, int x, int y, int z, double pollution) {
        long micromoles = Math.round(pollution * PollutionConfig.pvnrtMicromolesPerPollution);
        if (micromoles < 0) changeRegion(world, x >> 4, z >> 4, micromoles);
        else Pollution.vent(world, x, y, z, Exhaust.of(gas, micromoles));
    }

    private void changeRegion(World world, int chunkX, int chunkZ, long micromoles) {
        if (world.isRemote || !GTMod.proxy.mPollution) return;
        GasWorld gasWorld = GasWorld.get(world);
        int x = chunkX << 4;
        int z = chunkZ << 4;
        if (micromoles < 0) {
            gasWorld.removePollution(x, z, gas, -micromoles);
        } else if (micromoles > 0) {
            double temperature = gasWorld.getAir(x, SKY_Y, z)
                .getTemperature();
            gasWorld.ventToSky(x, SKY_Y, z, GasStash.create(gas, micromoles, temperature));
        }
    }

    private double regionValue(GasWorld gasWorld, int x, int z) {
        return Math.max(0, gasWorld.getPollution(x, z, gas)) / gasWorld.getPollutionLayerMoles();
    }

    private static double micromolesPerPpm(World world) {
        return GasWorld.get(world)
            .getPollutionLayerMoles();
    }

    private double ventFraction(World world, GasWorld gasWorld, int x, int y, int z) {
        ChunkCoordinates vent = VentPosition.find(world, gasWorld, x, y, z);
        if (vent == null) return Double.NaN;
        GasState state = gasWorld.getGasAt(vent.posX, vent.posY, vent.posZ);
        return hasGas(state) ? fraction(state) : Double.NaN;
    }

    private double fraction(GasState state) {
        return (double) state.getAmount(gas) / state.getTotalAmount();
    }

    private static boolean hasGas(@Nullable GasState state) {
        return state != null && !state.isEmpty();
    }
}
