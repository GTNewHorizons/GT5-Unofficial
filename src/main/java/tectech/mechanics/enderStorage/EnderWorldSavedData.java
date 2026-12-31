package tectech.mechanics.enderStorage;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectStreamClass;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.storage.MapStorage;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fluids.IFluidHandler;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import gregtech.api.util.FilteredObjectInputStream;
import tectech.Reference;
import tectech.TecTech;

public class EnderWorldSavedData extends WorldSavedData {

    private static EnderWorldSavedData INSTANCE;

    private static final String DATA_NAME = Reference.MODID + "_EnderWorldSavedData";
    private static final String ENDER_LIQUID_TAG_LINK = DATA_NAME + "_EnderLiquidTagLink";
    private static final String ENDER_LIQUID_TANK_LINK = DATA_NAME + "_EnderLiquidTankLink";
    private static final String ENDER_LIQUID_TAG_VERSION = DATA_NAME + "_Version";

    private Map<EnderLinkTag, EnderFluidContainer> enderLiquidTagLink = new HashMap<>();
    /**
     * Channels of covers saved before the channel moved into the cover itself. Entries are handed over to their cover
     * on its first tick and dropped; the rest is kept so that covers in unloaded chunks can still claim theirs later.
     */
    private Map<EnderLinkTank, EnderLinkTag> enderLiquidTankLink = new HashMap<>();

    public EnderWorldSavedData() {
        super(DATA_NAME);
    }

    public EnderWorldSavedData(String s) {
        super(s);
    }

