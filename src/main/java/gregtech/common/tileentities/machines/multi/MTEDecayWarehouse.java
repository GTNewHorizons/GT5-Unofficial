package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static gregtech.api.casing.Casings.RadiationProofMachineCasing;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.util.GTUtility.areStacksEqual;
import static gregtech.api.util.tooltip.TooltipHelper.anyCasingText;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.oredict.OreDictionary;

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentItemName;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.gtnhlib.util.data.BlockMeta;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizons.modularui.api.math.Alignment;
import com.gtnewhorizons.modularui.common.widget.DynamicPositionedColumn;
import com.gtnewhorizons.modularui.common.widget.FakeSyncWidget;
import com.gtnewhorizons.modularui.common.widget.SlotWidget;
import com.gtnewhorizons.modularui.common.widget.TextWidget;

import gregtech.api.casing.Casings;
import gregtech.api.casing.ICasing;
import gregtech.api.casing.ICasingGroup;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.enums.VoidingMode;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.items.MetaGeneratedTool;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.structure.IStructureInstance;
import gregtech.api.structure.IStructureProvider;
import gregtech.api.structure.ISuperChestAcceptor;
import gregtech.api.structure.StructureWrapper;
import gregtech.api.structure.StructureWrapperInstanceInfo;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTStructureUtility;
import gregtech.api.util.GTUtility;
import gregtech.api.util.ItemEjectionHelper;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.tileentities.storage.MTEDigitalChestBase;

