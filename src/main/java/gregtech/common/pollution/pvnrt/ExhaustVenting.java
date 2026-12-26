package gregtech.common.pollution.pvnrt;

import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizons.pvnrt.api.GasStash;
import com.gtnewhorizons.pvnrt.api.GasState;
import com.gtnewhorizons.pvnrt.api.GasWorld;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.pollution.Exhaust;
import gregtech.common.pollution.PollutionConfig;

/** Go through {@link gregtech.common.pollution.Pollution} instead, which checks that pollution is on. */
@ParametersAreNonnullByDefault
public final class ExhaustVenting {

    private static final double PASCALS_PER_KILOPASCAL = 1000;

    private ExhaustVenting() {}

    public static boolean canVentFront(IGregTechTileEntity base) {
        World world = base.getWorld();
        ChunkCoordinates front = front(base);
        if (!world.blockExists(front.posX, front.posY, front.posZ)) return true;
        GasState air = GasWorld.get(world)
            .getGasAt(front.posX, front.posY, front.posZ);
        return air != null && air.getPressure() <= PollutionConfig.pvnrtMaxVentPressure * PASCALS_PER_KILOPASCAL;
    }

    public static void ventFront(IGregTechTileEntity base, Exhaust exhaust) {
        World world = base.getWorld();
        ChunkCoordinates front = front(base);
        GasWorld gas = GasWorld.get(world);
        GasStash stash = toStash(gas, front.posX, front.posY, front.posZ, exhaust);
        if (world.blockExists(front.posX, front.posY, front.posZ)) {
            gas.vent(front.posX, front.posY, front.posZ, stash);
        } else {
            gas.ventToSky(front.posX, front.posY, front.posZ, stash);
        }
    }

    private static ChunkCoordinates front(IGregTechTileEntity base) {
        ForgeDirection side = base.getFrontFacing();
        return new ChunkCoordinates(
            base.getXCoord() + side.offsetX,
            base.getYCoord() + side.offsetY,
            base.getZCoord() + side.offsetZ);
    }

    public static void vent(IGregTechTileEntity base, Exhaust exhaust) {
        vent(base.getWorld(), base.getXCoord(), base.getYCoord(), base.getZCoord(), exhaust);
    }

    public static void vent(World world, int x, int y, int z, Exhaust exhaust) {
        GasWorld gas = GasWorld.get(world);
        ChunkCoordinates vent = VentPosition.find(world, gas, x, y, z);
        if (vent == null && !VentPosition.bordersUnloaded(world, x, y, z)) return;
        GasStash stash = toStash(gas, x, y, z, exhaust);
        if (vent == null) gas.ventToSky(x, y, z, stash);
        else gas.vent(vent.posX, vent.posY, vent.posZ, stash);
    }

    private static GasStash toStash(GasWorld gas, int x, int y, int z, Exhaust exhaust) {
        double temperature = gas.getAir(x, y, z)
            .getTemperature();
        GasStash stash = GasStash.empty();
        exhaust.forEach((type, micromoles) -> stash.absorb(GasStash.create(type, micromoles, temperature)));
        return stash;
    }
}
