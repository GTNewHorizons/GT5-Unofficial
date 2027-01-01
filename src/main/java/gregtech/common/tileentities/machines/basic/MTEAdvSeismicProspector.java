package gregtech.common.tileentities.machines.basic;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_SEISMIC_PROSPECTOR;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_SEISMIC_PROSPECTOR_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_SEISMIC_PROSPECTOR_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.GlobalIcons.VOID;
import static gregtech.common.UndergroundOil.undergroundOilReadInformation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.StatCollector;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.item.ItemStackNBT;

import gregtech.GTLoggers;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.objects.ItemData;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTSplit;
import gregtech.api.util.GTUtility;
import gregtech.common.UndergroundOil;
import gregtech.common.ores.OreManager;
import ic2.core.Ic2Items;

@IMetaTileEntity.SkipGenerateDescription
@IMetaTileEntity.SkipGenerateName
public class MTEAdvSeismicProspector extends MTEBasicMachine {

    public static final String PROSPECTION_BASIC_DATA = "prospection";
    public static final String PROSPECTION_TIER = "prospection_tier";
    public static final String PROSPECTION_POSITION = "prospection_pos";
    public static final String PROSPECTION_RADIUS = "prospection_radius";
    public static final String PROSPECTION_ORES = "prospection_ores";
    public static final String PROSPECTION_OILS = "prospection_oils";
    public static final String PROSPECTION_OILS_PER_OPERATION = "prospection_oils_per_op";
    public static final String PROSPECTION_OILS_POSITION = "prospection_oils_pos";
    public static final String PROSPECTION_DIMENSION_ID = "prospection_dimension_id";
    public static final String PROSPECTION_BLOCK_X = "prospection_block_x";
    public static final String PROSPECTION_BLOCK_Y = "prospection_block_y";
    public static final String PROSPECTION_BLOCK_Z = "prospection_block_z";
    public static final String PROSPECTION_ORE_RADIUS = "prospection_ore_radius";

    private boolean ready = false;
    private final int radius;
    private final int step;
    private int cX;
    private int cZ;

    public MTEAdvSeismicProspector(int aID, String aName, String aNameRegional, int aTier, int aRadius, int aStep) {
        super(
            aID,
            aName,
            aNameRegional,
            aTier,
            1, // amperage
            "",
            1, // input slot count
            1, // output slot count
            TextureFactory.of(VOID),
            TextureFactory.of(VOID),
            TextureFactory.of(
                TextureFactory.of(OVERLAY_FRONT_SEISMIC_PROSPECTOR_ACTIVE),
                TextureFactory.builder()
                    .addIcon(OVERLAY_FRONT_SEISMIC_PROSPECTOR_ACTIVE_GLOW)
                    .glow()
                    .build()),
            TextureFactory.of(OVERLAY_FRONT_SEISMIC_PROSPECTOR),
            TextureFactory.of(VOID),
            TextureFactory.of(VOID),
            TextureFactory.of(VOID),
            TextureFactory.of(VOID));
        radius = aRadius;
        step = aStep;
    }

    protected MTEAdvSeismicProspector(String aName, int aTier, String[] aDescription, ITexture[][][] aTextures,
        int aRadius, int aStep) {
        super(aName, aTier, 1, aDescription, aTextures, 1, 1);
        radius = aRadius;
        step = aStep;
    }

    @Override
    public String getLocalName() {
        if (!hasOwnLocalName()) return super.getLocalName();
        return StatCollector.translateToLocalFormatted(
            "gt.blockmachines.basicmachine.seismicprospector.name",
            GTValues.getLocalizedLongVoltageName(mTier),
            GTValues.VN[mTier]);
    }

    @Override
    public String[] getDescription() {
        return GTSplit
            .splitLocalizedFormatted("gt.blockmachines.basicmachine.seismicprospector.tooltip", radius * 2, radius * 2);
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEAdvSeismicProspector(
            this.mName,
            this.mTier,
            this.mDescriptionArray,
            this.mTextures,
            this.radius,
            this.step);
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        if (aBaseMetaTileEntity.isServerSide()) {
            ItemStack aStack = aPlayer.getCurrentEquippedItem();

            if (!ready && (GTUtility.consumeItems(aPlayer, aStack, Item.getItemFromBlock(Blocks.tnt), 16)
                || GTUtility.consumeItems(aPlayer, aStack, Ic2Items.industrialTnt.getItem(), 8)
                || GTUtility.consumeItems(aPlayer, aStack, Materials.Glyceryl, 4)
                || GTUtility.consumeItems(aPlayer, aStack, ItemList.Block_Powderbarrel.getItem(), 2))) {

                this.ready = true;
                this.mMaxProgresstime = (aPlayer.capabilities.isCreativeMode ? 20 : 800);

            } else if (ready && mMaxProgresstime == 0
                && aStack != null
                && aStack.stackSize == 1
                && aStack.getItem() == ItemList.Tool_DataStick.getItem()) {
                    this.ready = false;

                    // prospecting ores
                    HashMap<String, Integer> tOres = new HashMap<>(36);

                    prospectOres(tOres);

                    // prospecting oils
                    ArrayList<String> tOils = new ArrayList<>();
                    prospectOils(tOils);

                    setAdvancedProspectionData(
                        mTier,
                        aStack,
                        this.getBaseMetaTileEntity()
                            .getXCoord(),
                        this.getBaseMetaTileEntity()
                            .getYCoord(),
                        this.getBaseMetaTileEntity()
                            .getZCoord(),
                        this.getBaseMetaTileEntity()
                            .getWorld().provider.dimensionId,
                        tOils,
                        GTUtility.sortByValueToList(tOres),
                        radius);
                }
        }

        return true;
    }