@IMetaTileEntity.SkipGenerateDescription
public class MTEDecayWarehouse extends MTEExtendedPowerMultiBlockBase<MTEDecayWarehouse> implements
    ISurvivalConstructable, IStructureProvider<MTEDecayWarehouse>, ISuperChestAcceptor, ICasingTextureProvider {

    private static final int MODE_NORMAL = 0, MODE_EXPORT = 1;
    public static final double EPSILON = 0.00001;
    public static final long EU_PER_IO = 512L;
    public static final int CAPACITY_DIVISOR = 400;

    protected final StructureWrapper<MTEDecayWarehouse> structure;
    protected final StructureWrapperInstanceInfo<MTEDecayWarehouse> structureInstanceInfo;

    private ItemStack isotope, product;
    private double storedIsotope, storedProduct, decayRate;
    private GTRecipe currentRecipe;

    private final ArrayList<ItemStack> pendingInputs = new ArrayList<>();

    private MTEDigitalChestBase superChest;

    public MTEDecayWarehouse(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);

        structure = new StructureWrapper<>(this);
        structureInstanceInfo = null;

        structure.loadStructure();
    }

    protected MTEDecayWarehouse(MTEDecayWarehouse prototype) {
        super(prototype.mName);

        structure = prototype.structure;
        structureInstanceInfo = new StructureWrapperInstanceInfo<>(structure);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity igte) {
        return new MTEDecayWarehouse(this);
    }

    @Override
    public String[][] getDefinition() {
        // spotless:off
        return new String[][]{{
            "BBBBB",
            "BB~BB",
            "BBBBB"
        },{
            "BCCCB",
            "BCCCB",
            "BBBBB"
        },{
            "BCCCB",
            "BCACB",
            "BBBBB"
        },{
            "BCCCB",
            "BCCCB",
            "BBBBB"
        },{
            "BBBBB",
            "BBBBB",
            "BBBBB"
        }};
        // spotless:on
    }

    @Override
    public IStructureDefinition<MTEDecayWarehouse> compile(String[][] def) {
        structure.addCasing('A', Casings.SuperChest)
            .withChannel(GTStructureChannels.SUPER_CHEST);
        structure.addCasing('B', RadiationProofMachineCasing)
            .withHatches(1, 8, Arrays.asList(Maintenance, Energy, InputBus, OutputBus));
        structure.addCasing('C', ICasing.ofBlock(new BlockMeta(Blocks.water, 0)))
            .wrapElement(GTStructureUtility::noSurvivalAutoplace);

        return structure.buildStructure(def);
    }

    @Override
    public boolean onSuperChestAdded(ICasingGroup group, MTEDigitalChestBase chest, int tier) {
        superChest = chest;

        return true;
    }

    @Override
    public IStructureInstance<MTEDecayWarehouse> getStructureInstance() {
        return structureInstanceInfo;
    }

    @Override
    public IStructureDefinition<MTEDecayWarehouse> getStructureDefinition() {
        return structure.structureDefinition;
    }

    @Override
    public void clearHatches() {
        super.clearHatches();

        structureInstanceInfo.clearHatches();
        superChest = null;
    }

    @Override
    public void construct(ItemStack trigger, boolean hintsOnly) {
        structure.construct(this, trigger, hintsOnly);
    }

    @Override
    public int survivalConstruct(ItemStack trigger, int elementBudget, ISurvivalBuildEnvironment env) {
        int built = structure.survivalConstruct(this, trigger, elementBudget, env);

        if (built == -1) {
            GTUtility.sendChatTrans(env.getActor(), "GT5U.chat.auto_place.done.water");
        }

        return built;
    }

    @Override
    public void checkMachine(IGregTechTileEntity iGregTechTileEntity, ItemStack itemStack,
        List<StructureError> errors) {
        if (!structure.checkStructure(this, errors)) return;
        structureInstanceInfo.validate(errors);
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasInputBus(errors);
        checkHasOutputBus(errors);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.decay_warehouse"))
            .addMarkdown(
                new ResourceLocation("gregtech", "decay-warehouse"),
                ImmutableMap.<String, Object>builder()
                    .put("capacity_divisor", formatNumber(CAPACITY_DIVISOR))
                    .put("eu_per_io", formatNumber(EU_PER_IO))
                    .build())
            .beginStructureBlock(5, 3, 5, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_2nd_layer"))
            .addCasing("48-52", Casings.RadiationProofMachineCasing.getLocalizedName(), false)
            .addCasing("17", StatCollector.translateToLocal("tile.water.name"), false)
            .addCasing("1", StatCollector.translateToLocal("GT5U.MBTT.SuperChest"), true)
            .addEnergyHatch("1+", anyCasingText(), 1)
            .addMaintenanceHatch("1", anyCasingText(), 1)
            .addInputBus("1+", anyCasingText(), 1)
            .addOutputBus("1+", anyCasingText(), 1)
            .addStructureInfo("")
            .addStructureFooter(StatCollector.translateToLocal("gt.mbtt.structure.decay_water_place_manually"))
            .addStructureFooter(StatCollector.translateToLocal("gt.mbtt.structure.decay_no_isotopes_in_chest"))
            .addSubChannel(GTStructureChannels.SUPER_CHEST)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public boolean isCorrectMachinePart(ItemStack itemStack) {
        return true;
    }

    @Override
    public int getMaxEfficiency(ItemStack itemStack) {
        return 10_000;
    }

    @Override
    public int getDamageToComponent(ItemStack itemStack) {
        return 0;
    }

    @Override
    public boolean explodesOnComponentBreak(ItemStack itemStack) {
        return false;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            Textures.BlockIcons.DECAY_WAREHOUSE_BACKGROUND,
            Textures.BlockIcons.VOID,
            Textures.BlockIcons.DECAY_WAREHOUSE_BACKGROUND,
            Textures.BlockIcons.DECAY_WAREHOUSE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return RadiationProofMachineCasing.getCasingTexture();
    }

    @Override
    public boolean supportsMachineModeSwitch() {
        return true;
    }

    @Override
    public String getMachineModeKey() {
        return machineMode == MODE_NORMAL ? "GT5U.DECAY_WAREHOUSE.mode.normal" : "GT5U.DECAY_WAREHOUSE.mode.exporting";
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.isotopeDecay;
    }

    @Override
    public VoidingMode getDefaultVoidingMode() {
        return VoidingMode.VOID_NONE;
    }

    @Override
    public VoidingMode getVoidingMode() {
        return VoidingMode.VOID_NONE;
    }

    @Override
    public void setVoidingMode(VoidingMode mode) {

    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);

        if (!aBaseMetaTileEntity.isServerSide()) return;

        if (!mMachine) {
            decayRate = 0;
            return;
        }

        if (mStartUpCheck > 0) return;
        if (aTick % 20 != 0) return;

        decayRate = 0;

        if (machineMode == MODE_NORMAL && currentRecipe != null) {
            double halfLife = currentRecipe.getMetadataOrDefault(GTRecipeConstants.HALF_LIFE, 0d);

            double ratio = Math.exp(-Math.log(2) / halfLife);

            double consumed = storedIsotope * (1d - ratio);
            decayRate = consumed;

            storedIsotope -= consumed;
            storedProduct += consumed;
        }

        if (machineMode == MODE_EXPORT) {
            if (storedIsotope < EPSILON) {
                isotope = null;
                storedIsotope = 0;
            }

            if (storedProduct < EPSILON) {
                product = null;
                storedProduct = 0;
            }
        }
    }

    @Override
    protected void outputAfterRecipe() {
        for (ItemStack pendingInput : pendingInputs) {
            if (GTUtility.areStacksEqual(isotope, pendingInput, true)) {
                storedIsotope += pendingInput.stackSize;
            }
        }

        pendingInputs.clear();
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity base, EntityPlayer player, ForgeDirection side, float aX, float aY,
        float aZ) {
        ItemStack tCurrentItem = player.inventory.getCurrentItem();
        if (tCurrentItem != null && tCurrentItem.getItem() instanceof MetaGeneratedTool) {
            int[] aOreID = OreDictionary.getOreIDs(tCurrentItem);
            for (int id : aOreID) {
                if (OreDictionary.getOreName(id)
                    .equals("craftingToolPlunger")) {
                    if (base.isServerSide()) {
                        isotope = null;
                        storedIsotope = 0;
                        product = null;
                        storedProduct = 0;
                        decayRate = 0;
                        currentRecipe = null;
                    }

                    GTUtility.sendSoundToPlayers(
                        player.worldObj,
                        SoundResource.GTCEU_OP_PLUNGER,
                        1.0F,
                        -1.0F,
                        base.getXCoord() + .5,
                        base.getYCoord() + .5,
                        base.getZCoord() + .5);

                    return true;
                }
            }
        }

        return super.onRightclick(base, player, side, aX, aY, aZ);
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        setMachineMode(nextMachineMode());
        GTUtility
            .sendChatTrans(aPlayer, "GT5U.MULTI_MACHINE_CHANGE", new ChatComponentTranslation(getMachineModeKey()));
    }

    private int getWarehouseCapacity() {
        return superChest == null ? 0 : (superChest.getItemCapacity() / CAPACITY_DIVISOR);
    }

    private int getAvailableCapacity() {
        return MathHelper.floor_double(getWarehouseCapacity() - storedIsotope - storedProduct);
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        long availableEUt = mEnergyHatches.size() > 1 ? getMaxInputPower() : getMaxInputVoltage();

        availableEUt = (long) (availableEUt * 0.95);

        int remainingIOQuota = GTUtility.safeInt(availableEUt / EU_PER_IO, 0);

        mMaxProgresstime = 20;
        mEfficiency = 10_000;
        lEUt = 0;

        List<ItemStack> outputs = new ArrayList<>();

        int productAmount = MathHelper.floor_double(storedProduct + EPSILON);

        ItemEjectionHelper ejectionHelper = new ItemEjectionHelper(getOutputBusses(), protectsExcessItem(), true);

        // eject any stored product dusts
        if (productAmount > 0 && remainingIOQuota > 0) {
            int toEject = Math.min(productAmount, remainingIOQuota);

            int ejected = ejectionHelper.ejectStack(GTUtility.copyAmountUnsafe(toEject, product));

            if (ejected > 0) {
                storedProduct -= ejected;
                remainingIOQuota -= ejected;
                lEUt -= EU_PER_IO * ejected;

                outputs.add(GTUtility.copyAmountUnsafe(ejected, product));
            }
        }

        // eject any isotope dusts if we're in export mode
        if (machineMode == MODE_EXPORT && remainingIOQuota > 0 && isotope != null) {
            int isotopeAmount = MathHelper.floor_double(storedIsotope + EPSILON);

            if (isotopeAmount > 0) {
                int toEject = Math.min(isotopeAmount, remainingIOQuota);

                int ejected = ejectionHelper.ejectStack(GTUtility.copyAmountUnsafe(toEject, isotope));

                if (ejected > 0) {
                    storedIsotope -= ejected;
                    remainingIOQuota -= ejected;
                    lEUt -= EU_PER_IO * ejected;

                    outputs.add(GTUtility.copyAmountUnsafe(ejected, isotope));
                }
            }
        }

        mOutputItems = outputs.toArray(new ItemStack[0]);

        if (machineMode == MODE_NORMAL && Math.min(getAvailableCapacity(), remainingIOQuota) > 0) {
            ArrayList<ItemStack> inputs = getStoredInputs();

            if (isotope == null) {
                for (ItemStack input : inputs) {
                    GTRecipe recipe = getRecipeMap().findRecipeQuery()
                        .caching(false)
                        .items(input)
                        .find();

                    if (recipe != null) {
                        if (product != null && !GTUtility.areStacksEqual(product, recipe.mOutputs[0])) continue;

                        currentRecipe = recipe;
                        isotope = recipe.mInputs[0].copy();
                        product = recipe.mOutputs[0].copy();
                        break;
                    }
                }
            }

            for (ItemStack input : inputs) {
                if (GTUtility.areStacksEqual(isotope, input, true)) {
                    ItemStack toConsume = input.copy();

                    toConsume.stackSize = Math
                        .min(toConsume.stackSize, Math.min(getAvailableCapacity(), remainingIOQuota));

                    if (depleteInput(toConsume)) {
                        pendingInputs.add(toConsume);
                        remainingIOQuota -= toConsume.stackSize;
                        lEUt -= EU_PER_IO * toConsume.stackSize;
                        if (remainingIOQuota <= 0) break;
                    }
                }
            }
        }

        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);

        if (isotope != null) {
            aNBT.setTag("isotope", isotope.writeToNBT(new NBTTagCompound()));
            aNBT.setDouble("storedIsotope", storedIsotope);
        }

        if (product != null) {
            aNBT.setTag("product", product.writeToNBT(new NBTTagCompound()));
            aNBT.setDouble("storedProduct", storedProduct);
        }

        aNBT.setTag("pendingInputs", GTUtility.saveItemList(pendingInputs));
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);

        isotope = ItemStack.loadItemStackFromNBT(aNBT.getCompoundTag("isotope"));
        product = ItemStack.loadItemStackFromNBT(aNBT.getCompoundTag("product"));

        storedIsotope = aNBT.getDouble("storedIsotope");
        storedProduct = aNBT.getDouble("storedProduct");

        pendingInputs.addAll(GTUtility.loadItemList(aNBT.getTagList("pendingInputs", Constants.NBT.TAG_COMPOUND)));

        GTRecipe recipe = getRecipeMap().findRecipeQuery()
            .caching(false)
            .items(isotope)
            .find();

        if (recipe != null && areStacksEqual(recipe.mOutputs[0], product)) {
            currentRecipe = recipe;
        }
    }

    @Override
    public boolean showRecipeTextInGUI() {
        return false;
    }

    private String getDecayRate() {
        StringBuilder sb = new StringBuilder();

        sb.append(" (");
        if (decayRate > 1) {
            sb.append(formatNumber(decayRate))
                .append("/s)");
        } else {
            sb.append(formatNumber(1d / decayRate))
                .append("s/ea)");
        }

        return sb.toString();
    }

    @Override
    protected void drawTexts(DynamicPositionedColumn screenElements, SlotWidget inventorySlot) {
        super.drawTexts(screenElements, inventorySlot);

        screenElements.widget(new FakeSyncWidget.DoubleSyncer(() -> storedIsotope, x -> storedIsotope = x));
        screenElements.widget(new FakeSyncWidget.DoubleSyncer(() -> storedProduct, x -> storedProduct = x));
        screenElements.widget(new FakeSyncWidget.DoubleSyncer(() -> decayRate, x -> decayRate = x));
        screenElements.widget(new FakeSyncWidget.ItemStackSyncer(() -> isotope, x -> isotope = x));
        screenElements.widget(new FakeSyncWidget.ItemStackSyncer(() -> product, x -> product = x));

        screenElements.widget(TextWidget.localised("GT5U.gui.text.contents"));

        screenElements.widget(
            TextWidget
                .dynamicString(
                    () -> StatCollector.translateToLocalFormatted(
                        "GT5U.gui.text.content-entry",
                        isotope == null ? "" : isotope.getDisplayName(),
                        formatNumber(storedIsotope)))
                .setTextAlignment(Alignment.CenterLeft)
                .setEnabled(w -> isotope != null)
                .setSize(179, 10));
        screenElements.widget(
            TextWidget
                .dynamicString(
                    () -> StatCollector.translateToLocalFormatted(
                        "GT5U.gui.text.content-entry",
                        product == null ? "" : product.getDisplayName(),
                        formatNumber(storedProduct)))
                .setTextAlignment(Alignment.CenterLeft)
                .setEnabled(w -> product != null)
                .setSize(179, 10));
        screenElements.widget(
            TextWidget
                .dynamicString(
                    () -> StatCollector
                        .translateToLocalFormatted("GT5U.gui.text.decay-rate", formatNumber(decayRate), getDecayRate()))
                .setTextAlignment(Alignment.CenterLeft)
                .setEnabled(w -> decayRate > 0)
                .setSize(179, 10));
        screenElements.widget(
            TextWidget.localised("GT5U.gui.text.nothing")
                .setTextAlignment(Alignment.CenterLeft)
                .setEnabled(w -> isotope == null && product == null)
                .setSize(170, 10));
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        super.getInfoData(info);

        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.decay_warehouse.isotope",
                (isotope == null ? new ChatComponentTranslation("GT5U.infodata.none")
                    : new ChatComponentItemName(isotope))
                        .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.decay_warehouse.product",
                (product == null ? new ChatComponentTranslation("GT5U.infodata.none")
                    : new ChatComponentItemName(product))
                        .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.decay_warehouse.isotope_amount",
                new ChatComponentNumber(storedIsotope)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.decay_warehouse.product_amount",
                new ChatComponentNumber(storedProduct)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.decay_warehouse.decay_rate",
                new ChatComponentNumber(decayRate).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.BLUE))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.decay_warehouse.capacity",
                new ChatComponentNumber(getWarehouseCapacity())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.BLUE))));
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return super.getGui().withMachineModeIcons(
            GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_PACKAGER,
            GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_UNPACKAGER);
    }
}
