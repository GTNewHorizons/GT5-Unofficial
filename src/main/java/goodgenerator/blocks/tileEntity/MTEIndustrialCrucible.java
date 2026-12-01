package goodgenerator.blocks.tileEntity;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlocksTiered;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofSpecificTileAdder;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.GTValues.V;
import static gregtech.api.enums.GTValues.VP;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.VoltageIndex.HV;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static net.minecraft.util.StatCollector.translateToLocal;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableList;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import goodgenerator.loader.IndustrialCrucibleRecipes;
import goodgenerator.loader.Loaders;
import gregtech.api.enums.Mods;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import tectech.thing.metaTileEntity.multi.base.TTMultiblockBase;
import thaumcraft.common.config.ConfigBlocks;
import thaumic.tinkerer.common.item.ItemShareBook;

public class MTEIndustrialCrucible extends TTMultiblockBase implements ISurvivalConstructable {

    public ArrayList<MTEEssentiaInputHatch> mEssentiaHatches = new ArrayList<>();

    private static final String STRUCTURE_PIECE_BOTTOM = "bottom";
    private static final String STRUCTURE_PIECE_MIDDLE = "middle";
    private static final String STRUCTURE_PIECE_TOP = "top";
    private static final int MIN_MIDDLE_LENGTH = 1;
    private static final int MAX_MIDDLE_LENGTH = 5;
    private static final int CASING_INDEX = 1536;

    private IStructureDefinition<MTEIndustrialCrucible> STRUCTURE_DEFINITION = null;

    private int mIgnisCentiVis = 0;
    private int mOrdoCentiVis = 0;
    private int mAquaCentiVis = 0;

    protected int mCasing = 0;
    protected int pTier = -1;
    protected int mCurrentLength = 0;
    protected int mParallel = 0;

    public MTEIndustrialCrucible(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEIndustrialCrucible(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEIndustrialCrucible(this.mName);
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return IndustrialCrucibleRecipes.sCrucibleRecipes;
    }

    @Override
    public MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(translateToLocal("gg.tooltip.industrial_crucible.type"))
            .addInfo(translateToLocal("gg.tooltip.industrial_crucible.recipes"))
            .addInfo(translateToLocal("gg.tooltip.industrial_crucible.tome"))
            .addInfo(translateToLocal("gg.tooltip.industrial_crucible.hatches"))
            .addInfo(translateToLocal("gg.tooltip.industrial_crucible.height"))
            .addInfo(translateToLocal("gg.tooltip.industrial_crucible.parallel"))
            .addInfo(translateToLocal("gg.tooltip.industrial_crucible.duration"))
            .addInfo(translateToLocal("gg.tooltip.industrial_crucible.pollution"))
            .beginVariableStructureBlock(5, 5, 5, 5, 9, 5, false)
            .addController(translateToLocal("gg.tooltip.industrial_crucible.controller"))
            .addOtherStructurePart(
                translateToLocal("gg.tooltip.industrial_crucible.magic_casing"),
                translateToLocal("gg.tooltip.industrial_crucible.minimum"))
            .addOtherStructurePart(
                translateToLocal("gg.tooltip.industrial_crucible.filter_casing"),
                translateToLocal("gg.tooltip.industrial_crucible.filter_location"))
            .addOtherStructurePart(
                translateToLocal("gg.tooltip.industrial_crucible.cell"),
                translateToLocal("gg.tooltip.industrial_crucible.cell_location"))
            .addEnergyHatch(translateToLocal("gg.tooltip.industrial_crucible.any_casing"), 1)
            .addMaintenanceHatch(translateToLocal("gg.tooltip.industrial_crucible.any_casing"), 1)
            .addInputBus(translateToLocal("gg.tooltip.industrial_crucible.any_casing"), 1)
            .addOutputBus(translateToLocal("gg.tooltip.industrial_crucible.any_casing"), 1)
            .addOtherStructurePart(
                translateToLocal("gg.tooltip.industrial_crucible.input_hatch"),
                translateToLocal("gg.tooltip.industrial_crucible.any_casing"))
            .addMufflerHatch(translateToLocal("gg.tooltip.industrial_crucible.muffler"), 1)
            .toolTipFinisher("Роберт-_P0ZA_");
        return tt;
    }

