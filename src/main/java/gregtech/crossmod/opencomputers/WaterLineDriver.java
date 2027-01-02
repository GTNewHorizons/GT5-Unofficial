package gregtech.crossmod.opencomputers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.common.tileentities.machines.multi.purification.LinkedPurificationUnit;
import gregtech.common.tileentities.machines.multi.purification.MTEPurificationPlant;
import gregtech.common.tileentities.machines.multi.purification.MTEPurificationUnitBase;
import li.cil.oc.api.Driver;
import li.cil.oc.api.Network;
import li.cil.oc.api.driver.NamedBlock;
import li.cil.oc.api.driver.SidedBlock;
import li.cil.oc.api.machine.Arguments;
import li.cil.oc.api.machine.Callback;
import li.cil.oc.api.machine.Context;
import li.cil.oc.api.network.Visibility;
import li.cil.oc.api.prefab.ManagedEnvironment;

public final class WaterLineDriver implements SidedBlock {

    public static void register() {
        Driver.add(new WaterLineDriver());
    }

    private static MTEPurificationPlant plantAt(World world, int x, int y, int z) {
        if (world.blockExists(x, y, z) && world.getTileEntity(x, y, z) instanceof IGregTechTileEntity tile
            && tile.getMetaTileEntity() instanceof MTEPurificationPlant plant) return plant;
        return null;
    }

    @Override
    public boolean worksWith(World world, int x, int y, int z, ForgeDirection side) {
        return plantAt(world, x, y, z) != null;
    }

    @Override
    public ManagedEnvironment createEnvironment(World world, int x, int y, int z, ForgeDirection side) {
        MTEPurificationPlant plant = plantAt(world, x, y, z);
        return plant == null ? null : new Environment(plant);
    }

    public static final class Environment extends ManagedEnvironment implements NamedBlock {

        private final MTEPurificationPlant plant;

        Environment(MTEPurificationPlant plant) {
            this.plant = plant;
            setNode(
                Network.newNode(this, Visibility.Network)
                    .withComponent(preferredName())
                    .create());
        }

        @Override
        public String preferredName() {
            return "gt_waterline";
        }

        @Override
        public int priority() {
            return Integer.MIN_VALUE;
        }

        private boolean available(IGregTechTileEntity tile) {
            return tile != null && !tile.isDead()
                && tile.getWorld()
                    .blockExists(tile.getXCoord(), tile.getYCoord(), tile.getZCoord())
                && tile.getWorld()
                    .getTileEntity(tile.getXCoord(), tile.getYCoord(), tile.getZCoord()) == tile;
        }

        private boolean linked(MTEPurificationUnitBase<?> unit) {
            IGregTechTileEntity tile = unit.getBaseMetaTileEntity();
            return unit.getController() == plant && available(tile) && tile.getMetaTileEntity() == unit;
        }

        @Callback(doc = "function():table -- Read the plant and its loaded purification units.")
        public Object[] getWaterLineData(Context context, Arguments args) {
            if (!available(plant.getBaseMetaTileEntity())) return new Object[] { null, "Plant unavailable" };
            boolean active = plant.getMaxProgresstime() > 0;
            List<Map<String, Object>> units = new ArrayList<>();
            for (LinkedPurificationUnit link : plant.getLinkedUnits()) {
                MTEPurificationUnitBase<?> unit = link.metaTileEntity();
                if (!linked(unit)) continue;
                IGregTechTileEntity tile = unit.getBaseMetaTileEntity();
                Map<String, Object> data = new HashMap<>();
                data.put("tier", unit.getWaterTier());
                data.put("x", tile.getXCoord());
                data.put("y", (int) tile.getYCoord());
                data.put("z", tile.getZCoord());
                data.put("workAllowed", unit.isAllowedToWork());
                boolean running = active && link.isActive() && unit.getMaxProgresstime() > 0;
                data.put("active", running);
                data.put("state", link.getWaterLineState(active, running));
                if (running) {
                    data.put("successChance", unit.getWaterLineSuccessChance());
                    unit.addWaterLineData(data);
                }
                units.add(data);
            }
            return new Object[] { Map.of(
                "version",
                1,
                "active",
                active,
                "workAllowed",
                plant.isAllowedToWork(),
                "progressTicks",
                active ? plant.getProgresstime() : 0,
                "durationTicks",
                plant.getMaxProgresstime(),
                "units",
                units.toArray()) };
        }

        @Callback(doc = "function(allowed:boolean):boolean -- Allow or disable plant operation.")
        public Object[] setWaterLineWorkAllowed(Context context, Arguments args) {
            boolean allowed = args.checkBoolean(0);
            if (!available(plant.getBaseMetaTileEntity())) return new Object[] { null, "Plant unavailable" };
            if (allowed) plant.enableWorking();
            else plant.disableWorking();
            return new Object[] { plant.isAllowedToWork() };
        }

        @Callback(
            doc = "function(x:number,y:number,z:number,allowed:boolean):boolean -- Set work permission for a linked unit.")
        public Object[] setWaterUnitWorkAllowed(Context context, Arguments args) {
            int x = args.checkInteger(0);
            int y = args.checkInteger(1);
            int z = args.checkInteger(2);
            boolean allowed = args.checkBoolean(3);
            if (!available(plant.getBaseMetaTileEntity())) return new Object[] { null, "Plant unavailable" };
            for (LinkedPurificationUnit link : plant.getLinkedUnits()) {
                MTEPurificationUnitBase<?> unit = link.metaTileEntity();
                if (!linked(unit)) continue;
                IGregTechTileEntity tile = unit.getBaseMetaTileEntity();
                if (tile.getXCoord() == x && tile.getYCoord() == y && tile.getZCoord() == z) {
                    if (allowed) unit.enableWorking();
                    else unit.disableWorking();
                    return new Object[] { unit.isAllowedToWork() };
                }
            }
            return new Object[] { null, "Unit unavailable or unlinked" };
        }
    }
}
