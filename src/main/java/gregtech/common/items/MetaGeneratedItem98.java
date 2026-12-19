package gregtech.common.items;

import static gregtech.api.util.GTRecipeBuilder.INGOTS;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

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

import com.ruling_0.materiallib.api.MaterialLibAPI;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Mods;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.items.MetaGeneratedItem;
import gregtech.api.material.MaterialUtils;
import gregtech.api.util.GTUtil;
import gregtech.api.util.GTUtility;
import gregtech.api.util.OreDictUtils;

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
        SUPER_HEAVY_RADOX(28, () -> MaterialLibAPI.getFluid(Materials.RadoxSuperHeavy, FluidShapes.fluidLiquid),
            CellType.REGULAR),
        HEAVY_RADOX(29, () -> MaterialLibAPI.getFluid(Materials.RadoxHeavy, FluidShapes.fluidLiquid), CellType.REGULAR),
        CRACKED_RADOX(30, () -> MaterialLibAPI.getFluid(Materials.RadoxCracked, FluidShapes.fluidGas),
            CellType.REGULAR),
        LIGHT_RADOX(31, () -> MaterialLibAPI.getFluid(Materials.RadoxLight, FluidShapes.fluidGas), CellType.REGULAR),
        SUPER_LIGHT_RADOX(9, () -> MaterialLibAPI.getFluid(Materials.RadoxSuperLight, FluidShapes.fluidGas),
            CellType.REGULAR),
        RADOX_GAS(34, () -> MaterialLibAPI.getFluid(Materials.RadoxGas, FluidShapes.fluidGas), CellType.REGULAR),
        SODIUM_POTASSIUM(18, () -> MaterialLibAPI.getFluid(Materials.SodiumPotassium, FluidShapes.fluidLiquid),
            CellType.REGULAR),
        ENRICHED_BACTERIAL_SLUDGE(19,
            () -> MaterialLibAPI.getFluid(Materials.EnrichedBacterialSludge, FluidShapes.fluidLiquid),
            CellType.REGULAR),
        FERMENTED_BACTERIAL_SLUDGE(20,
            () -> MaterialLibAPI.getFluid(Materials.FermentedBacterialSludge, FluidShapes.fluidLiquid),
            CellType.REGULAR),
        POLLUTION(21, () -> MaterialLibAPI.getFluid(Materials.Pollution, FluidShapes.fluidLiquid), CellType.REGULAR),
        XENOXENE(27, () -> MaterialLibAPI.getFluid(Materials.Xenoxene, FluidShapes.fluidLiquid), CellType.REGULAR),
        DILUTED_XENOXENE(35, () -> MaterialLibAPI.getFluid(Materials.XenoxeneDiluted, FluidShapes.fluidLiquid),
            CellType.REGULAR),
        RAW_RADOX(36, () -> MaterialLibAPI.getFluid(Materials.RadoxRaw, FluidShapes.fluidLiquid), CellType.REGULAR),

        // BartWorks
        ENZYME_SOLUTION(10, "enzymessollution", CellType.REGULAR),
        ESCHERICHIA_COLI_FLUID(11, "escherichiakolifluid", CellType.REGULAR),
        PENICILLIN(12, "penicillin", CellType.REGULAR),
        FLUORESCENT_DNA(13, "fluorecentddna", CellType.REGULAR),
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
        ENDER_GOO(4, "endergoo", CellType.REGULAR),;

        private final int mId;
        /// The Forge internal fluid name, or null for a MaterialLib fluid.
        @Nullable
        private final String mfluidName;
        @Nullable
        private final Supplier<Fluid> mFluid;

        private final CellType mType;

        @Nullable
        private ItemStack mStack;

        FluidCell(int aId, String aFluidName, CellType aType) {
            mId = aId;
            mfluidName = aFluidName;
            mFluid = null;
            mType = aType;
        }

        FluidCell(int aId, Supplier<Fluid> aFluid, CellType aType) {
            mId = aId;
            mfluidName = null;
            mFluid = aFluid;
            mType = aType;
        }

        public int getId() {
            return mId;
        }

        /// The cell's fluid, or null when its mod is not loaded.
        @Nullable
        public Fluid getFluid() {
            return mFluid != null ? mFluid.get() : FluidRegistry.getFluid(mfluidName);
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

    /// The fluid fill each cell draws under its container, tinted per fluid at render. One texture serves every
    /// [CellType].
    private static final String CELL_FILL = "materials/NONE/cell";

    /// The untinted container each [CellType] draws over its fill: the same two base textures
    /// [gregtech.api.enums.materials.CellShapes] gives the cell and plasma-cell shapes.
    private static final String CELL_BASE = "materials/cell_base";
    private static final String CELL_PLASMA_BASE = "materials/cell_plasma_base";

    /** Cell type specifies the cell capacity, appearance, and item name format. */
    private enum CellType {

        REGULAR(1_000, OrePrefixes.cell, CELL_BASE),
        SMALL(1 * INGOTS, OrePrefixes.cell, CELL_BASE),
        MOLTEN(1 * INGOTS, OrePrefixes.cellMolten, CELL_PLASMA_BASE),
        PLASMA(1_000, OrePrefixes.cellPlasma, CELL_PLASMA_BASE);

        private final int capacity;
        private final OrePrefixes prefix;
        private final String baseIcon;

        CellType(int capacity, OrePrefixes prefix, String baseIcon) {
            this.capacity = capacity;
            this.prefix = prefix;
            this.baseIcon = baseIcon;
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

        for (CellType cellType : CellType.values()) {
            INSTANCE.iconContainerMap
                .put(cellType, Textures.ItemIcons.custom(Mods.GregTech.resourceDomain, CELL_FILL, cellType.baseIcon));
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
        String fluidName = aCell.name();
        CellType cellType = aCell.getDisplayType();

        // We'll check for ID uniqueness. Better to throw an exception than silently overwrite some
        // fluid cells with other fluids due to ID collision.
        if (registeredFluidDataMap.containsKey(id)) {
            throw new IllegalStateException("Got ID collision for ID: " + id);
        }

        aCell.trySetStack();

        Fluid fluid = aCell.getFluid();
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
        return OrePrefixes.getLocalizedNameForItemWithInflectionForKey(prefixKey, nameKey);
    }

    private void registerOreDict() {
        // These cells hold non-GregTech fluids, which mostly have no GregTech material and get no oredict entry.
        // Steam has no material either, so its cell registers as Water's cellMolten.
        OreDictUtils.registerAndAssociate(OrePrefixes.cellMolten, Materials.Water, FluidCell.STEAM.getNoCopy());
    }

    @Override
    public short[] getRGBa(ItemStack aStack) {
        RegisteredFluidData fluidData = registeredFluidDataMap.get(aStack.getItemDamage());
        if (fluidData == null) {
            return MaterialUtils.rgba(Materials._NULL);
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
            .filter(fluid -> fluid.getFluid() != null)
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
