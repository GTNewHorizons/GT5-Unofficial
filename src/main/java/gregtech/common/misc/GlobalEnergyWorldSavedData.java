package gregtech.common.misc;

import static gregtech.GTLoggers.GT_FML_LOGGER;
import static gregtech.common.misc.GlobalVariableStorage.GlobalEnergy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.storage.MapStorage;
import net.minecraftforge.event.world.WorldEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import gregtech.api.util.FilteredObjectInputStream;
import gregtech.common.misc.spaceprojects.SpaceProjectManager;

/**
 * TODO: Please remove past 2.10.0!
 */
@Deprecated
public class GlobalEnergyWorldSavedData extends WorldSavedData {

    public static GlobalEnergyWorldSavedData INSTANCE;

    private static final String DATA_NAME = "GregTech_WirelessEUWorldSavedData";
    private static final String DEPRECATED = "deprecated";

    private static final String GlobalEnergyNBTTag = "GregTech_GlobalEnergy_MapNBTTag";
    private static final String GlobalEnergyTeamNBTTag = "GregTech_GlobalEnergyTeam_MapNBTTag";

    private boolean deprecated = false;

    private static void loadInstance(World world) {

        GlobalEnergy.clear();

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

    public GlobalEnergyWorldSavedData() {
        super(DATA_NAME);
    }

    @SuppressWarnings("unused")
    public GlobalEnergyWorldSavedData(String name) {
        super(name);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void readFromNBT(NBTTagCompound nbtTagCompound) {
        deprecated = true;
        if (nbtTagCompound.hasKey(DEPRECATED)) {
            // only load data once for migration
            return;
        }

        try {
            byte[] ba = nbtTagCompound.getByteArray(GlobalEnergyNBTTag);
            InputStream byteArrayInputStream = new ByteArrayInputStream(ba);
            ObjectInputStream objectInputStream = new FilteredObjectInputStream(
                byteArrayInputStream,
                HashMap.class,
                UUID.class,
                BigInteger.class,
                Number.class,
                byte[].class);
            Object data = objectInputStream.readObject();
            HashMap<Object, BigInteger> hashData = (HashMap<Object, BigInteger>) data;
            for (Map.Entry<Object, BigInteger> entry : hashData.entrySet()) {
                try {
                    UUID leaderUUID = UUID.fromString(
                        entry.getKey()
                            .toString());
                    WirelessNetworkManager.setUserEU(leaderUUID, entry.getValue());
                } catch (RuntimeException ignored) {
                    // probably a malformed uuid. in any case, try carry on with the load
                }
            }
        } catch (IOException | ClassNotFoundException exception) {
            GT_FML_LOGGER.error(GlobalEnergyNBTTag + " FAILED");
            GT_FML_LOGGER.error(exception);
        }
        try {
            if (!nbtTagCompound.hasKey(GlobalEnergyTeamNBTTag)) return;
            byte[] ba = nbtTagCompound.getByteArray(GlobalEnergyTeamNBTTag);
            InputStream byteArrayInputStream = new ByteArrayInputStream(ba);
            ObjectInputStream objectInputStream = new FilteredObjectInputStream(byteArrayInputStream, HashMap.class);
            Object data = objectInputStream.readObject();
            HashMap<String, String> oldTeams = (HashMap<String, String>) data;
            for (String member : oldTeams.keySet()) {
                String leader = oldTeams.get(member);
                try {
                    SpaceProjectManager.putInTeam(UUID.fromString(member), UUID.fromString(leader));
                } catch (RuntimeException ignored) {
                    // probably a malformed uuid. in any case, try carry on with the load
                }
            }
        } catch (IOException | ClassNotFoundException exception) {
            GT_FML_LOGGER.error("{} FAILED", GlobalEnergyTeamNBTTag);
            GT_FML_LOGGER.error(exception);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbtTagCompound) {
        if (deprecated) {
            nbtTagCompound.setBoolean(DEPRECATED, true);
            // stop saving data, not needed anymore after migration
            return;
        }
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            ObjectOutputStream objectOutputStream = new ObjectOutputStream(byteArrayOutputStream);
            objectOutputStream.writeObject(GlobalEnergy);
            objectOutputStream.flush();
            byte[] data = byteArrayOutputStream.toByteArray();
            nbtTagCompound.setByteArray(GlobalEnergyNBTTag, data);
            nbtTagCompound.setBoolean(DEPRECATED, true);
        } catch (IOException exception) {
            GT_FML_LOGGER.error("{} SAVE FAILED", GlobalEnergyNBTTag);
            GT_FML_LOGGER.error(exception);
        }
    }
}
