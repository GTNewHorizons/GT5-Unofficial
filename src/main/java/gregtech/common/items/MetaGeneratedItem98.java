package gregtech.common.items;

import static gregtech.api.util.GTRecipeBuilder.INGOTS;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import javax.annotation.Nullable;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.items.MetaGeneratedItem;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtil;
import gregtech.api.util.GTUtility;

/** This class holds cells for non-GT fluids. */
public class MetaGeneratedItem98 extends MetaGeneratedItem {

    public static MetaGeneratedItem98 INSTANCE;

    /**
     * Registered fluids.
     *
     * <p>
     * When adding a fluid, don't forget to make sure that GregTech loads after the mod that adds that fluid!
     *
     * <p>
     * In order to avoid breaking existing worlds, fluids must not have their IDs changed! The only safe modification
     * that can be made to this enum is adding new fluids, or removing existing fluids. When removing fluids, maybe
     * leave a comment mentioning the old ID, so that we don't re-use it for a new fluid.
     */
    public enum FluidCell {
        // Next unused ID: 40

        // GregTech
        DRILLING_FLUID(5, "liquid_drillingfluid", CellType.REGULAR),
        SQUID_INK(6, "squidink", CellType.SMALL),
        BLUE_VITRIOL(22, "solution.bluevitriol", CellType.REGULAR),
        NICKEL_SULFATE(23, "solution.nickelsulfate", CellType.REGULAR),
        GREEN_VITRIOL(24, "solution.greenvitriol", CellType.REGULAR),
        INDIUM_CONCENTRATE(25, "indiumconcentrate", CellType.REGULAR),
        LEAD_ZINC_SOLUTION(26, "leadzincsolution", CellType.REGULAR),

        // New Horizons Core Mod
        UNKNOWN_NUTRIENT_AGAR(7, "unknownnutrientagar", CellType.REGULAR),
        SEAWEED_BROTH(8, "seaweedbroth", CellType.REGULAR),
        GELATIN_MIXTURE(32, "gelatinmixture", CellType.REGULAR),
        MEAT_EXTRACT(33, "meatextract", CellType.REGULAR),
        SUPER_HEAVY_RADOX(28, "superheavyradox", CellType.REGULAR),
        HEAVY_RADOX(29, "heavyradox", CellType.REGULAR),
        CRACKED_RADOX(30, "crackedradox", CellType.REGULAR),
        LIGHT_RADOX(31, "lightradox", CellType.REGULAR),
        SUPER_LIGHT_RADOX(9, "superlightradox", CellType.REGULAR),
        RADOX_GAS(34, "radoxgas", CellType.REGULAR),
        SODIUM_POTASSIUM(18, "sodiumpotassium", CellType.REGULAR),
        ENRICHED_BACTERIAL_SLUDGE(19, "enrichedbacterialsludge", CellType.REGULAR),
        FERMENTED_BACTERIAL_SLUDGE(20, "fermentedbacterialsludge", CellType.REGULAR),
        POLLUTION(21, "pollution", CellType.REGULAR),
        XENOXENE(27, "xenoxene", CellType.REGULAR),
        DILUTED_XENOXENE(35, "dilutedxenoxene", CellType.REGULAR),
        RAW_RADOX(36, "rawradox", CellType.REGULAR),

        // BartWorks
        // Removed: ENZYME_SOLUTION (10)
        ESCHERICHIA_COLI_FLUID(11, "escherichiakolifluid", CellType.REGULAR),
        PENICILLIN(12, "penicillin", CellType.REGULAR),
        // Removed: FLUORESCENT_DNA (13)
        POLYMERASE(17, "polymerase", CellType.REGULAR),
        FULVIC_ACID(37, "fulvic acid", CellType.REGULAR),
        HEATED_FULVIC_ACID(38, "heated fulvic acid", CellType.REGULAR),
        KEROGEN(39, "kerogen", CellType.REGULAR),

        // Good Generator
        COMBUSTION_PROMOTER(14, "combustionpromotor", CellType.REGULAR),

        // Galacticraft
        BACTERIAL_SLUDGE(1, "bacterialsludge", CellType.REGULAR),

        // Railcraft
        STEAM(0, "steam", CellType.REGULAR),

        // Gendustry
        BACTERIA(15, "binnie.bacteria", CellType.REGULAR),
        MUTAGEN(2, "mutagen", CellType.REGULAR),
        LIQUID_DNA(16, "liquiddna", CellType.REGULAR),

        // Tinker's Construct
        LIQUID_ENDER(3, "ender", CellType.REGULAR),

        // Hardcore Ender Expansion
        ENDER_GOO(4, "endergoo", CellType.REGULAR),

