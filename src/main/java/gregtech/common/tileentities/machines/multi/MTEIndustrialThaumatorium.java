package gregtech.common.tileentities.machines.multi;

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
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableList;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import goodgenerator.loader.Loaders;
import gregtech.api.enums.ItemList;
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
import gregtech.common.gui.modularui.multiblock.MTEIndustrialThaumatoriumGui;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.tileentities.MTEEssentiaInputHatch;
import gregtech.loaders.postload.recipes.IndustrialThaumatoriumRecipes;
import tectech.thing.metaTileEntity.multi.base.TTMultiblockBase;
import thaumcraft.common.config.ConfigBlocks;
import thaumic.tinkerer.common.item.ItemShareBook;

@IMetaTileEntity.SkipGenerateDescription
public class MTEIndustrialThaumatorium extends TTMultiblockBase implements ISurvivalConstructable {

    public ArrayList<MTEEssentiaInputHatch> essentiaHatches = new ArrayList<>();

    private static final String STRUCTURE_PIECE_BOTTOM = "bottom";
    private static final String STRUCTURE_PIECE_MIDDLE = "middle";
    private static final String STRUCTURE_PIECE_TOP = "top";
    private static final int MIN_MIDDLE_LENGTH = 1;
    private static final int MAX_MIDDLE_LENGTH = 5;
    private static final int CASING_INDEX = 1536;
    private static final int MIN_MAGIC_CASINGS = 28;
    private static final int VIS_PER_CRAFT = 50;
    private static final int POLLUTION_PER_CYCLE = 2200;

    private IStructureDefinition<MTEIndustrialThaumatorium> STRUCTURE_DEFINITION = null;

    private int ignisCentiVis = 0;
    private int ordoCentiVis = 0;
    private int aquaCentiVis = 0;

    protected int casingCount = 0;
    protected int cellTier = -1;
    protected int currentLength = 0;
    protected int maxParallel = 0;

    public MTEIndustrialThaumatorium(int id, String name, String regionalName) {
        super(id, name, regionalName);
    }

    public MTEIndustrialThaumatorium(String name) {
        super(name);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tileEntity) {
        return new MTEIndustrialThaumatorium(this.mName);
    }

    @Override
    protected boolean useMui2() {
        return true;
    }

    @Override
    protected @NotNull MTEIndustrialThaumatoriumGui getGui() {
        return new MTEIndustrialThaumatoriumGui(this);
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return IndustrialThaumatoriumRecipes.thaumatoriumRecipes;
    }