    private void prospectOils(ArrayList<String> aOils) {

        int xChunk = (getBaseMetaTileEntity().getXCoord() >> 7) << 3; // oil field aligned chunk coords
        int zChunk = (getBaseMetaTileEntity().getZCoord() >> 7) << 3;

        LinkedHashMap<ChunkCoordIntPair, FluidStack> tFluids = new LinkedHashMap<>();
        int oilFieldCount = 0;

        try {
            final int oilfieldSize = 8;
            for (int z = -1; z <= 1; ++z) {
                for (int x = -1; x <= 1; ++x) {
                    ChunkCoordIntPair cInts = new ChunkCoordIntPair(x, z);
                    int min = Integer.MAX_VALUE;
                    int max = Integer.MIN_VALUE;

                    for (int i = 0; i < oilfieldSize; i++) {
                        for (int j = 0; j < oilfieldSize; j++) {
                            Chunk tChunk = getBaseMetaTileEntity().getWorld()
                                .getChunkFromChunkCoords(xChunk + i + x * oilfieldSize, zChunk + j + z * oilfieldSize);
                            FluidStack tFluid = undergroundOilReadInformation(tChunk);
                            if (tFluid != null) {
                                if (tFluid.amount > max) max = tFluid.amount;
                                if (tFluid.amount < min) min = tFluid.amount;
                                if (!tFluids.containsKey(cInts)) {
                                    tFluids.put(cInts, tFluid);
                                }
                            }
                        }
                    }

                    aOils.add(
                        ++oilFieldCount + ","
                            + UndergroundOil.toAmountPerOperation(min)
                            + "-"
                            + UndergroundOil.toAmountPerOperation(max)
                            + ","
                            + tFluids.get(cInts)
                                .getLocalizedName());
                }
            }
        } catch (Exception e) {
            GTLoggers.GT_FML_LOGGER.error("Caught exception while prospecting oils", e);
        }
    }

    private void prospectOres(Map<String, Integer> aOres) {
        int tLeftXBound = this.getBaseMetaTileEntity()
            .getXCoord() - radius;
        int tRightXBound = tLeftXBound + 2 * radius;

        int tLeftZBound = this.getBaseMetaTileEntity()
            .getZCoord() - radius;
        int tRightZBound = tLeftZBound + 2 * radius;

        for (int i = tLeftXBound; i <= tRightXBound; i += step) {
            if (Math.abs(i >> 4) % 3 != 1) continue;
            for (int k = tLeftZBound; k <= tRightZBound; k += step) {
                if (Math.abs(k >> 4) % 3 != 1) continue;

                cX = (i >> 4) << 4;
                cZ = (k >> 4) << 4;

                String separator = (cX + 8) + "," + (cZ + 8) + " --------";
                aOres.put(separator, 1);
                prospectHole(i, k, aOres);
            }
        }
    }

    private void prospectHole(int i, int k, Map<String, Integer> aOres) {
        String tFoundOre;
        for (int j = this.getBaseMetaTileEntity()
            .getYCoord(); j > 0; j--) {
            tFoundOre = checkForOre(i, j, k);
            if (tFoundOre != null) countOre(aOres, tFoundOre, cX, cZ);
        }
    }

    private String checkForOre(int x, int y, int z) {
        Block tBlock = this.getBaseMetaTileEntity()
            .getBlock(x, y, z);
        int tMetaID = getBaseMetaTileEntity().getWorld()
            .getBlockMetadata(x, y, z);

        if (OreManager.getMaterial(tBlock, tMetaID) instanceof Materials gtMat) {
            return gtMat.mDefaultLocalName;
        } else {
            ItemStack is = new ItemStack(tBlock, 1, tMetaID);
            ItemData association = GTOreDictUnificator.getAssociation(is);
            if ((association != null) && (association.mPrefix.toString()
                .startsWith("ore"))) return association.mMaterial.mMaterial.mDefaultLocalName;
            else if (GTUtility.isOre(tBlock, tMetaID)) return tBlock.getLocalizedName();
        }
        return null;
    }