        // BioLab module reagents
        DMT_MONONUCLEOTIDES(40, "dmtmononucleotides", CellType.REGULAR),
        MONONUCLEOTIDES(41, "mononucleotides", CellType.REGULAR),
        DNA_LIGASE(42, "dnaligase", CellType.REGULAR),
        RESTRICTION_ENDONUCLEASE(43, "restrictionendonuclease", CellType.REGULAR),
        BENZENESULFONIC_ACID(44, "benzenesulfonicacid", CellType.REGULAR),
        DNA_EXONUCLEASE(45, "dnaexonuclease", CellType.REGULAR),
        PENICILLIUM_LYSATE(46, "penicilliumlysate", CellType.REGULAR),
        ECOLI_PROTEIN_EXTRACT(47, "ecoliproteinextract", CellType.REGULAR);

        private final int mId;
        /** This is the Forge internal fluid name. */
        private final String mfluidName;

        private final CellType mType;

        @Nullable
        private ItemStack mStack;

        FluidCell(int aId, String aFluidName, CellType aType) {
            mId = aId;
            mfluidName = aFluidName;
            mType = aType;
        }

        public int getId() {
            return mId;
        }

        public String getFluidName() {
            return mfluidName;
        }

        public CellType getDisplayType() {
            return mType;
        }

        /**
         * Get a copy of this stack with stack size 1.
         * <p>
         * Always returns non-null stack even if the fluid referenced doesn't exist, so don't assume it's always valid.
         */
        public ItemStack get() {
            trySetStack();
            return GTUtility.copy(mStack);
        }

        /**
         * Get a copy of this cell WITHOUT copy.
         * <p>
         * Always returns non-null stack even if the fluid referenced doesn't exist, so don't assume it's always valid.
         * <p>
         * Use with caution.
         */
        public ItemStack getNoCopy() {
            trySetStack();
            return mStack;
        }

        /**
         * Get a copy of this cell with specified stack size.
         * <p>
         * Always returns non-null stack even if the fluid referenced doesn't exist, so don't assume it's always valid.
         */
        public ItemStack get(int aStackSize) {
            trySetStack();
            return GTUtility.copyAmount(aStackSize, mStack);
        }

        private void trySetStack() {
            if (mStack == null) {
                mStack = new ItemStack(MetaGeneratedItem98.INSTANCE, 1, mId);
            }
        }
    }

    /** Cell type specifies the cell capacity, appearance, and item name format. */
    private enum CellType {

        REGULAR(1_000, OrePrefixes.cell),
        SMALL(1 * INGOTS, OrePrefixes.cell),
        MOLTEN(1 * INGOTS, OrePrefixes.cellMolten),
        PLASMA(1_000, OrePrefixes.cellPlasma);

        private final int capacity;
        private final OrePrefixes prefix;

        CellType(int capacity, OrePrefixes prefix) {
            this.capacity = capacity;
            this.prefix = prefix;
        }
    }

    /** Struct class holding data that we need to properly handle a registered fluid cell item. */
    private static class RegisteredFluidData {

        private final short[] rgba;
        private final IIconContainer iconContainer;

        private RegisteredFluidData(short[] rgba, IIconContainer iconContainer) {
            this.rgba = rgba;
            this.iconContainer = iconContainer;
        }
    }

    /**
     * Map of ID to registered fluid data.
     *
     * <p>
     * Only contains IDs that were successfully registered.
     */
    private final Map<Integer, RegisteredFluidData> registeredFluidDataMap;

    private final EnumMap<CellType, IIconContainer> iconContainerMap;

    private MetaGeneratedItem98() {
        // For some reason, fluid cells will be rendered only if the metadata ID is less than the
        // offset. So we will specify maximum offset here.
        // See: GT_MetaGenerated_Item_Renderer.java
        super("metaitem.98", (short) 32766, (short) 0);

        registeredFluidDataMap = new HashMap<>();
        iconContainerMap = new EnumMap<>(CellType.class);
    }

    /**
     * Loading needs to happen after the fluids we need have been registered, which means during post-load. However,
     * cell icons seem to be deleted some time between load and post-load, so we must pre-cache them.
     */
    public static synchronized void preInit() {
        if (INSTANCE == null) INSTANCE = new MetaGeneratedItem98();

        // We'll just steal the icons from Water. They are all the same anyway (except _NULL is broken for cells).
        for (CellType cellType : CellType.values()) {
            IIconContainer iconContainer = Materials.Water.mIconSet.mTextures[cellType.prefix.getTextureIndex()];
            INSTANCE.iconContainerMap.put(cellType, iconContainer);
        }
    }

    public static synchronized void init() {
        INSTANCE.createAllItems();
        INSTANCE.registerOreDict();
    }