    @Override
    public MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(translateToLocal("gt.tooltip.industrial_thaumatorium.type"))
            .addMarkdown(
                new ResourceLocation("gregtech", "industrial-thaumatorium"),
                Map.of(
                    "duration",
                    IndustrialThaumatoriumRecipes.BASE_DURATION_TICKS / 20.0,
                    "pollution",
                    POLLUTION_PER_CYCLE))
            .beginVariableStructureBlock(9, 9, 6, 10, 9, 9, false)
            .addController(translateToLocal("gt.mbtt.structure.front_center_3rd_layer"))
            .addCasing("53", translateToLocal("tile.blockCosmeticSolid.6.name"), false)
            .addCasing("4", translateToLocal("tile.blockCosmeticSolid.7.name"), false)
            .addCasing("20", translateToLocal("tile.blockCosmeticSlabStone.arcane.name"), false)
            .addCasing(
                MIN_MAGIC_CASINGS + "+",
                translateToLocal("gt.tooltip.industrial_thaumatorium.magic_casing"),
                false)
            .addCasing("16", translateToLocal("gt.tooltip.industrial_thaumatorium.filter_casing"), false)
            .addCasing("3-7", translateToLocal("essentiaCell.name"), true)
            .addCasing("4-20", translateToLocal("tile.blockCosmeticOpaque.2.name"), false)
            .addEnergyHatch("1+", translateToLocal("gt.tooltip.industrial_thaumatorium.any_casing"), 1)
            .addMaintenanceHatch("1", translateToLocal("gt.tooltip.industrial_thaumatorium.any_casing"), 1)
            .addInputBus("1+", translateToLocal("gt.tooltip.industrial_thaumatorium.any_casing"), 1)
            .addOutputBus("1+", translateToLocal("gt.tooltip.industrial_thaumatorium.any_casing"), 1)
            .addMiscHatch(
                "1+",
                translateToLocal("gt.tooltip.industrial_thaumatorium.input_hatch"),
                translateToLocal("gt.tooltip.industrial_thaumatorium.any_casing"),
                1)
            .addMufflerHatch("1", translateToLocal("gt.tooltip.industrial_thaumatorium.muffler"), 2)
            .addSubChannel(GTStructureChannels.ESSENTIA_DIFFUSION_CELL)
            .toolTipFinisher("Роберт-_P0ZA_");
        return tt;
    }

    @Override
    public IStructureDefinition<? extends TTMultiblockBase> getStructure_EM() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTEIndustrialThaumatorium>builder()
                .addShape(
                    STRUCTURE_PIECE_BOTTOM,
                    transpose(
                        // spotless:off
                        new String[][] {
                            {"         "," B     B ","   M~M   ","  MEEEM  ","  MEDEM  ","  MEEEM  ","   MMM   "," B     B ","         "},
                            {"         "," A     A ","   MMM   ","  MMMMM  ","  MMMMM  ","  MMMMM  ","   MMM   "," A     A ","         "},
                            {"  SSSSS  "," AAAAAAA ","SAAAAAAAS","SAAAAAAAS","SAAAAAAAS","SAAAAAAAS","SAAAAAAAS"," AAAAAAA ","  SSSSS  "}}
                        // spotless:on
                    ))
                .addShape(
                    STRUCTURE_PIECE_MIDDLE,
                    transpose(
                        // spotless:off
                        new String[][] {
                            {"         ","         ","   MWM   ", "  M---M  ", "  W-D-W  ", "  M---M  ", "   MWM   ","         ","         "}}
                        // spotless:on
                    ))
                .addShape(
                    STRUCTURE_PIECE_TOP,
                    transpose(
                        // spotless:off
                        new String[][] {
                            {"         ","         ","    M    ", "   MMM   ", "  MMHMM  ", "   MMM   ", "    M    ","         ","         "},
                            {"         ","         ","   MMM   ", "  MEEEM  ", "  MEDEM  ", "  MEEEM  ", "   MMM   ","         ","         "}}
                        // spotless:on
                    ))
                .addElement(
                    'M',
                    ofChain(
                        buildHatchAdder(MTEIndustrialThaumatorium.class)
                            .atLeast(InputBus, OutputBus, Maintenance, Energy)
                            .casingIndex(CASING_INDEX)
                            .hint(1)
                            .build(),
                        ofSpecificTileAdder(
                            MTEIndustrialThaumatorium::addNormalEssentiaHatch,
                            MTEEssentiaInputHatch.class,
                            ItemList.EssentiaInputHatch.getBlock(),
                            0),
                        onElementPass(t -> t.casingCount++, ofBlock(Loaders.magicCasing, 0))))
                .addElement('E', ofBlock(Loaders.essentiaFilterCasing, 0))
                .addElement('W', ofBlock(ConfigBlocks.blockCosmeticOpaque, 2))
                .addElement(
                    'H',
                    buildHatchAdder(MTEIndustrialThaumatorium.class).atLeast(Muffler)
                        .casingIndex(CASING_INDEX)
                        .hint(2)
                        .build())
                .addElement(
                    'D',
                    GTStructureChannels.ESSENTIA_DIFFUSION_CELL.use(
                        ofBlocksTiered(
                            (block, meta) -> block == Loaders.essentiaCell ? meta : null,
                            ImmutableList.of(
                                Pair.of(Loaders.essentiaCell, 0),
                                Pair.of(Loaders.essentiaCell, 1),
                                Pair.of(Loaders.essentiaCell, 2),
                                Pair.of(Loaders.essentiaCell, 3)),
                            -1,
                            (t, meta) -> t.cellTier = meta,
                            t -> t.cellTier)))
                .addElement('S', ofBlock(ConfigBlocks.blockSlabStone, 0))
                .addElement('A', ofBlock(ConfigBlocks.blockCosmeticSolid, 6))
                .addElement('B', ofBlock(ConfigBlocks.blockCosmeticSolid, 7))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void checkMachine(IGregTechTileEntity baseTileEntity, ItemStack stack, List<StructureError> errors) {
        this.casingCount = 0;
        this.cellTier = -1;
        this.currentLength = 0;
        this.maxParallel = 0;

        if (!checkPiece(STRUCTURE_PIECE_BOTTOM, 4, 0, 2, errors)) return;

        int middleLen = 0;
        while (middleLen < MAX_MIDDLE_LENGTH && checkPiece(STRUCTURE_PIECE_MIDDLE, 4, 1 + middleLen, 2, errors)) {
            middleLen++;
        }
        errors.clear();
        if (middleLen < MIN_MIDDLE_LENGTH) {
            errors.add(StructureErrorRegistry.TOO_SHORT_HEIGHT);
            return;
        }

        if (!checkPiece(STRUCTURE_PIECE_TOP, 4, middleLen + 2, 2, errors)) return;
        checkCasingMin(errors, casingCount, MIN_MAGIC_CASINGS);
        checkOneMaintenanceHatch(errors);
        checkOneMufflerHatch(errors);
        checkHasEnergyHatch(errors);
        if (!errors.isEmpty()) return;

        this.doPeriodicChecks = true;
        this.currentLength = middleLen;
        this.maxParallel = this.currentLength * (int) GTUtility.powInt(2, Math.max(0, this.cellTier) + 1);
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_BOTTOM, stackSize, hintsOnly, 4, 0, 2);
        int len = stackSize.stackSize;
        if (len < MIN_MIDDLE_LENGTH) len = MIN_MIDDLE_LENGTH;
        if (len > MAX_MIDDLE_LENGTH) len = MAX_MIDDLE_LENGTH;

        for (int i = 0; i < len; i++) {
            buildPiece(STRUCTURE_PIECE_MIDDLE, stackSize, hintsOnly, 4, 1 + i, 2);
        }
        buildPiece(STRUCTURE_PIECE_TOP, stackSize, hintsOnly, 4, len + 2, 2);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        int built = survivalBuildPiece(STRUCTURE_PIECE_BOTTOM, stackSize, 4, 0, 2, elementBudget, env, false, true);
        if (built >= 0) return built;

        int len = stackSize.stackSize;
        if (len < MIN_MIDDLE_LENGTH) len = MIN_MIDDLE_LENGTH;
        if (len > MAX_MIDDLE_LENGTH) len = MAX_MIDDLE_LENGTH;

        for (int i = 0; i < len; i++) {
            built = survivalBuildPiece(STRUCTURE_PIECE_MIDDLE, stackSize, 4, 1 + i, 2, elementBudget, env, false, true);
            if (built >= 0) return built;
        }
        return survivalBuildPiece(STRUCTURE_PIECE_TOP, stackSize, 4, len + 2, 2, elementBudget, env, false, true);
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
            return SimpleCheckRecipeResult.ofFailure("industrial_thaumatorium.no_tome");
        }
        String bookOwner = null;
        if (tome.hasTagCompound() && tome.getTagCompound()
            .hasKey("player"))
            bookOwner = tome.getTagCompound()
                .getString("player");
        if (bookOwner == null || bookOwner.isEmpty())
            return SimpleCheckRecipeResult.ofFailure("industrial_thaumatorium.no_tome");

        int circuit = 0;
        for (ItemStack item : inputs) {
            if (ItemList.Circuit_Integrated.isStackEqual(item, true, true)) circuit = item.getItemDamage();
        }

        IndustrialThaumatoriumRecipes.CrucibleRecipeInfo info = null;
        for (IndustrialThaumatoriumRecipes.CrucibleRecipeInfo r : IndustrialThaumatoriumRecipes.CRUCIBLE_RECIPES) {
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
                return SimpleCheckRecipeResult.ofFailure("industrial_thaumatorium.missing_research");
            }
        }

        if (ignisCentiVis < VIS_PER_CRAFT || ordoCentiVis < VIS_PER_CRAFT || aquaCentiVis < VIS_PER_CRAFT)
            return SimpleCheckRecipeResult.ofFailure("industrial_thaumatorium.no_vis");

        int maxP = Math.max(1, this.maxParallel);
        int totalCat = 0;
        for (ItemStack is : inputs) {
            if (info.matchesCatalyst(is)) totalCat += is.stackSize;
        }
        int crafts = Math.min(totalCat, maxP);

        for (Map.Entry<thaumcraft.api.aspects.Aspect, Integer> entry : info.aspects.aspects.entrySet()) {
            int totalE = 0;
            for (MTEEssentiaInputHatch h : essentiaHatches) totalE += h.containerContains(entry.getKey());
            if (totalE < entry.getValue())
                return SimpleCheckRecipeResult.ofFailure("industrial_thaumatorium.no_aspects");
            crafts = Math.min(crafts, totalE / entry.getValue());
        }

        crafts = Math.min(crafts, ignisCentiVis / VIS_PER_CRAFT);
        crafts = Math.min(crafts, ordoCentiVis / VIS_PER_CRAFT);
        crafts = Math.min(crafts, aquaCentiVis / VIS_PER_CRAFT);
        if (crafts <= 0) return CheckRecipeResultRegistry.NO_RECIPE;

        ignisCentiVis -= crafts * VIS_PER_CRAFT;
        ordoCentiVis -= crafts * VIS_PER_CRAFT;
        aquaCentiVis -= crafts * VIS_PER_CRAFT;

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
            for (MTEEssentiaInputHatch h : essentiaHatches) {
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
        this.mPollution = POLLUTION_PER_CYCLE;

        OverclockCalculator calculator = new OverclockCalculator().setRecipeEUt(VP[HV])
            .setEUt(getMaxInputEu())
            .setDuration(IndustrialThaumatoriumRecipes.BASE_DURATION_TICKS)
            .calculate();

        this.lEUt = -calculator.getConsumption();
        this.mMaxProgresstime = calculator.getDuration();

        this.useLongPower = true;
        this.mEfficiency = 10000;
        this.updateSlots();
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    @Override
    public void onPostTick(IGregTechTileEntity baseTileEntity, long tick) {
        super.onPostTick(baseTileEntity, tick);
        if (baseTileEntity.isServerSide() && mMachine && tick % 10 == 0) {
            long v = getMaxInputVoltage();
            if (v >= V[HV]) {
                int tier = GTUtility.getTier(v);
                int maxBuf = tier * 100000;
                int dr = (1 << (tier + 2)) * 25;
                if (ignisCentiVis < maxBuf) ignisCentiVis += thaumcraft.api.visnet.VisNetHandler.drainVis(
                    baseTileEntity.getWorld(),
                    baseTileEntity.getXCoord(),
                    baseTileEntity.getYCoord(),
                    baseTileEntity.getZCoord(),
                    thaumcraft.api.aspects.Aspect.FIRE,
                    dr);
                if (ordoCentiVis < maxBuf) ordoCentiVis += thaumcraft.api.visnet.VisNetHandler.drainVis(
                    baseTileEntity.getWorld(),
                    baseTileEntity.getXCoord(),
                    baseTileEntity.getYCoord(),
                    baseTileEntity.getZCoord(),
                    thaumcraft.api.aspects.Aspect.ORDER,
                    dr);
                if (aquaCentiVis < maxBuf) aquaCentiVis += thaumcraft.api.visnet.VisNetHandler.drainVis(
                    baseTileEntity.getWorld(),
                    baseTileEntity.getXCoord(),
                    baseTileEntity.getYCoord(),
                    baseTileEntity.getZCoord(),
                    thaumcraft.api.aspects.Aspect.WATER,
                    dr);
            }
        }
    }

    private boolean addNormalEssentiaHatch(MTEEssentiaInputHatch tileEntity) {
        return tileEntity != null && this.essentiaHatches.add(tileEntity);
    }

    @Override
    public void clearHatches() {
        super.clearHatches();
        this.essentiaHatches.clear();
    }

    @Override
    public void saveNBTData(NBTTagCompound nbt) {
        super.saveNBTData(nbt);
        nbt.setInteger("mIgnis", ignisCentiVis);
        nbt.setInteger("mOrdo", ordoCentiVis);
        nbt.setInteger("mAqua", aquaCentiVis);
    }

    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        super.loadNBTData(nbt);
        if (!ePowerPassCover) ePowerPass = false;
        ignisCentiVis = nbt.getInteger("mIgnis");
        ordoCentiVis = nbt.getInteger("mOrdo");
        aquaCentiVis = nbt.getInteger("mAqua");
    }

    // ?
    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean active, boolean redstone) {
        if (side == facing) {
            return new ITexture[] { Textures.BlockIcons.getCasingTextureForId(CASING_INDEX), TextureFactory.builder()
                .addIcon(
                    active ? Textures.BlockIcons.OVERLAY_FRONT_ASSEMBLY_LINE_ACTIVE
                        : Textures.BlockIcons.OVERLAY_FRONT_ASSEMBLY_LINE)
                .extFacing()
                .build() };
        }
        return new ITexture[] { Textures.BlockIcons.getCasingTextureForId(CASING_INDEX) };
    }
}
