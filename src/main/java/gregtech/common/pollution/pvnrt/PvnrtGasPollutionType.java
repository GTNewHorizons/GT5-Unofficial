package gregtech.common.pollution.pvnrt;

import java.util.Locale;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizons.pvnrt.Gas;
import com.gtnewhorizons.pvnrt.api.GasStash;
import com.gtnewhorizons.pvnrt.api.GasState;
import com.gtnewhorizons.pvnrt.api.GasWorld;
import com.gtnewhorizons.pvnrt.atmosphere.Atmosphere;
import com.gtnewhorizons.pvnrt.volumes.VolumeTicker;

import gregtech.GTMod;
import gregtech.api.pollution.ChunkPollutionType;
import gregtech.api.util.GTUtility;
import gregtech.common.pollution.PollutionConfig;

@ParametersAreNonnullByDefault
public final class PvnrtGasPollutionType implements ChunkPollutionType {

    private static final double PPM = 1_000_000;
    private static final double MIN_MICROMOLES_PER_POLLUTION = 1;
    private static final int REGION_SECTION_Y = 15;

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

    public Gas getGas() {
        return gas;
    }

    @Override
    public double getValue(World world, int x, int y, int z) {
        if (world.isRemote || !GTMod.proxy.mPollution) return 0;
        GasWorld gasWorld = GasWorld.get(world);
        double region = regionValue(gasWorld, x, z);

        double local = fractionAround(gasWorld, x, y, z);
        GasState air = gasWorld.getAir(x, y, z);
        if (Double.isNaN(local) || !hasGas(air)) return region;
        return Math.max(0, region + (local - fraction(air)) * PPM);
    }

    @Override
    public String formatValue(World world, int x, int y, int z) {
        return String.format(Locale.ROOT, "%.1f ppm", getValue(world, x, y, z));
    }

    @Override
    public int get(World world, int chunkX, int chunkZ) {
        return GTUtility.safeInt(Math.round(getChunkValue(world, chunkX, chunkZ)), 0);
    }

    @Override
    public double getChunkValue(World world, int chunkX, int chunkZ) {
        if (world.isRemote || !GTMod.proxy.mPollution) return 0;
        return regionValue(GasWorld.get(world), chunkX << 4, chunkZ << 4);
    }

    @Override
    public void add(World world, int chunkX, int chunkZ, int delta) {
        addToRegion(world, chunkX, chunkZ, Math.round(delta * micromolesPerPpm(world, chunkX, chunkZ)));
    }

    @Override
    public void addAt(World world, int x, int y, int z, int delta) {
        long micromoles = toMicromoles(delta);
        if (micromoles <= 0 || world.isRemote || !GTMod.proxy.mPollution) return;
        GasWorld gasWorld = GasWorld.get(world);
        ChunkCoordinates vent = VentPosition.find(world, gasWorld, x, y, z);
        if (vent == null) return;
        double temperature = gasWorld.getAir(x, y, z)
            .getTemperature();
        gasWorld.vent(vent.posX, vent.posY, vent.posZ, GasStash.create(gas, micromoles, temperature));
    }

    @Override
    public void set(World world, int chunkX, int chunkZ, int amount) {
        double ppm = amount - getChunkValue(world, chunkX, chunkZ);
        addToRegion(world, chunkX, chunkZ, Math.round(ppm * micromolesPerPpm(world, chunkX, chunkZ)));
    }

    private void addToRegion(World world, int chunkX, int chunkZ, long micromoles) {
        if (micromoles <= 0 || world.isRemote || !GTMod.proxy.mPollution) return;
        Atmosphere atmosphere = atmosphere(world);
        double temperature = atmosphere.getAir(chunkX, REGION_SECTION_Y, chunkZ)
            .getTemperature();
        GasStash stash = GasStash.create(gas, micromoles, temperature);
        atmosphere.release(chunkX, REGION_SECTION_Y, chunkZ, stash.getMixture());
    }

    private double regionValue(GasWorld gasWorld, int x, int z) {
        return Math.max(0, gasWorld.getPollution(x, z, gas)) / gasWorld.getPollutionLayerMoles(x, z);
    }

    private static double micromolesPerPpm(World world, int chunkX, int chunkZ) {
        return GasWorld.get(world)
            .getPollutionLayerMoles(chunkX << 4, chunkZ << 4);
    }

    private static long toMicromoles(int pollution) {
        return Math.round(pollution * micromolesPerPollution());
    }

    private static double micromolesPerPollution() {
        return Math.max(MIN_MICROMOLES_PER_POLLUTION, PollutionConfig.pvnrtMicromolesPerPollution);
    }

    private static Atmosphere atmosphere(World world) {
        return VolumeTicker.get(world)
            .getState().atmosphere;
    }

    private double fractionAround(GasWorld gasWorld, int x, int y, int z) {
        GasState here = gasWorld.getGasAt(x, y, z);
        if (hasGas(here)) return fraction(here);

        double sum = 0;
        int count = 0;
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            GasState beside = gasWorld.getGasAt(x + side.offsetX, y + side.offsetY, z + side.offsetZ);
            if (!hasGas(beside)) continue;
            sum += fraction(beside);
            count++;
        }
        return count == 0 ? Double.NaN : sum / count;
    }

    private double fraction(GasState state) {
        return (double) state.getAmount(gas) / state.getTotalAmount();
    }

    private static boolean hasGas(@Nullable GasState state) {
        return state != null && !state.isEmpty() && state.getTotalAmount() > 0;
    }
}