    private void createAllItems() {
        for (FluidCell tCell : FluidCell.values()) {
            tryToInitialize(tCell);
        }

        // We're not going to use these BitSets, so clear them to save memory.
        mEnabledItems.clear();
        mVisibleItems.clear();
    }

    private void tryToInitialize(FluidCell aCell) {
        final boolean isStackAlreadySet = aCell.mStack != null;

        int id = aCell.getId();
        String fluidName = aCell.getFluidName();
        CellType cellType = aCell.getDisplayType();

        // We'll check for ID uniqueness. Better to throw an exception than silently overwrite some
        // fluid cells with other fluids due to ID collision.
        if (registeredFluidDataMap.containsKey(id)) {
            throw new IllegalStateException("Got ID collision for ID: " + id);
        }

        aCell.trySetStack();

        Fluid fluid = FluidRegistry.getFluid(fluidName);
        if (fluid == null) {
            // The fluid is not guaranteed to exist.
            // These fluids are non-GT fluids, so the mod may not be present.
            if (isStackAlreadySet) {
                throw new RuntimeException(
                    "Cell item for fluid " + fluidName
                        + " has already been created, but the fluid doesn't exist during postload");
            } else {
                // fluid doesn't exist and this item has not been referenced
                return;
            }
        }

        FluidStack fluidStack = new FluidStack(fluid, cellType.capacity);

        ItemStack emptyCell = ItemList.Cell_Empty.get(1L);
        FluidContainerRegistry
            .registerFluidContainer(new FluidContainerRegistry.FluidContainerData(fluidStack, aCell.mStack, emptyCell));

        String prefixKey = cellType.prefix.getOreprefixKey();
        mNameLocalizationFunctions.put((short) id, stack -> getCellName(prefixKey, fluid, fluidStack));

        int color = fluid.getColor();
        short[] rgba = GTUtil.getRGBaArray(color);

        registeredFluidDataMap.put(id, new RegisteredFluidData(rgba, iconContainerMap.get(cellType)));
    }

    /** Builds a cell name from its oreprefix template the same way material items do, inflection included. */
    private static String getCellName(String prefixKey, Fluid fluid, FluidStack fluidStack) {
        String localizedName = fluid.getLocalizedName(fluidStack);
        String nameKey = fluid.getUnlocalizedName(fluidStack);
        // Some fluids override getLocalizedName or have no translatable key. For those, pass the localized name:
        // translateToLocal returns an unknown key unchanged, so the template receives the shown name.
        if (!StatCollector.canTranslate(nameKey) || !StatCollector.translateToLocal(nameKey)
            .equals(localizedName)) {
            nameKey = localizedName;
        }
        return OrePrefixes.getLocalizedNameForItemWithInflection(prefixKey, nameKey);
    }

    private void registerOreDict() {
        // The GregTech ore dictionary requires an entry in the Materials enum, and since the whole
        // point of this class is to add cell items for non-GregTech fluids, the vast majority of
        // cell items won't have an associated material. So only a rare few cell items will need to
        // be registered.

        // Register IC2 steam cell and Railcraft steam cell as synonyms.
        // There is no steam material, so we'll use Water.cellMolten instead.
        GTOreDictUnificator.add(OrePrefixes.cellMolten, Materials.Water, GTModHandler.getIC2Item("steamCell", 1L));
        GTOreDictUnificator.add(OrePrefixes.cellMolten, Materials.Water, FluidCell.STEAM.getNoCopy());
    }

    @Override
    public short[] getRGBa(ItemStack aStack) {
        RegisteredFluidData fluidData = registeredFluidDataMap.get(aStack.getItemDamage());
        if (fluidData == null) {
            return Materials._NULL.mRGBa;
        }

        return fluidData.rgba;
    }

    @Override
    public ItemStack getContainerItem(ItemStack aStack) {
        return ItemList.Cell_Empty.get(1L);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item aItem, CreativeTabs aCreativeTab, List<ItemStack> aList) {
        Arrays.stream(FluidCell.values())
            .filter(fluid -> FluidRegistry.getFluid(fluid.getFluidName()) != null)
            .map(FluidCell::get)
            .filter(Objects::nonNull)
            .forEach(aList::add);
    }

    @Override
    public final IIcon getIconFromDamage(int aMetaData) {
        IIconContainer iconContainer = getIconContainer(aMetaData);
        if (iconContainer != null) {
            return iconContainer.getIcon();
        }
        return null;
    }

    @Override
    public IIconContainer getIconContainer(int aMetaData) {
        RegisteredFluidData fluidData = registeredFluidDataMap.get(aMetaData);
        if (fluidData == null) {
            return null;
        }
        return fluidData.iconContainer;
    }

    @Override
    public int getItemStackLimit(ItemStack aStack) {
        return 64;
    }
}
