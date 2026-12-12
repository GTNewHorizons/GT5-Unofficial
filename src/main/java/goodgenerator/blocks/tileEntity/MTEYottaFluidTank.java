package goodgenerator.blocks.tileEntity;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.getFluidUnit;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.*;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.metatileentity.BaseTileEntity.TOOLTIP_DELAY;
import static gregtech.api.util.GTStructureUtility.*;
import static java.lang.String.valueOf;
import static net.minecraft.util.StatCollector.translateToLocal;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;

import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentFluidName;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.gtnewhorizons.modularui.api.NumberFormatMUI;
import com.gtnewhorizons.modularui.api.drawable.IDrawable;
import com.gtnewhorizons.modularui.api.drawable.UITexture;
import com.gtnewhorizons.modularui.api.math.Alignment;
import com.gtnewhorizons.modularui.common.widget.ButtonWidget;
import com.gtnewhorizons.modularui.common.widget.DynamicPositionedColumn;
import com.gtnewhorizons.modularui.common.widget.FakeSyncWidget;
import com.gtnewhorizons.modularui.common.widget.SlotWidget;
import com.gtnewhorizons.modularui.common.widget.TextWidget;

import goodgenerator.blocks.tileEntity.GTMetaTileEntity.MTEYOTTAHatch;
import goodgenerator.client.GUI.GGUITextures;
import goodgenerator.loader.Loaders;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Mods;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTUtility;
import gregtech.api.util.LongRunningAverage;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.misc.GTStructureChannels;
import tectech.TecTech;
import tectech.thing.gui.TecTechUITextures;
import tectech.thing.metaTileEntity.multi.base.INameFunction;
import tectech.thing.metaTileEntity.multi.base.IStatusFunction;
import tectech.thing.metaTileEntity.multi.base.LedStatus;
import tectech.thing.metaTileEntity.multi.base.Parameters;
import tectech.thing.metaTileEntity.multi.base.TTMultiblockBase;

@IMetaTileEntity.SkipGenerateDescription
public class MTEYottaFluidTank extends TTMultiblockBase implements ISurvivalConstructable, ICasingTextureProvider {

    private static final IIconContainer textureFontOn = Textures.BlockIcons
        .custom(Mods.GregTech.resourceDomain, "iconsets/OVERLAY_QTANK");
    private static final IIconContainer textureFontOn_Glow = Textures.BlockIcons
        .customOptional(Mods.GregTech.resourceDomain, "iconsets/OVERLAY_QTANK_GLOW");
    private static final IIconContainer textureFontOff = Textures.BlockIcons
        .custom(Mods.GregTech.resourceDomain, "iconsets/OVERLAY_QCHEST");
    private static final IIconContainer textureFontOff_Glow = Textures.BlockIcons
        .customOptional(Mods.GregTech.resourceDomain, "iconsets/OVERLAY_QCHEST_GLOW");

    protected IStructureDefinition<MTEYottaFluidTank> multiDefinition = null;
    protected final ArrayList<MTEYOTTAHatch> mYottaHatch = new ArrayList<>();

    private static final BigInteger ONE_HUNDRED = BigInteger.valueOf(100);

    /** Tank capacity */
    public BigInteger mStorage = BigInteger.ZERO;
    /** Amount of fluid millibuckets currently in the tank */
    public BigInteger mStorageCurrent = BigInteger.ZERO;
    /**
     * Fluid type currently stored in the tank, can be null. Stack size is always 1, real amount is stored in
     * mStorageCurrent.
     */
    public FluidStack mFluid = null;
    /**
     * Fluid type currently the tank is currently locked to, can be null. Stack size is always 1, real amount is stored
     * in mStorageCurrent.
     */
    public FluidStack mLockedFluid = null;
    protected boolean isFluidLocked = false;
    protected int glassTier = -1;
    protected int maxCell;
    protected final String YOTTANK_BOTTOM = mName + "buttom";
    protected final String YOTTANK_MID = mName + "mid";
    protected final String YOTTANK_TOP = mName + "top";
    protected final NumberFormatMUI numberFormat = new NumberFormatMUI();
    private int workTickCounter = 0;

    public static final BigInteger MAX_INT_BIGINT = BigInteger.valueOf(Integer.MAX_VALUE);

    protected boolean voidExcessEnabled = false;

    private final LongRunningAverage fluidInputValues1m = new LongRunningAverage(60 * 20);
    private final LongRunningAverage fluidOutputValues1m = new LongRunningAverage(60 * 20);

