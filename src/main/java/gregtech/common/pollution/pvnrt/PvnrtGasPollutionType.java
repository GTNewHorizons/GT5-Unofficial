package gregtech.common.pollution.pvnrt;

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
import com.gtnewhorizons.pvnrt.atmosphere.PollutedAtmosphere;
import com.gtnewhorizons.pvnrt.atmosphere.PollutionRegion;
import com.gtnewhorizons.pvnrt.volumes.VolumeTicker;

import gregtech.GTMod;
import gregtech.api.pollution.ChunkPollutionType;
import gregtech.api.util.GTUtility;
import gregtech.common.pollution.PollutionConfig;

@ParametersAreNonnullByDefault
public final class PvnrtGasPollutionType implements ChunkPollutionType {

    private static final int CHUNKS_PER_REGION = PollutedAtmosphere.REGION_CHUNKS * PollutedAtmosphere.REGION_CHUNKS;
    private static final double MICROMOLES_PER_MOLE = 1_000_000;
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
        PollutedAtmosphere atmosphere = pollutedAtmosphere(world);
        if (atmosphere == null) return 0;
        double region = regionValue(atmosphere, x >> 4, z >> 4);

        double local = fractionAround(GasWorld.get(world), x, y, z);
        GasState air = atmosphere.getAir(x >> 4, y >> 4, z >> 4);
        if (Double.isNaN(local) || !hasGas(air)) return region;
        double layerMicromoles = atmosphere.getLayerMoles() * MICROMOLES_PER_MOLE;
        return Math.max(0, region + (local - fraction(air)) * layerMicromoles / micromolesPerChunkUnit());
    }

    @Override
    public int get(World world, int chunkX, int chunkZ) {
        if (world.isRemote || !GTMod.proxy.mPollution) return 0;
        PollutedAtmosphere atmosphere = pollutedAtmosphere(world);
        if (atmosphere == null) return 0;
        return GTUtility.safeInt(Math.round(regionValue(atmosphere, chunkX, chunkZ)), 0);
    }

    @Override
    public void add(World world, int chunkX, int chunkZ, int delta) {
        addToRegion(world, chunkX, chunkZ, Math.round(delta * micromolesPerChunkUnit()));
    }

    @Override
    public void addAt(World world, int x, int y, int z, int delta) {
        long micromoles = toMicromoles(delta);
        if (micromoles <= 0 || world.isRemote || !GTMod.proxy.mPollution) return;
        GasWorld gasWorld = GasWorld.get(world);
        ChunkCoordinates vent = VentPosition.find(world, gasWorld, x, y, z);
        if (vent == null) return;
        double temperature = atmosphere(world).getAir(x >> 4, y >> 4, z >> 4)
            .getTemperature();
        gasWorld.vent(vent.posX, vent.posY, vent.posZ, GasStash.create(gas, micromoles, temperature));
    }

    @Override
    public void set(World world, int chunkX, int chunkZ, int amount) {
        long delta = Math.round((amount - (double) get(world, chunkX, chunkZ)) * micromolesPerChunkUnit());
        addToRegion(world, chunkX, chunkZ, delta);
    }

    private void addToRegion(World world, int chunkX, int chunkZ, long micromoles) {
        if (micromoles <= 0 || world.isRemote || !GTMod.proxy.mPollution) return;
        Atmosphere atmosphere = atmosphere(world);
        double temperature = atmosphere.getAir(chunkX, REGION_SECTION_Y, chunkZ)
            .getTemperature();
        GasStash stash = GasStash.create(gas, micromoles, temperature);
        atmosphere.release(chunkX, REGION_SECTION_Y, chunkZ, stash.getMixture());
    }

    private double regionValue(PollutedAtmosphere atmosphere, int chunkX, int chunkZ) {
        PollutionRegion region = atmosphere.getPollution(chunkX, chunkZ);
        if (region == null) return 0;
        return Math.max(0, region.getExcess(gas)) / micromolesPerChunkUnit();
    }

    private double micromolesPerChunkUnit() {
        return CHUNKS_PER_REGION * micromolesPerPollution();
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

    @Nullable
    private static PollutedAtmosphere pollutedAtmosphere(World world) {
        return atmosphere(world) instanceof PollutedAtmosphere polluted ? polluted : null;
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