    @SuppressWarnings("unchecked")
    @Override
    public void readFromNBT(NBTTagCompound nbtTagCompound) {
        int version = nbtTagCompound.getInteger(ENDER_LIQUID_TAG_VERSION);

        switch (version) {
            case 0: {
                try {
                    byte[] bytes = nbtTagCompound.getByteArray(ENDER_LIQUID_TAG_LINK);

                    try (InputStream is = new ByteArrayInputStream(bytes);
                        ObjectInputStream objectStream = new MigratingObjectInputStream(is)) {
                        enderLiquidTagLink = (Map<EnderLinkTag, EnderFluidContainer>) objectStream.readObject();
                    }
                } catch (IOException | ClassNotFoundException e) {
                    TecTech.LOGGER.error("ENDER_LIQUID_TAG_LINK LOAD FAILED");
                    TecTech.LOGGER.error(e);
                }

                try {
                    byte[] bytes = nbtTagCompound.getByteArray(ENDER_LIQUID_TANK_LINK);
                    try (InputStream is = new ByteArrayInputStream(bytes);
                        ObjectInputStream objectStream = new MigratingObjectInputStream(is)) {
                        enderLiquidTankLink = (Map<EnderLinkTank, EnderLinkTag>) objectStream.readObject();
                    }
                } catch (IOException | ClassNotFoundException e) {
                    TecTech.LOGGER.error("ENDER_LIQUID_TANK_LINK LOAD FAILED");
                    TecTech.LOGGER.error(e);
                }
                break;
            }
            case 1: {
                List<NBTTagCompound> tags = (List<NBTTagCompound>) (List<?>) ((NBTTagList) nbtTagCompound
                    .getTag(ENDER_LIQUID_TAG_LINK)).tagList;

                enderLiquidTagLink = new HashMap<>();

                for (NBTTagCompound tagLink : tags) {
                    EnderLinkTag tag = EnderLinkTag.load((NBTTagCompound) tagLink.getTag("k"));
                    EnderFluidContainer container = EnderFluidContainer.load((NBTTagCompound) tagLink.getTag("v"));
                    enderLiquidTagLink.put(tag, container);
                }

                List<NBTTagCompound> tanks = (List<NBTTagCompound>) (List<?>) ((NBTTagList) nbtTagCompound
                    .getTag(ENDER_LIQUID_TANK_LINK)).tagList;

                enderLiquidTankLink = new HashMap<>();

                for (NBTTagCompound tankLink : tanks) {
                    EnderLinkTank tank = EnderLinkTank.load((NBTTagCompound) tankLink.getTag("k"));
                    EnderLinkTag tag = EnderLinkTag.load((NBTTagCompound) tankLink.getTag("v"));
                    enderLiquidTankLink.put(tank, tag);
                }

                break;
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbtTagCompound) {
        nbtTagCompound.setInteger(ENDER_LIQUID_TAG_VERSION, 1);

        HashSet<EnderLinkTag> usedTags = new HashSet<>();

        NBTTagList tanks = new NBTTagList();

        enderLiquidTankLink.forEach((tank, tag) -> {
            if (tank.shouldSave()) {
                usedTags.add(tag);
                NBTTagCompound entry = new NBTTagCompound();
                entry.setTag("k", tank.save());
                entry.setTag("v", tag.save());
                tanks.appendTag(entry);
            }
        });

        nbtTagCompound.setTag(ENDER_LIQUID_TANK_LINK, tanks);
        NBTTagList tags = new NBTTagList();

        enderLiquidTagLink.forEach((tag, container) -> {
            // channels are owned by the covers now, so a channel is kept as long as it holds something
            if (usedTags.contains(tag) || !container.isEmpty()) {
                NBTTagCompound entry = new NBTTagCompound();
                entry.setTag("k", tag.save());
                entry.setTag("v", container.save());
                tags.appendTag(entry);
            }
        });

        nbtTagCompound.setTag(ENDER_LIQUID_TAG_LINK, tags);
    }

    private static void loadInstance() {
        if (INSTANCE == null) {
            MapStorage storage = DimensionManager.getWorld(0).mapStorage;
            INSTANCE = (EnderWorldSavedData) storage.loadData(EnderWorldSavedData.class, DATA_NAME);
            if (INSTANCE == null) {
                INSTANCE = new EnderWorldSavedData();
                storage.setData(DATA_NAME, INSTANCE);
            }
        }
        INSTANCE.markDirty();
    }

    private static Map<EnderLinkTag, EnderFluidContainer> getEnderLiquidLink() {
        loadInstance();
        return INSTANCE.enderLiquidTagLink;
    }

    private static Map<EnderLinkTank, EnderLinkTag> getEnderLiquidTankLink() {
        loadInstance();
        return INSTANCE.enderLiquidTankLink;
    }

    public static EnderFluidContainer getEnderFluidContainer(EnderLinkTag tag) {
        if (!getEnderLiquidLink().containsKey(tag)) {
            getEnderLiquidLink().put(tag, new EnderFluidContainer());
        }
        return getEnderLiquidLink().get(tag);
    }

    /**
     * Returns the channel that was bound to this tank's position before channels moved into the cover, and forgets it.
     *
     * @return The channel, or null if there is none left for this position.
     */
    public static EnderLinkTag takeLegacyLink(IFluidHandler handler) {
        Map<EnderLinkTank, EnderLinkTag> links = getEnderLiquidTankLink();

        if (links.isEmpty()) return null;

        EnderLinkTag tag = links.remove(new EnderLinkTank(handler));

        return tag == null || Objects.equals(tag.getFrequency(), "") ? null : tag;
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.world.provider.dimensionId == 0) {
            INSTANCE = null;
        }
    }

    private static class MigratingObjectInputStream extends FilteredObjectInputStream {

        public MigratingObjectInputStream(InputStream in) throws IOException {
            super(in, HashMap.class, UUID.class, EnderLinkTag.class, EnderLinkTank.class, EnderFluidContainer.class);
        }

        @Override
        protected ObjectStreamClass readClassDescriptor() throws IOException, ClassNotFoundException {
            ObjectStreamClass resultClassDescriptor = super.readClassDescriptor();

            String className = resultClassDescriptor.getName();

            if (className.startsWith("com.github.technus.")) {
                className = className.replace("com.github.technus.", "");
                checkAllowed(className);
                resultClassDescriptor = ObjectStreamClass.lookup(Class.forName(className));
            }

            return resultClassDescriptor;
        }
    }
}