    @Override
    public IStructureDefinition<? extends TTMultiblockBase> getStructure_EM() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTEIndustrialCrucible>builder()
                .addShape(
                    STRUCTURE_PIECE_BOTTOM,
                    transpose(
                        new String[][] { { " M~M ", "MEEEM", "MEDEM", "MEEEM", " MMM " },
                            { " MMM ", "MMMMM", "MMMMM", "MMMMM", " MMM " } }))
                .addShape(
                    STRUCTURE_PIECE_MIDDLE,
                    transpose(new String[][] { { " MWM ", "M---M", "W-D-W", "M---M", " MWM " } }))
                .addShape(
                    STRUCTURE_PIECE_TOP,
                    transpose(
                        new String[][] { { "  M  ", " MMM ", "MMHMM", " MMM ", "  M  " },
                            { " MMM ", "MEEEM", "MEDEM", "MEEEM", " MMM " } }))
                .addElement(
                    'M',
                    ofChain(
                        buildHatchAdder(MTEIndustrialCrucible.class).atLeast(InputBus, OutputBus, Maintenance, Energy)
                            .casingIndex(CASING_INDEX)
                            .hint(1)
                            .build(),
                        ofSpecificTileAdder(
                            MTEIndustrialCrucible::addNormalEssentiaHatch,
                            MTEEssentiaInputHatch.class,
                            Loaders.essentiaInputHatch,
                            0),
                        onElementPass(t -> t.mCasing++, ofBlock(Loaders.magicCasing, 0))))
                .addElement('E', ofBlock(Loaders.essentiaFilterCasing, 0))
                .addElement('W', ofBlock(ConfigBlocks.blockCosmeticOpaque, 2))
                .addElement(
                    'H',
                    buildHatchAdder(MTEIndustrialCrucible.class).atLeast(Muffler)
                        .casingIndex(CASING_INDEX)
                        .hint(2)
                        .build())
                .addElement(
                    'D',
                    ofBlocksTiered(
                        (block, meta) -> block == Loaders.essentiaCell ? meta : null,
                        ImmutableList.of(
                            Pair.of(Loaders.essentiaCell, 0),
                            Pair.of(Loaders.essentiaCell, 1),
                            Pair.of(Loaders.essentiaCell, 2),
                            Pair.of(Loaders.essentiaCell, 3)),
                        -1,
                        (t, meta) -> t.pTier = meta,
                        t -> t.pTier))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        this.mCasing = 0;
        this.pTier = -1;
        this.mCurrentLength = 0;
        this.mParallel = 0;

        if (!checkPiece(STRUCTURE_PIECE_BOTTOM, 2, 0, 0, errors)) return;

        int middleLen = 0;
        while (middleLen < MAX_MIDDLE_LENGTH && checkPiece(STRUCTURE_PIECE_MIDDLE, 2, 1 + middleLen, 0, errors)) {
            middleLen++;
        }
        errors.clear();
        if (middleLen < MIN_MIDDLE_LENGTH) {
            errors.add(StructureErrorRegistry.TOO_SHORT_HEIGHT);
            return;
        }

        if (!checkPiece(STRUCTURE_PIECE_TOP, 2, middleLen + 2, 0, errors)) return;
        checkCasingMin(errors, mCasing, 28);
        checkOneMaintenanceHatch(errors);
        checkOneMufflerHatch(errors);
        checkHasEnergyHatch(errors);
        if (!errors.isEmpty()) return;