    protected Parameters.Group.ParameterIn tickRateSettings;

    /** Name of the tick rate setting */
    private static final INameFunction<MTEYottaFluidTank> TICK_RATE_SETTING_NAME = (base,
        p) -> translateToLocal("gt.blockmachines.YottaFluidTank.cfgi.0");
    /** Status of the tick rate setting */
    private static final IStatusFunction<MTEYottaFluidTank> TICK_RATE_STATUS = (base, p) -> LedStatus
        .fromLimitsInclusiveOuterBoundary(p.get(), 1, 0, 100, 100);

    @Override
    protected void parametersInstantiation_EM() {
        tickRateSettings = parametrization.getGroup(9, true)
            .makeInParameter(1, 20, TICK_RATE_SETTING_NAME, TICK_RATE_STATUS);
    }

    public MTEYottaFluidTank(int id, String name, String nameRegional) {
        super(id, name, nameRegional);
    }

    public MTEYottaFluidTank(String name) {
        super(name);
    }

    public String getCap() {
        return mStorage.toString(10);
    }

    public String getStored() {
        return mStorageCurrent.toString(10);
    }

    public String getFluidName() {
        if (mFluid == null) return StatCollector.translateToLocal("scanner.info.YOTTank.empty");
        return mFluid.getLocalizedName();
    }

    public String getLockedFluidName() {
        if (!isFluidLocked) return StatCollector.translateToLocal("scanner.info.YOTTank.none");
        if (mLockedFluid == null) return StatCollector.translateToLocal("scanner.info.YOTTank.next");
        return mLockedFluid.getLocalizedName();
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        String tAmount = aNBT.getString("mStorage");
        String tAmountCurrent = aNBT.getString("mStorageCurrent");
        if (StringUtils.isEmpty(tAmount)) tAmount = "0";
        if (StringUtils.isEmpty(tAmountCurrent)) tAmountCurrent = "0";
        mStorage = new BigInteger(tAmount, 10);
        mStorageCurrent = new BigInteger(tAmountCurrent, 10);
        mFluid = FluidRegistry.getFluidStack(aNBT.getString("mFluidName"), 1);
        mLockedFluid = FluidRegistry.getFluidStack(aNBT.getString("mLockedFluidName"), 1);
        voidExcessEnabled = aNBT.getBoolean("voidExcessEnabled");
        isFluidLocked = aNBT.getBoolean("isFluidLocked");
        super.loadNBTData(aNBT);
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        aNBT.setString("mStorage", mStorage.toString(10));
        aNBT.setString("mStorageCurrent", mStorageCurrent.toString(10));
        aNBT.setString(
            "mFluidName",
            mFluid == null ? ""
                : mFluid.getFluid()
                    .getName());
        aNBT.setString(
            "mLockedFluidName",
            mLockedFluid == null ? ""
                : mLockedFluid.getFluid()
                    .getName());
        aNBT.setBoolean("voidExcessEnabled", voidExcessEnabled);
        aNBT.setBoolean("isFluidLocked", isFluidLocked);
        super.saveNBTData(aNBT);
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing_EM() {
        this.mEUt = 0;
        this.mMaxProgresstime = 20;
        return SimpleCheckRecipeResult.ofSuccess("");
    }

    public boolean getIsVoidExcessEnabled() {
        return voidExcessEnabled;
    }

    /**
     * Attempts to remove {@code amount} of fluid from the tank if possible, does not do partial removals.
     *
     * @param amount The millibucket amount of the fluid to remove
     * @return True if successfully removed amount, false if no fluid was removed.
     */
    public boolean reduceFluid(long amount) {
        final BigInteger bigAmount = BigInteger.valueOf(amount);
        if (mStorageCurrent.compareTo(bigAmount) < 0) {
            return false;
        } else {
            mStorageCurrent = mStorageCurrent.subtract(bigAmount);
            return true;
        }
    }

    /**
     * Attempts to put {@code amount} of fluid into the tank if possible, fails if there's not enough space for all of
     * it.
     *
     * @param amount The millibucket amount of the fluid to insert
     * @param doFill Whether to actually fill, or just simulate a fill
     * @return True if successfully added the given amount of fluid to the tank, false if failed.
     */
    public boolean addFluid(long amount, boolean doFill) {
        final BigInteger bigAmount = BigInteger.valueOf(amount);
        final BigInteger newTotal = mStorageCurrent.add(bigAmount);
        if (newTotal.compareTo(mStorage) > 0) {
            return false;
        } else {
            if (doFill) {
                mStorageCurrent = newTotal;
            }
            return true;
        }
    }

    // Avoid allocating a new array on every query
    private final FluidTankInfo[] tankInfoCache = new FluidTankInfo[1];

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection aSide) {
        int fluidSize = mStorageCurrent.compareTo(MAX_INT_BIGINT) >= 0 ? Integer.MAX_VALUE : mStorageCurrent.intValue();
        int tankCapacity = mStorage.compareTo(MAX_INT_BIGINT) >= 0 ? Integer.MAX_VALUE : mStorage.intValue();
        final boolean cacheNeedsRecreation;
        if (tankInfoCache[0] == null || tankInfoCache[0].capacity != tankCapacity) {
            cacheNeedsRecreation = true;
        } else if (tankInfoCache[0].fluid == null) {
            cacheNeedsRecreation = (mFluid != null);
        } else {
            cacheNeedsRecreation = !tankInfoCache[0].fluid.isFluidEqual(mFluid);
        }
        if (cacheNeedsRecreation) {
            final FluidStack storedFluid = GTUtility.copyAmount(fluidSize, mFluid);
            tankInfoCache[0] = new FluidTankInfo(storedFluid, tankCapacity);
        } else if (mFluid != null) {
            tankInfoCache[0].fluid.amount = fluidSize;
        }
        return tankInfoCache;
    }