    private static void countOre(Map<String, Integer> map, String ore, int cCX, int cCZ) {
        ore = (cCX + 8) + "," + (cCZ + 8) + " has " + ore;
        Integer oldCount = map.get(ore);
        oldCount = (oldCount == null) ? 0 : oldCount;
        map.put(ore, oldCount + 1);
    }

    private static void setAdvancedProspectionData(byte aTier, ItemStack aStack, int aX, short aY, int aZ, int aDim,
        ArrayList<String> aOils, ArrayList<String> aOres, int aRadius) {

        GTUtility.ItemNBT.setBookTitle(aStack, getRawProspectionDataName());

        final NBTTagCompound tNBT = ItemStackNBT.get(aStack);
        tNBT.setByte(PROSPECTION_TIER, aTier);
        tNBT.setString(PROSPECTION_POSITION, getProspectionBookTitle(aDim, aX, aY, aZ));
        tNBT.setInteger(PROSPECTION_DIMENSION_ID, aDim);
        tNBT.setInteger(PROSPECTION_BLOCK_X, aX);
        tNBT.setInteger(PROSPECTION_BLOCK_Y, aY);
        tNBT.setInteger(PROSPECTION_BLOCK_Z, aZ);
        tNBT.setInteger(PROSPECTION_ORE_RADIUS, aRadius);

        // ores
        Collections.sort(aOres);
        tNBT.setString(PROSPECTION_ORES, GTUtility.joinListToString(aOres));

        // oilsGT
        final ArrayList<String> tOilsTransformed = new ArrayList<>(aOils.size());
        for (String aStr : aOils) {
            String[] aStats = aStr.split(",");
            tOilsTransformed.add(aStats[0] + ": " + aStats[1] + " " + aStats[2]);
        }

        tNBT.setString(PROSPECTION_OILS, GTUtility.joinListToString(tOilsTransformed));
        // The book text is built here on the server, so it can not follow the reader's fluid unit setting. The
        // header just says per operation. Data written before has no flag and keeps the old unit in the lines.
        tNBT.setBoolean(PROSPECTION_OILS_PER_OPERATION, true);

        final String tOilsPosStr = getProspectionOilPosStr(aX, aZ);
        tNBT.setString(PROSPECTION_OILS_POSITION, tOilsPosStr);
        tNBT.setString(PROSPECTION_RADIUS, String.valueOf(aRadius));
    }

    private static @NotNull String getProspectionOilPosStr(int aX, int aZ) {
        String tOilsPosStr = "X: " + Math.floorDiv(aX, 16 * 8) * 16 * 8
            + " Z: "
            + Math.floorDiv(aZ, 16 * 8) * 16 * 8
            + "\n";
        int xOff = aX - Math.floorDiv(aX, 16 * 8) * 16 * 8;
        xOff = xOff / 16;
        int xOffRemain = 7 - xOff;

        int zOff = aZ - Math.floorDiv(aZ, 16 * 8) * 16 * 8;
        zOff = zOff / 16;
        int zOffRemain = 7 - zOff;

        for (; zOff > 0; zOff--) {
            tOilsPosStr = tOilsPosStr.concat("--------\n");
        }
        for (; xOff > 0; xOff--) {
            tOilsPosStr = tOilsPosStr.concat("-");
        }

        tOilsPosStr = tOilsPosStr.concat("P");

        for (; xOffRemain > 0; xOffRemain--) {
            tOilsPosStr = tOilsPosStr.concat("-");
        }
        tOilsPosStr = tOilsPosStr.concat("\n");
        for (; zOffRemain > 0; zOffRemain--) {
            tOilsPosStr = tOilsPosStr.concat("--------\n");
        }
        tOilsPosStr = tOilsPosStr.concat(
            "            X: " + (Math.floorDiv(aX, 16 * 8) + 1) * 16 * 8
                + " Z: "
                + (Math.floorDiv(aZ, 16 * 8) + 1) * 16 * 8); // +1 oilfied to find bottomright of [5]
        return tOilsPosStr;
    }