        this.doPeriodicChecks = true;
        this.mCurrentLength = middleLen;
        this.mParallel = this.mCurrentLength * (1 << Math.max(0, this.pTier)) * 2;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_BOTTOM, stackSize, hintsOnly, 2, 0, 0);
        int len = stackSize.stackSize;
        if (len < MIN_MIDDLE_LENGTH) len = MIN_MIDDLE_LENGTH;
        if (len > MAX_MIDDLE_LENGTH) len = MAX_MIDDLE_LENGTH;

        for (int i = 0; i < len; i++) {
            buildPiece(STRUCTURE_PIECE_MIDDLE, stackSize, hintsOnly, 2, 1 + i, 0);
        }
        buildPiece(STRUCTURE_PIECE_TOP, stackSize, hintsOnly, 2, len + 2, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        int built = survivalBuildPiece(STRUCTURE_PIECE_BOTTOM, stackSize, 2, 0, 0, elementBudget, env, false, true);
        if (built >= 0) return built;

        int len = stackSize.stackSize;
        if (len < MIN_MIDDLE_LENGTH) len = MIN_MIDDLE_LENGTH;
        if (len > MAX_MIDDLE_LENGTH) len = MAX_MIDDLE_LENGTH;

        for (int i = 0; i < len; i++) {
            built = survivalBuildPiece(STRUCTURE_PIECE_MIDDLE, stackSize, 2, 1 + i, 0, elementBudget, env, false, true);
            if (built >= 0) return built;
        }
        return survivalBuildPiece(STRUCTURE_PIECE_TOP, stackSize, 2, len + 2, 0, elementBudget, env, false, true);
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing_EM() {
        long v = getMaxInputVoltage();
        if (mEnergyHatches.isEmpty() || v < V[HV]) return CheckRecipeResultRegistry.insufficientVoltage(V[HV]);
        if (getMaxInputEu() < VP[HV]) return CheckRecipeResultRegistry.insufficientPower(VP[HV]);

        ArrayList<ItemStack> inputs = getStoredInputs();
        if (inputs.isEmpty()) return CheckRecipeResultRegistry.NO_RECIPE;

        ItemStack tome = mInventory[1];
        if (tome == null || !Mods.ThaumicTinkerer.isModLoaded() || !(tome.getItem() instanceof ItemShareBook)) {
            return SimpleCheckRecipeResult.ofFailure("ic.no_tome");
        }
        String bookOwner = null;
        if (tome.hasTagCompound() && tome.getTagCompound()
            .hasKey("player"))
            bookOwner = tome.getTagCompound()
                .getString("player");
        if (bookOwner == null || bookOwner.isEmpty()) return SimpleCheckRecipeResult.ofFailure("ic.no_tome");

        int circuit = 0;
        for (ItemStack item : inputs) {
            if (gregtech.api.enums.ItemList.Circuit_Integrated.isStackEqual(item, true, true))
                circuit = item.getItemDamage();
        }

        IndustrialCrucibleRecipes.CrucibleRecipeInfo info = null;
        for (IndustrialCrucibleRecipes.CrucibleRecipeInfo r : IndustrialCrucibleRecipes.CRUCIBLE_RECIPES) {
            if (r.circuitID != circuit) continue;
            for (ItemStack item : inputs) {
                if (r.matchesCatalyst(item)) {
                    info = r;
                    break;
                }
            }
            if (info != null) break;
        }

        if (info == null) return CheckRecipeResultRegistry.NO_RECIPE;

        if (info.researchKey != null && !info.researchKey.isEmpty()) {
            if (!thaumcraft.api.ThaumcraftApiHelper.isResearchComplete(bookOwner, info.researchKey)) {
                return SimpleCheckRecipeResult.ofFailure("ic.missing_research");
            }
        }

        int visPerCraft = 50;
        if (mIgnisCentiVis < visPerCraft || mOrdoCentiVis < visPerCraft || mAquaCentiVis < visPerCraft)
            return SimpleCheckRecipeResult.ofFailure("ic.no_vis");

        int maxP = Math.max(1, this.mParallel);
        int totalCat = 0;
        for (ItemStack is : inputs) {
            if (info.matchesCatalyst(is)) totalCat += is.stackSize;
        }
        int crafts = Math.min(totalCat, maxP);

        for (Map.Entry<thaumcraft.api.aspects.Aspect, Integer> entry : info.aspects.aspects.entrySet()) {
            int totalE = 0;
            for (MTEEssentiaInputHatch h : mEssentiaHatches) totalE += h.containerContains(entry.getKey());
            if (totalE < entry.getValue()) return SimpleCheckRecipeResult.ofFailure("ic.no_aspects");
            crafts = Math.min(crafts, totalE / entry.getValue());
        }

        crafts = Math.min(crafts, mIgnisCentiVis / visPerCraft);
        crafts = Math.min(crafts, mOrdoCentiVis / visPerCraft);
        crafts = Math.min(crafts, mAquaCentiVis / visPerCraft);
        if (crafts <= 0) return CheckRecipeResultRegistry.NO_RECIPE;

        mIgnisCentiVis -= crafts * visPerCraft;
        mOrdoCentiVis -= crafts * visPerCraft;
        mAquaCentiVis -= crafts * visPerCraft;

        int toCons = crafts;
        for (ItemStack in : inputs) {
            if (info.matchesCatalyst(in)) {
                int t = Math.min(in.stackSize, toCons);
                in.stackSize -= t;
                toCons -= t;
                if (toCons <= 0) break;
            }
        }

        for (Map.Entry<thaumcraft.api.aspects.Aspect, Integer> entry : info.aspects.aspects.entrySet()) {
            int needed = entry.getValue() * crafts;
            for (MTEEssentiaInputHatch h : mEssentiaHatches) {
                int take = Math.min(needed, h.containerContains(entry.getKey()));
                if (take > 0 && h.takeFromContainer(entry.getKey(), take)) needed -= take;
                if (needed <= 0) break;
            }
        }

        int outputCount = crafts * info.output.stackSize;
        int stackLimit = info.output.getMaxStackSize();
        this.mOutputItems = new ItemStack[(outputCount + stackLimit - 1) / stackLimit];
        for (int i = 0; i < this.mOutputItems.length; i++) {
            int stackSize = Math.min(outputCount, stackLimit);
            this.mOutputItems[i] = GTUtility.copyAmount(stackSize, info.output);
            outputCount -= stackSize;
        }
        this.mPollution = 2200;

        OverclockCalculator calculator = new OverclockCalculator().setRecipeEUt(VP[HV])
            .setEUt(getMaxInputEu())
            .setDuration(120)
            .calculate();

        this.lEUt = -calculator.getConsumption();
        this.mMaxProgresstime = calculator.getDuration();

        this.useLongPower = true;
        this.mEfficiency = 10000;
        this.updateSlots();
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        if (aBaseMetaTileEntity.isServerSide() && mMachine && aTick % 10 == 0) {
            long v = getMaxInputVoltage();
            if (v >= V[HV]) {
                int tier = GTUtility.getTier(v);
                int maxBuf = tier * 100000;
                int dr = (1 << (tier + 2)) * 25;
                if (mIgnisCentiVis < maxBuf) mIgnisCentiVis += thaumcraft.api.visnet.VisNetHandler.drainVis(
                    aBaseMetaTileEntity.getWorld(),
                    aBaseMetaTileEntity.getXCoord(),
                    aBaseMetaTileEntity.getYCoord(),
                    aBaseMetaTileEntity.getZCoord(),
                    thaumcraft.api.aspects.Aspect.FIRE,
                    dr);
                if (mOrdoCentiVis < maxBuf) mOrdoCentiVis += thaumcraft.api.visnet.VisNetHandler.drainVis(
                    aBaseMetaTileEntity.getWorld(),
                    aBaseMetaTileEntity.getXCoord(),
                    aBaseMetaTileEntity.getYCoord(),
                    aBaseMetaTileEntity.getZCoord(),
                    thaumcraft.api.aspects.Aspect.ORDER,
                    dr);
                if (mAquaCentiVis < maxBuf) mAquaCentiVis += thaumcraft.api.visnet.VisNetHandler.drainVis(
                    aBaseMetaTileEntity.getWorld(),
                    aBaseMetaTileEntity.getXCoord(),
                    aBaseMetaTileEntity.getYCoord(),
                    aBaseMetaTileEntity.getZCoord(),
                    thaumcraft.api.aspects.Aspect.WATER,
                    dr);
            }
        }
    }

    private boolean addNormalEssentiaHatch(MTEEssentiaInputHatch aTileEntity) {
        return aTileEntity != null && this.mEssentiaHatches.add(aTileEntity);
    }

    @Override
    public void clearHatches() {
        super.clearHatches();
        this.mEssentiaHatches.clear();
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setInteger("mIgnis", mIgnisCentiVis);
        aNBT.setInteger("mOrdo", mOrdoCentiVis);
        aNBT.setInteger("mAqua", mAquaCentiVis);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        mIgnisCentiVis = aNBT.getInteger("mIgnis");
        mOrdoCentiVis = aNBT.getInteger("mOrdo");
        mAquaCentiVis = aNBT.getInteger("mAqua");
    }

    // ?
    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean aActive, boolean aRedstone) {
        if (side == facing) {
            return new ITexture[] { Textures.BlockIcons.getCasingTextureForId(CASING_INDEX), TextureFactory.builder()
                .addIcon(
                    aActive ? Textures.BlockIcons.OVERLAY_FRONT_ASSEMBLY_LINE_ACTIVE
                        : Textures.BlockIcons.OVERLAY_FRONT_ASSEMBLY_LINE)
                .extFacing()
                .build() };
        }
        return new ITexture[] { Textures.BlockIcons.getCasingTextureForId(CASING_INDEX) };
    }
}
