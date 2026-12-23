package gregtech.common.misc;

import static gregtech.GTLoggers.GT_FML_LOGGER;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.math.BigInteger;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.storage.MapStorage;
import net.minecraftforge.event.world.WorldEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import gregtech.common.misc.spaceprojects.SpaceProjectManager;

/**
 * Moves wireless EU saved before 2.10 into the owners' teams, once per world. The old data stays in this file until the
 * teams holding the EU have been written, so a crash before that just runs the migration again.
 * TODO: Please remove past 2.10.0!
 */
@Deprecated
public class GlobalEnergyWorldSavedData extends WorldSavedData {

    public static GlobalEnergyWorldSavedData INSTANCE;

    private static final String DATA_NAME = "GregTech_WirelessEUWorldSavedData";
    private static final String DEPRECATED = "deprecated";

    private static final String GlobalEnergyNBTTag = "GregTech_GlobalEnergy_MapNBTTag";
    private static final String GlobalEnergyTeamNBTTag = "GregTech_GlobalEnergyTeam_MapNBTTag";

    /** The data from before teams, null once there's nothing left to move. */
    private NBTTagCompound legacyData;
    /** Set when the old data couldn't be read. Nothing was moved then, so it's kept instead of being thrown away. */
    private boolean unreadable;

    private static void loadInstance(World world) {

        MapStorage storage = world.mapStorage;
        INSTANCE = (GlobalEnergyWorldSavedData) storage.loadData(GlobalEnergyWorldSavedData.class, DATA_NAME);
        if (INSTANCE == null) {
            INSTANCE = new GlobalEnergyWorldSavedData();
            storage.setData(DATA_NAME, INSTANCE);
        }
        INSTANCE.markDirty();
    }

    @SuppressWarnings("unused")
    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        if (!event.world.isRemote && event.world.provider.dimensionId == 0) {
            loadInstance(event.world);
        }
    }

    // GTNHLib writes the teams in these same events at normal priority, so by now they are on disk.
    @SuppressWarnings("unused")
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onWorldSave(WorldEvent.Save event) {
        finishMigration(event.world);
    }

    // With saving turned off there is no save event, but GTNHLib still writes the teams on unload.
    @SuppressWarnings("unused")
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onWorldUnload(WorldEvent.Unload event) {
        finishMigration(event.world);
    }

    private static void finishMigration(World world) {
        if (world.isRemote || world.provider.dimensionId != 0) return;
        if (INSTANCE == null || INSTANCE.legacyData == null || INSTANCE.unreadable) return;
        INSTANCE.legacyData = null;
        INSTANCE.markDirty();
        world.mapStorage.saveAllData();
    }

    public GlobalEnergyWorldSavedData() {
        super(DATA_NAME);
    }

    @SuppressWarnings("unused")
    public GlobalEnergyWorldSavedData(String name) {
        super(name);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbtTagCompound) {
        // only load data once for migration
        if (nbtTagCompound.hasKey(DEPRECATED)) return;

        legacyData = (NBTTagCompound) nbtTagCompound.copy();
        if (nbtTagCompound.hasKey(GlobalEnergyNBTTag)) migrateEnergy(nbtTagCompound.getByteArray(GlobalEnergyNBTTag));
        if (nbtTagCompound.hasKey(GlobalEnergyTeamNBTTag))
            migrateOldTeams(nbtTagCompound.getByteArray(GlobalEnergyTeamNBTTag));
    }

    private void migrateEnergy(byte[] data) {
        Map<?, ?> energy;
        try {
            energy = readMap(data);
        } catch (IOException | ClassNotFoundException | RuntimeException exception) {
            GT_FML_LOGGER.error("Could not read the old wireless EU, none of it was moved to teams", exception);
            unreadable = true;
            return;
        }
        for (Map.Entry<?, ?> entry : energy.entrySet()) {
            try {
                UUID owner = UUID.fromString(
                    entry.getKey()
                        .toString());
                BigInteger eu = (BigInteger) entry.getValue();
                if (eu.signum() == 0) continue;
                // Several owners can share a team, so add to its balance instead of replacing it.
                if (WirelessNetworkManager.addEUToGlobalEnergyMap(owner, eu)) {
                    GT_FML_LOGGER.info("Moved {} wireless EU from {} to their team", eu, owner);
                } else {
                    GT_FML_LOGGER.error("Could not move {} wireless EU from {} to their team", eu, owner);
                }
            } catch (RuntimeException exception) {
                // probably a malformed uuid. in any case, try carry on with the load
                GT_FML_LOGGER.error("Could not move old wireless EU entry {}", entry, exception);
            }
        }
    }

    private static void migrateOldTeams(byte[] data) {
        Map<?, ?> oldTeams;
        try {
            oldTeams = readMap(data);
        } catch (IOException | ClassNotFoundException | RuntimeException exception) {
            GT_FML_LOGGER.error("{} FAILED", GlobalEnergyTeamNBTTag, exception);
            return;
        }
        for (Map.Entry<?, ?> entry : oldTeams.entrySet()) {
            try {
                SpaceProjectManager
                    .putInTeam(UUID.fromString((String) entry.getKey()), UUID.fromString((String) entry.getValue()));
            } catch (RuntimeException ignored) {
                // probably a malformed uuid. in any case, try carry on with the load
            }
        }
    }

    private static Map<?, ?> readMap(byte[] data) throws IOException, ClassNotFoundException {
        try (ObjectInputStream stream = new ObjectInputStream(new ByteArrayInputStream(data))) {
            return (Map<?, ?>) stream.readObject();
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbtTagCompound) {
        if (legacyData == null) {
            nbtTagCompound.setBoolean(DEPRECATED, true);
            return;
        }
        copyLegacyTag(nbtTagCompound, GlobalEnergyNBTTag);
        copyLegacyTag(nbtTagCompound, GlobalEnergyTeamNBTTag);
    }

    private void copyLegacyTag(NBTTagCompound target, String key) {
        if (legacyData.hasKey(key)) target.setByteArray(key, legacyData.getByteArray(key));
    }
}