    @Override
    public void clearHatches() {
        super.clearHatches();
        mYottaHatch.clear();
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        mStorage = BigInteger.ZERO;
        glassTier = -1;
        maxCell = 0;
        if (!checkPiece(YOTTANK_BOTTOM, 2, 0, 0, errors)) return;
        int cnt = 0;
        while (checkPiece(YOTTANK_MID, 2, cnt + 1, 0, errors)) {
            cnt++;
        }
        errors.clear();
        if (cnt > 15) {
            errors.add(StructureErrorRegistry.TOO_TALL);
            return;
        }
        if (cnt < 1) {
            errors.add(StructureErrorRegistry.TOO_SHORT_HEIGHT);
            return;
        }
        if (!checkPiece(YOTTANK_TOP, 2, cnt + 2, 0, errors)) return;

        if (this.mYottaHatch.isEmpty()) {
            checkHasInputHatch(errors);
            checkHasOutputHatch(errors);
        }

        // maxCell+1 = Tier of highest Cell. glassTier is the glass voltage tier
        if (maxCell + 3 > glassTier) {
            errors.add(StructureErrors.glassTierNotEnough(maxCell + 3));
        }
        if (!errors.isEmpty()) return;
        if (mStorage.compareTo(mStorageCurrent) < 0) mStorageCurrent = mStorage;
        if (mFluid == null) {
            mStorageCurrent = BigInteger.ZERO;
        }
    }

    @Override
    public IStructureDefinition<MTEYottaFluidTank> getStructure_EM() {
        if (multiDefinition == null) {
            multiDefinition = StructureDefinition.<MTEYottaFluidTank>builder()
                .addShape(
                    YOTTANK_BOTTOM,
                    transpose(
                        new String[][] { { "CC~CC", "CCCCC", "CCCCC", "CCCCC", "CCCCC" },
                            { "     ", " OOO ", " OOO ", " OOO ", "     " } }))
                .addShape(YOTTANK_MID, transpose(new String[][] { { "GGGGG", "GRRRG", "GRRRG", "GRRRG", "GGGGG" } }))
                .addShape(
                    YOTTANK_TOP,
                    transpose(
                        new String[][] { { "FFFFF", "F   F", "F   F", "F   F", "FFFFF" },
                            { "CCCCC", "CIIIC", "CIIIC", "CIIIC", "CCCCC" } }))
                .addElement('C', ofBlock(Loaders.yottaFluidTankCasing, 0))
                .addElement('G', chainAllGlasses(-1, (te, t) -> te.glassTier = t, te -> te.glassTier))
                .addElement('R', ofChain(cells(10)))
                .addElement('F', ofFrame(Materials.Steel))
                .addElement(
                    'I',
                    buildHatchAdder(MTEYottaFluidTank.class).atLeast(InputHatch)
                        .casingIndex(1537)
                        .hint(1)
                        .buildAndChain(Loaders.yottaFluidTankCasing, 0))
                .addElement(
                    'O',
                    buildHatchAdder(MTEYottaFluidTank.class).atLeast(OutputHatch)
                        .adder(MTEYottaFluidTank::addOutput)
                        .casingIndex(1537)
                        .hint(2)
                        .buildAndChain(Loaders.yottaFluidTankCasing, 0))
                .build();
        }
        return multiDefinition;
    }