    public static void convertProspectionData(ItemStack aStack) {
        NBTTagCompound tNBT = ItemStackNBT.get(aStack);
        byte tTier = tNBT.getByte(PROSPECTION_TIER);

        if (tTier == 0) { // basic prospection data
            String tData = tNBT.getString(PROSPECTION_BASIC_DATA);
            String[] tDataArray = tData.split(",");
            if (tDataArray.length > 6) {
                tNBT.setString(
                    "author",
                    getProspectionBookTitle(tDataArray[3], tDataArray[0], tDataArray[1], tDataArray[2]));
                NBTTagList tNBTList = new NBTTagList();
                StringBuilder tOres = new StringBuilder(" Prospected Ores: ");
                for (int i = 6; tDataArray.length > i; i++) {
                    tOres.append(tDataArray[i])
                        .append(" ");
                }
                tNBTList.appendTag(
                    new NBTTagString(
                        "Tier " + tTier
                            + " Prospecting Data From: X"
                            + tDataArray[0]
                            + " Z:"
                            + tDataArray[2]
                            + " Dim:"
                            + tDataArray[3]
                            + " Produces "
                            + tDataArray[4]
                            + "L "
                            + tDataArray[5]
                            + " "
                            + tOres));
                tNBT.setTag("pages", tNBTList);
            }
        } else { // advanced prospection data
            String tPos = tNBT.getString(PROSPECTION_POSITION);
            String tRadius = tNBT.getString(PROSPECTION_RADIUS);

            String tOresStr = tNBT.getString(PROSPECTION_ORES);
            String tOilsStr = tNBT.getString(PROSPECTION_OILS);
            String tOilsPosStr = tNBT.getString(PROSPECTION_OILS_POSITION);

            String[] tOres = tOresStr.isEmpty() ? null : tOresStr.split("\\|");
            String[] tOils = tOilsStr.isEmpty() ? null : tOilsStr.split("\\|");

            NBTTagList tNBTList = new NBTTagList();

            String tPageText = getProspectionFrontPage(tPos, tOils == null ? "0" : formatNumber(tOils.length), tRadius);
            tNBTList.appendTag(new NBTTagString(tPageText));

            if (tOres != null) fillBookWithList(tNBTList, "Ores Found %s\n\n", "\n", 7, tOres);

            String tOilsHeader = tNBT.getBoolean(PROSPECTION_OILS_PER_OPERATION) ? "Oils (per Op)%s\n\n" : "Oils%s\n\n";
            if (tOils != null) fillBookWithList(tNBTList, tOilsHeader, "\n", 9, tOils);

            tNBTList.appendTag(new NBTTagString(getProspectionGridPage()));
            tNBTList.appendTag(new NBTTagString(getProspectionOilLocationPage(tOilsPosStr)));

            tNBT.setString("author", tPos);
            tNBT.setTag("pages", tNBTList);
        }
    }

    private static String getProspectionFrontPage(String aPos, String aFieldCount, String aRadius) {
        return String.format("""
            Prospector report
            %s

            Oils: %s

            Ores within %s blocks

            Location is center of orevein
            Check NEI to confirm orevein type""", aPos, aFieldCount, aRadius);
    }

    private static String getProspectionOilLocationPage(String aOilsPos) {
        return "Corners of [5] are \n" + aOilsPos + "\n" + "P - Prospector in 8x8 field";
    }

    private static String getProspectionGridPage() {
        return """
            Oil notes

            Prospects from NW to SE 576 chunks(9 8x8 oilfields)
             around and gives min-max amount

            [1][2][3]
            [4][5][6]
            [7][8][9]

            [5] - Prospector in this 8x8 area""";
    }

    public static String getRawProspectionDataName() {
        // should probably stat collector this, but stuff already relies on this being unlocalized sooo
        // don't break what ain't broke
        return "Raw Prospection Data";
    }

    private static String getProspectionBookTitle(int aDim, int aX, int aY, int aZ) {
        return getProspectionBookTitle(formatNumber(aDim), formatNumber(aX), formatNumber(aY), formatNumber(aZ));
    }

    private static String getProspectionBookTitle(String aDim, String aX, String aY, String aZ) {
        return "Dim: " + aDim + "\nX: " + aX + " Y: " + aY + " Z: " + aZ;
    }

    private static void fillBookWithList(NBTTagList aBook, String aPageHeader, String aListDelimiter, int aItemsPerPage,
        String[] list) {
        String aPageFormatter = " %d/%d";
        int tTotalPages = list.length / aItemsPerPage + (list.length % aItemsPerPage > 0 ? 1 : 0);
        int tPage = 0;
        StringBuilder tPageText;
        do {
            tPageText = new StringBuilder();
            for (int i = tPage * aItemsPerPage; i < (tPage + 1) * aItemsPerPage && i < list.length; i += 1)
                tPageText.append((tPageText.isEmpty()) ? "" : aListDelimiter)
                    .append(list[i]);

            if (!tPageText.isEmpty()) {
                String tPageCounter = tTotalPages > 1 ? String.format(aPageFormatter, tPage + 1, tTotalPages) : "";
                NBTTagString tPageTag = new NBTTagString(String.format(aPageHeader, tPageCounter) + tPageText);
                aBook.appendTag(tPageTag);
            }

            ++tPage;
        } while (!tPageText.isEmpty());
    }
}