    public List<IStructureElement<MTEYottaFluidTank>> cells(int num) {
        List<IStructureElement<MTEYottaFluidTank>> out = new ArrayList<>();
        for (int i = 0; i < num; ++i) {
            int finalI = i;
            out.add(onElementPass(x -> {
                x.mStorage = x.mStorage.add(calStorage(finalI));
                x.maxCell = Math.max(x.maxCell, finalI);
            }, ofBlock(Loaders.yottaFluidTankCell, i)));
        }
        return out;
    }

    public final boolean addOutput(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        if (aTileEntity == null) {
            return false;
        } else {
            IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
            if (aMetaTileEntity == null) {
                return false;
            } else {
                if (aMetaTileEntity instanceof MTEHatchOutput) {
                    ((MTEHatch) aMetaTileEntity).updateTexture(aBaseCasingIndex);
                    return this.mOutputHatches.add((MTEHatchOutput) aMetaTileEntity);
                } else if (aMetaTileEntity instanceof MTEYOTTAHatch) {
                    // only one yothatch allowed
                    if (!this.mYottaHatch.isEmpty()) return false;
                    ((MTEHatch) aMetaTileEntity).updateTexture(aBaseCasingIndex);
                    ((MTEYOTTAHatch) aMetaTileEntity).setTank(this);
                    return this.mYottaHatch.add((MTEYOTTAHatch) aMetaTileEntity);
                }
            }
        }
        return false;
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        info.add(
            new ChatComponentTranslation(
                "gg.infodata.yottank.fluid",
                (mFluid == null ? new ChatComponentTranslation("scanner.info.YOTTank.empty")
                    : new ChatComponentFluidName(mFluid))
                        .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "gg.infodata.yottank.cap",
                new ChatComponentNumber(mStorage).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
        info.add(
            new ChatComponentTranslation(
                "gg.infodata.yottank.stored",
                new ChatComponentNumber(mStorageCurrent)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentText(getPercent()).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
        info.add(new ChatComponentText(getTimeTo()));
        info.add(
            new ChatComponentTranslation(
                "gg.infodata.yottank.locked",
                getLockedFluidNameComponent().setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
    }

    private IChatComponent getLockedFluidNameComponent() {
        if (!isFluidLocked) return new ChatComponentTranslation("scanner.info.YOTTank.none");
        if (mLockedFluid == null) return new ChatComponentTranslation("scanner.info.YOTTank.next");
        return new ChatComponentFluidName(mLockedFluid);
    }

    private String getPercent() {
        if (mStorage.signum() == 0) return "0";
        return valueOf(
            mStorageCurrent.multiply(BigInteger.valueOf(10000))
                .divide(mStorage)
                .doubleValue() / 100);
    }

    private String getTimeTo() {
        double avgIn = fluidInputValues1m.avgLong();
        double avgOut = fluidOutputValues1m.avgLong();
        double cap = mStorage.doubleValue();
        double stored = mStorageCurrent.doubleValue();
        if (avgIn >= avgOut) {
            if (avgIn > 0) {
                double timeToFull = (cap - stored) / (avgIn - avgOut) / 20;
                return "Time to Full: " + formatTime(timeToFull, true);
            }
            return "Time to Something: Infinity years";
        } else {
            double timeToEmpty = stored / (avgOut - avgIn) / 20;
            return "Time to Empty: " + formatTime(timeToEmpty, false);
        }
    }

    private String formatTime(double time, boolean fill) {
        if (time < 1) {
            return "Completely " + (fill ? "full" : "empty");
        } else if (time < 60) {
            return String.format("%.2f seconds", time);
        } else if (time < 3600) {
            return String.format("%.2f minutes", time / 60);
        } else if (time < 86400) {
            return String.format("%.2f hours", time / 3600);
        } else if (time < 31536000) {
            return String.format("%.2f days", time / 86400);
        } else {
            double y = time / 31536000;
            return y < 9_000 ? String.format("%.2f years", y) : "It's over 9000 years!!";
        }
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.fluid_tank"))
            .addMarkdown(new ResourceLocation("gregtech", "yottank"))
            .beginVariableStructureBlock(5, 5, 5, 19, 5, 5, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_2nd_layer"))
            .addMiscHatch("0-1", StatCollector.translateToLocal("gt.mbtt.structure.yot_hatch"), StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_center_casing_replaces_other_hatches"), 2)
            .addInputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_top_center_casing"), 1)
            .addOutputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_center_casing"), 2)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Structure.Base"))
            .addCasing("25-57", StatCollector.translateToLocal("yottaFluidTankCasing.name"), false)
            .addCasing("16", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Steel), false)
            .addCasing("16", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), true)
            .addCasing("9", StatCollector.translateToLocal("yottaFluidTankCell.name"), true, true)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Structure.Layer"))
            .addCasing("16", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), true)
            .addCasing("9", StatCollector.translateToLocal("yottaFluidTankCell.name"), true, true)
            .addStructureInfo("")
            .addStructureFooter(StatCollector.translateToLocal("gt.mbtt.structure.no_air_gaps"))
            .addMasterChannel(StatCollector.translateToLocal("channels.gregtech.master.height"))
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    private static final BigInteger[] storageWithCells;

    static {
        storageWithCells = new BigInteger[10];
        final BigInteger baseStorage = BigInteger.valueOf(1_000_000);
        final BigInteger storageMultiplier = BigInteger.valueOf(100);
        BigInteger currentStorage = baseStorage;
        for (int i = 0; i < 10; i++) {
            storageWithCells[i] = currentStorage;
            currentStorage = currentStorage.multiply(storageMultiplier);
        }
    }

    public BigInteger calStorage(int meta) {
        return storageWithCells[meta];
    }

    @Override
    public boolean onRunningTick(ItemStack aStack) {
        super.onRunningTick(aStack);

        long totalInput = 0;
        long totalOutput = 0;

        long tickRate = Math.min(100L, Math.max(1L, (long) tickRateSettings.get()));
        ++workTickCounter;
        if (workTickCounter < tickRate) {
            fluidInputValues1m.update(totalInput);
            fluidOutputValues1m.update(totalOutput);
            return true;
        }
        workTickCounter = 0;

        List<FluidStack> tStore = getStoredFluids();
        for (FluidStack tFluid : tStore) {
            if (tFluid == null) continue;
            if (isFluidLocked) {
                if (mLockedFluid != null) {
                    if (!tFluid.isFluidEqual(mLockedFluid)) continue;
                } else {
                    mLockedFluid = tFluid.copy();
                    mLockedFluid.amount = 1;
                }
            }
            if (mFluid == null || tFluid.isFluidEqual(mFluid)) {
                if (mFluid == null) {
                    mFluid = tFluid.copy();
                    mFluid.amount = 1;
                }
                if (addFluid(tFluid.amount, true)) {
                    totalInput += tFluid.amount;
                    tFluid.amount = 0;
                } else {
                    if (voidExcessEnabled) {
                        tFluid.amount = 0;
                    } else {
                        final BigInteger delta = mStorage.subtract(mStorageCurrent);
                        tFluid.amount -= delta.intValueExact();
                    }
                    mStorageCurrent = mStorage;
                }
            }
        }

        if (mStorageCurrent.compareTo(BigInteger.ZERO) <= 0) {
            mFluid = null;
        }

        if (mFluid != null) {
            // Try to drain 1% of the tank per tick
            int outputAmount = mStorageCurrent.divide(ONE_HUNDRED)
                .min(MAX_INT_BIGINT)
                .max(BigInteger.ONE)
                .intValueExact();
            if (outputAmount != 1) outputAmount = (int) Math.min(Integer.MAX_VALUE, (long) outputAmount * tickRate);
            else outputAmount = Math.min(mStorageCurrent.intValueExact(), outputAmount * (int) tickRate);

            final int originalOutputAmount = outputAmount;

            for (final MTEHatch outputHatch : mOutputHatches) {
                final FluidStack fluidInHatch = outputHatch.mFluid;

                final int remainingHatchSpace;
                if (fluidInHatch != null) {
                    if (fluidInHatch.isFluidEqual(mFluid)) {
                        remainingHatchSpace = outputHatch.getCapacity() - fluidInHatch.amount;
                    } else {
                        continue;
                    }
                } else {
                    remainingHatchSpace = outputHatch.getCapacity();
                }

                final int amountToFillHatch = Math.min(remainingHatchSpace, outputAmount);
                if (amountToFillHatch <= 0) {
                    continue;
                }
                final FluidStack fillStack = mFluid.copy();
                fillStack.amount = amountToFillHatch;
                final int transferredAmount = outputHatch.fill(fillStack, true);
                totalOutput += transferredAmount;
                outputAmount -= transferredAmount;
            }

            final int totalDrainedAmount = originalOutputAmount - outputAmount;
            if (totalDrainedAmount > 0) {
                mStorageCurrent = mStorageCurrent.subtract(BigInteger.valueOf(totalDrainedAmount));
                if (mStorageCurrent.signum() < 0) {
                    throw new IllegalStateException(
                        "YOTTank drained beyond its fluid amount, indicating logic bug: " + mStorageCurrent);
                }
            }
        }
        fluidInputValues1m.update(totalInput);
        fluidOutputValues1m.update(totalOutput);
        return true;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(YOTTANK_BOTTOM, stackSize, hintsOnly, 2, 0, 0);
        int height = stackSize.stackSize;
        if (height > 15) height = 15;
        buildPiece(YOTTANK_TOP, stackSize, hintsOnly, 2, height + 2, 0);
        while (height > 0) {
            buildPiece(YOTTANK_MID, stackSize, hintsOnly, 2, height, 0);
            height--;
        }
    }

    @Override
    public boolean onSolderingToolRightClick(ForgeDirection side, ForgeDirection wrenchingSide, EntityPlayer aPlayer,
        float aX, float aY, float aZ, ItemStack toolStack) {
        if (side == getBaseMetaTileEntity().getFrontFacing()) {
            voidExcessEnabled ^= true;
            aPlayer.addChatMessage(
                new ChatComponentTranslation(
                    voidExcessEnabled ? "yottank.chat.voidExcessEnabled" : "yottank.chat.voidExcessDisabled"));
            return true;
        }
        return false;
    }

    @Override
    public boolean onWireCutterRightClick(ForgeDirection side, ForgeDirection wrenchingSide, EntityPlayer aPlayer,
        float aX, float aY, float aZ, ItemStack toolStack) {
        if (side == getBaseMetaTileEntity().getFrontFacing()) {
            if (mLockedFluid == null) {
                if (mFluid != null) {
                    mLockedFluid = mFluid;
                    aPlayer.addChatMessage(new ChatComponentTranslation("yottank.chat.1", getFluidName()));
                } else {
                    aPlayer.addChatMessage(new ChatComponentTranslation("yottank.chat.2"));
                }
                isFluidLocked = true;
            } else {
                mLockedFluid = null;
                isFluidLocked = false;
                aPlayer.addChatMessage(new ChatComponentTranslation("yottank.chat.0"));
            }
            return true;
        }
        return false;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEYottaFluidTank(this.mName);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            textureFontOff,
            textureFontOff_Glow,
            textureFontOn,
            textureFontOn_Glow);
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons.getCasingTextureForId(1537);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        int built = 0;
        built += survivalBuildPiece(YOTTANK_BOTTOM, stackSize, 2, 0, 0, elementBudget, env, false, true);
        int height = stackSize.stackSize;
        if (height > 15) height = 15;
        built += survivalBuildPiece(YOTTANK_TOP, stackSize, 2, height + 2, 0, elementBudget - built, env, false, true);
        while (height > 0) {
            built += survivalBuildPiece(YOTTANK_MID, stackSize, 2, height, 0, elementBudget - built, env, false, true);
            height--;
        }
        return built;
    }

    @Override
    public boolean shouldDisplayCheckRecipeResult() {
        return false;
    }

    @Override
    protected void drawTexts(DynamicPositionedColumn screenElements, SlotWidget inventorySlot) {
        super.drawTexts(screenElements, inventorySlot);

        screenElements
            .widget(
                new TextWidget()
                    .setStringSupplier(
                        () -> StatCollector.translateToLocal("gui.YOTTank.0") + " "
                            + numberFormat.format(mStorage)
                            + " "
                            + getFluidUnit())
                    .setTextAlignment(Alignment.CenterLeft)
                    .setDefaultColor(COLOR_TEXT_WHITE.get())
                    .setEnabled(widget -> getErrorDisplayID() == 0))
            .widget(new FakeSyncWidget.BigIntegerSyncer(() -> mStorage, val -> mStorage = val))
            .widget(
                new TextWidget()
                    .setStringSupplier(() -> StatCollector.translateToLocal("gui.YOTTank.1") + " " + getFluidName())
                    .setTextAlignment(Alignment.CenterLeft)
                    .setDefaultColor(COLOR_TEXT_WHITE.get())
                    .setEnabled(widget -> getErrorDisplayID() == 0))
            .widget(new FakeSyncWidget.FluidStackSyncer(() -> mFluid, val -> mFluid = val))
            .widget(
                new TextWidget()
                    .setStringSupplier(
                        () -> StatCollector.translateToLocal("gui.YOTTank.2") + " "
                            + numberFormat.format(mStorageCurrent)
                            + EnumChatFormatting.RESET
                            + " "
                            + getFluidUnit()
                            + " ("
                            + EnumChatFormatting.GREEN
                            + getPercent()
                            + "%"
                            + EnumChatFormatting.RESET
                            + ")")
                    .setTextAlignment(Alignment.CenterLeft)
                    .setDefaultColor(COLOR_TEXT_WHITE.get())
                    .setEnabled(widget -> getErrorDisplayID() == 0))
            .widget(new FakeSyncWidget.BigIntegerSyncer(() -> mStorageCurrent, val -> mStorageCurrent = val))
            .widget(
                new TextWidget()
                    .setStringSupplier(
                        () -> StatCollector.translateToLocal("gui.YOTTank.3") + " " + getLockedFluidName())
                    .setDefaultColor(COLOR_TEXT_WHITE.get())
                    .setTextAlignment(Alignment.CenterLeft)
                    .setEnabled(widget -> getErrorDisplayID() == 0))
            .widget(new FakeSyncWidget.FluidStackSyncer(() -> mLockedFluid, val -> mLockedFluid = val))
            .widget(new FakeSyncWidget.BooleanSyncer(() -> isFluidLocked, val -> isFluidLocked = val))
            .widget(new FakeSyncWidget.BooleanSyncer(() -> voidExcessEnabled, val -> voidExcessEnabled = val));
    }

    @Override
    protected ButtonWidget createSafeVoidButton() {
        return (ButtonWidget) new ButtonWidget().setOnClick((clickData, widget) -> {
            TecTech.proxy.playSound(getBaseMetaTileEntity(), "fx_click");
            voidExcessEnabled = !voidExcessEnabled;
        })
            .setPlayClickSound(false)
            .setBackground(() -> {
                List<UITexture> ret = new ArrayList<>();
                ret.add(TecTechUITextures.BUTTON_STANDARD_16x16);
                ret.add(
                    voidExcessEnabled ? TecTechUITextures.OVERLAY_BUTTON_SAFE_VOID_ON
                        : TecTechUITextures.OVERLAY_BUTTON_SAFE_VOID_OFF);
                return ret.toArray(new IDrawable[0]);
            })
            .setPos(174, doesBindPlayerInventory() ? 132 : 156)
            .setSize(16, 16)
            .addTooltip(StatCollector.translateToLocal("gui.YOTTank.button.void"))
            .setTooltipShowUpDelay(TOOLTIP_DELAY);
    }

    @Override
    protected ButtonWidget createPowerPassButton() {
        return (ButtonWidget) new ButtonWidget().setOnClick((clickData, widget) -> {
            TecTech.proxy.playSound(getBaseMetaTileEntity(), "fx_click");
            isFluidLocked = !isFluidLocked;
            if (!widget.getContext()
                .isClient()) mLockedFluid = isFluidLocked ? mFluid : null;
        })
            .setPlayClickSound(false)
            .setBackground(() -> {
                List<UITexture> ret = new ArrayList<>();
                ret.add(TecTechUITextures.BUTTON_STANDARD_16x16);
                ret.add(isFluidLocked ? GGUITextures.OVERLAY_BUTTON_LOCK_ON : GGUITextures.OVERLAY_BUTTON_LOCK_OFF);
                return ret.toArray(new IDrawable[0]);
            })
            .setPos(174, doesBindPlayerInventory() ? 116 : 140)
            .setSize(16, 16)
            .addTooltip(StatCollector.translateToLocal("gui.YOTTank.button.locking"))
            .setTooltipShowUpDelay(TOOLTIP_DELAY);
    }

    @Override
    public boolean getDefaultHasMaintenanceChecks() {
        return false;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }
}
