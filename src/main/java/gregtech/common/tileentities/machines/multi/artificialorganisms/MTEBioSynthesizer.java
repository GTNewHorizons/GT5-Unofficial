package gregtech.common.tileentities.machines.multi.artificialorganisms;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.enums.Mods.GalaxySpace;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_CANNER;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_CANNER_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_CANNER_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_CANNER_GLOW;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.tooltip.TooltipHelper.AMOUNT_COLOR;
import static gregtech.api.util.tooltip.TooltipHelper.AMP_COLOR;
import static gregtech.api.util.tooltip.TooltipHelper.EU_USAGE_COLOR;
import static gregtech.api.util.tooltip.TooltipHelper.MECHANIC_COLOR;
import static gregtech.api.util.tooltip.TooltipHelper.MISC_COLOR;
import static gregtech.api.util.tooltip.TooltipHelper.NAME_COLOR;
import static gregtech.api.util.tooltip.TooltipHelper.NOTE_COLOR;
import static gregtech.api.util.tooltip.TooltipHelper.SPEED_COLOR;
import static gregtech.api.util.tooltip.TooltipHelper.TIER_COLOR;
import static gregtech.api.util.tooltip.TooltipHelper.TIME_COLOR;
import static gregtech.api.util.tooltip.TooltipHelper.coloredText;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.factory.artificialorganisms.MTEHatchAOInput;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.modularui2.GTGuiTheme;
import gregtech.api.modularui2.GTGuiThemes;
import gregtech.api.objects.ArtificialOrganism;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.gui.modularui.multiblock.MTEBioSynthesizerGui;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.tileentities.machines.RecipeCheckReason;
import gtnhlanth.common.register.LanthItemList;

public class MTEBioSynthesizer extends MTEAOUnitBase<MTEBioSynthesizer> implements ISurvivalConstructable {

    private static final String STRUCTURE_TIER_1 = "t1";
    private static final String STRUCTURE_TIER_2 = "t2";

    private static final int NUTRIENT_CAPACITY = 50_000;
    private static final int NUTRIENT_PER_CELL = 20;
    private static final int DIFFERENTIATION_RATE_SCALE = NUTRIENT_CAPACITY / 100;
    private static final int NUTRIENT_PER_AGENT_AT_CAP = NUTRIENT_CAPACITY / 10;
    private static final double MAX_DIFFERENTIATION_FRACTION = 0.10;
    private static final int DIFFERENTIATION_AO_COST_PER_SECOND = 30;
    private static final double GROWTH_RATE_STERILE = 0.012;
    private static final double GROWTH_RATE_PSYCOFLUX = 0.015;
    private static final int SHARD_INTERVAL_SECONDS = 10;
    private static final int PROTEASE_FLUSH_AMOUNT = 1000;
    private static final String ACTIVATED_PROTEASE = "activatedprotease";
    private static final int SIMULATION_SAMPLE_LIMIT = 400;
    private static final int MAX_SIMULATION_SECONDS = 2_000_000;

    /** Ticks a Crystalline population must run continuously to double the nutrient capacity (1 hour). */
    private static final long CRYSTAL_FULL_ADAPT_TICKS = 20L * 60L * 60L;

    private long crystalAdaptTicks;
    /** 1 for the base structure, 2 when the back annex with an AO Receiver Hatch is present. */
    private int structureTier;
    private int storedStemCells;
    private int storedDifferentiatedCells;
    private int storedDifferentiatedAgents;
    private DifferentiatedCellType differentiatedCellType;
    private int growthTicks;
    private int runningSeconds;
    /** Xenoxene cultures grow on every other growth tick, exactly halving the growth speed. */
    private boolean xenoxeneGrowthPhase;

    private enum DifferentiatedCellType {

        NEURAL(ItemList.Neural_Differentiation_Agent, ItemList.Neuron_Cell_Cluster, 4),
        MUSCLE(ItemList.Muscle_Differentiation_Agent, ItemList.Muscle_Cell_Cluster, 10),
        FIBROBLAST(ItemList.Fibroblast_Differentiation_Agent, ItemList.Fibroblast_Cell_Cluster, 10),
        GLIAL(ItemList.Glial_Differentiation_Agent, ItemList.Glial_Cell, 4);

        private final ItemList agentItem;
        private final ItemList cellItem;
        private final int requiredIntelligence;

        DifferentiatedCellType(ItemList agentItem, ItemList cellItem, int requiredIntelligence) {
            this.agentItem = agentItem;
            this.cellItem = cellItem;
            this.requiredIntelligence = requiredIntelligence;
        }

        private static DifferentiatedCellType byName(String name) {
            for (DifferentiatedCellType type : values()) {
                if (type.name()
                    .equals(name)) return type;
            }
            return null;
        }
    }

    private final FluidTank nutrientTank = new FluidTank(NUTRIENT_CAPACITY) {

        @Override
        public int fill(FluidStack resource, boolean doFill) {
            if (!isNutrientFluid(resource)) return 0;
            FluidStack current = getFluid();
            if (current != null && current.getFluid() != resource.getFluid()) return 0;
            return super.fill(resource, doFill);
        }
    };
    // T1 uses a subset of the T2 element letters.
    private static final IStructureDefinition<MTEBioSynthesizer> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEBioSynthesizer>builder()
        .addShape(
            STRUCTURE_TIER_1,
            new String[][] {
                { "           ", "           ", "           ", "           ", "    BBB    ", "    B~B    ",
                    "    BBB    " },
                { " MFKKKKKFM ", "BCF     FCB", " CNNNNNNNC ", "BCNNNNNNNCB", " CNNNNNNNC ", "BCF BDB FCB",
                    " MF BBB FM " },
                { "BBB     BBB", "BCFNNNNNFCB", "BH       HB", "BH       HB", "BH       HB", "BCFNNDNNFCB",
                    "BBBBBBBBBBB" },
                { "BBBIIIIIBBB", "BCANNNNNACB", "BH       HB", "BHM     MHB", "BD       DB", "BCANNNNNACB",
                    "BBBBBBBBBBB" },
                { "BBB     BBB", "BCFNNNNNFCB", "BH       HB", "BH       HB", "BH       HB", "BCFNNNNNFCB",
                    "BBBBBBBBBBB" },
                { " MFKKKKKFM ", "BCF     FCB", " CNNNNNNNC ", "BCNNNNNNNCB", " CNNNNNNNC ", "BCF     FCB",
                    " MF     FM " } })
        .addShape(
            STRUCTURE_TIER_2,
            new String[][] {
                { "           CCC ", "           NNN ", "           NNN ", "           NNN ", "           NNN ",
                    "           NNN ", "           CCC " },
                { "          FCCCF", "          F J F", "          F J F", "          F J F", "    BBB   F J F",
                    "    B~B   F J F", "    BBB   FCCCF" },
                { " MFKKKKKFM CCC ", "BCF     FCEBABE", " CNNNNNNNCEBBBE", "BCNNNNNNNCEBABE", " CNNNNNNNCEBBBE",
                    "BCF BDB FCEBABE", " MF BBB FM CCC " },
                { "BBB     BBBBBBB", "BCFNNNNNFCB   B", "BH       HBGGGB", "BH       HB   B", "BH       HBGGGB",
                    "BCFNNDNNFCB   B", "BBBBBBBBBBBBBBB" },
                { "BBBIIIIIBBBBBBB", "BCANNNNNACB L N", "BH       HBGGGN", "BHM     MHB L P", "BD       DBGGGN",
                    "BCANNNNNACB L N", "BBBBBBBBBBBBBBB" },
                { "BBB     BBBBBBB", "BCFNNNNNFCB   B", "BH       HBGGGB", "BH       HB   B", "BH       HBGGGB",
                    "BCFNNDNNFCB   B", "BBBBBBBBBBBBBBB" },
                { " MFKKKKKFM BBB ", "BCF     FCBBNBB", " CNNNNNNNC BNB ", "BCNNNNNNNCBBNBB", " CNNNNNNNC BNB ",
                    "BCF     FCBBNBB", " MF     FM BBB " } })
        .addElement('A', ofBlock(LanthItemList.ELECTRODE_CASING, 0))
        .addElement(
            'B',
            buildHatchAdder(MTEBioSynthesizer.class)
                .atLeast(InputBus, OutputBus, Maintenance, Energy, InputHatch, OutputHatch)
                .casingIndex(Casings.HazardShieldedCasing.getTextureId())
                .hint(1)
                .buildAndChain(
                    onElementPass(MTEBioSynthesizer::onCasingAdded, Casings.HazardShieldedCasing.asElement())))
        .addElement('C', Casings.RadiantNaquadahAlloyCasing.asElement())
        .addElement('D', Casings.PBIPipeCasing.asElement())
        .addElement('E', Casings.AdvancedFilterCasing.asElement())
        .addElement('F', Casings.SlickSterileFlocculationCasing.asElement())
        .addElement('G', Casings.ReactiveGasContainmentCasing.asElement())
        .addElement('H', Casings.NaquadriaReinforcedWaterPlantCasing.asElement())
        .addElement('I', Casings.HighEnergyUltravioletEmitterCasing.asElement())
        .addElement('J', Casings.DynamicBioRegulationCasing.asElement())
        .addElement('K', ofFrame(Materials.Adamantium))
        .addElement('L', ofFrame(Materials.Naquadria))
        .addElement('M', ofFrame(Materials.BlackPlutonium))
        .addElement('N', Casings.ChemicalGradeGlass.asElement())
        .addElement(
            'P',
            buildHatchAdder(MTEBioSynthesizer.class).adder(MTEAOUnitBase::addBioHatch)
                .hatchClass(MTEHatchAOInput.class)
                .casingIndex(Casings.HazardShieldedCasing.getTextureId())
                .hint(2)
                .build())
        .build();

    @Override
    public boolean onRunningTick(ItemStack aStack) {
        boolean running = super.onRunningTick(aStack);
        if (running && getBaseMetaTileEntity().isServerSide() && ++growthTicks >= 20) {
            growthTicks = 0;
            growStemCells();
            differentiateStemCells();
        }
        return running;
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);

        // A Crystalline population strengthens while its machine runs; stopping decays it 100x faster
        ArtificialOrganism organism = getAO();
        if (organism == null || !organism.crystalline) {
            crystalAdaptTicks = 0;
        } else if (aBaseMetaTileEntity.isActive()) {
            crystalAdaptTicks = Math.min(crystalAdaptTicks + 1, CRYSTAL_FULL_ADAPT_TICKS);
        } else {
            crystalAdaptTicks = Math.max(0, crystalAdaptTicks - 100);
        }

        if (aBaseMetaTileEntity.isServerSide() && mMachine && aTick % 20 == 0) {
            updateNutrientTankCapacity();
            if (!tryFlushWithProtease()) tryAbsorbInputs();
            if (storedStemCells > 0 && nutrientTank.getFluidAmount() > 0 && mMaxProgresstime <= 0) {
                scheduleRecipeCheck(RecipeCheckReason.IMMEDIATE);
            }
        }
    }

    public int getStructureTier() {
        return structureTier;
    }

    public int getNutrientCapacity() {
        int tier = GTUtility.getTier(getMaxInputVoltage());
        int capacity = tier > VoltageIndex.UV ? NUTRIENT_CAPACITY << (tier - VoltageIndex.UV) : NUTRIENT_CAPACITY;
        ArtificialOrganism organism = getAO();
        return organism != null && organism.crystalline && crystalAdaptTicks >= CRYSTAL_FULL_ADAPT_TICKS ? capacity * 2
            : capacity;
    }

    private void updateNutrientTankCapacity() {
        int capacity = getNutrientCapacity();
        if (nutrientTank.getCapacity() == capacity) return;
        nutrientTank.setCapacity(capacity);
        int excess = nutrientTank.getFluidAmount() - capacity;
        if (excess > 0) nutrientTank.drain(excess, true);
        getBaseMetaTileEntity().markDirty();
    }

    public int getTotalCellCapacity() {
        return nutrientTank.getFluidAmount() / NUTRIENT_PER_CELL;
    }

    public int getStoredNutrientAmount() {
        return nutrientTank.getFluidAmount();
    }

    public int getStoredNutrientType() {
        FluidStack stored = nutrientTank.getFluid();
        if (stored == null) return 0;
        if (stored.getFluid() == Materials.GrowthMediumSterilized.mFluid) return 1;
        if (stored.getFluid() == Materials.PsycofluxSubstrate.mFluid) return 2;
        if (stored.getFluid() == Materials.XenoxeneMedium.mFluid) return 3;
        return 0;
    }

    public int getStoredStemCells() {
        return storedStemCells;
    }

    public int getStoredDifferentiatedCells() {
        return storedDifferentiatedCells;
    }

    public int getDifferentiatedCellTypeId() {
        return differentiatedCellType == null ? -1 : differentiatedCellType.ordinal();
    }

    public static ItemStack getCellIcon(int typeId) {
        DifferentiatedCellType[] types = DifferentiatedCellType.values();
        if (typeId < 0 || typeId >= types.length) typeId = 0;
        return types[typeId].cellItem.get(1);
    }

    public record GrowthSimulation(List<Double> stemCells, List<Double> differentiatedCells, int capacity,
        int seconds) {}

    /** Predicts cell counts per second. */
    public static GrowthSimulation simulateCellGrowth(int initialStemCells, int nutrientAmount, int agents,
        int nutrientType) {
        int capacity = Math.max(0, nutrientAmount) / NUTRIENT_PER_CELL;
        int stemCells = Math.min(Math.max(0, initialStemCells), capacity);
        int differentiatedCells = 0;

        List<Double> stemSeries = new ArrayList<>();
        List<Double> diffSeries = new ArrayList<>();
        addSimulationPoint(stemSeries, diffSeries, stemCells, differentiatedCells);

        int seconds = 0;
        int sampleEvery = 1;
        int lastRecorded = 0;
        while (capacity > 0 && stemCells > 0
            && stemCells + differentiatedCells < capacity
            && seconds < MAX_SIMULATION_SECONDS) {
            seconds++;
            boolean xenoxene = nutrientType == 2;
            if (!xenoxene || seconds % 2 == 1) {
                int room = capacity - stemCells - differentiatedCells;
                double growthRate = nutrientType == 0 ? GROWTH_RATE_STERILE : GROWTH_RATE_PSYCOFLUX;
                int next = (int) Math.round(capacity * Math.pow((double) stemCells / capacity, 1 - growthRate));
                if (next <= stemCells) next = stemCells + 1;
                stemCells += Math.min(next - stemCells, room);
            }
            if (!xenoxene && agents > 0 && stemCells + differentiatedCells < capacity) {
                double fraction = Math
                    .min(MAX_DIFFERENTIATION_FRACTION, (double) agents / nutrientAmount * DIFFERENTIATION_RATE_SCALE);
                int converted = Math.min((int) Math.round(stemCells * fraction), stemCells);
                stemCells -= converted;
                differentiatedCells += converted;
            }
            if (seconds % sampleEvery == 0) {
                addSimulationPoint(stemSeries, diffSeries, stemCells, differentiatedCells);
                lastRecorded = seconds;
            }
            if (stemSeries.size() > SIMULATION_SAMPLE_LIMIT) {
                decimateSimulationSeries(stemSeries, diffSeries);
                sampleEvery *= 2;
            }
        }
        if (lastRecorded != seconds) {
            addSimulationPoint(stemSeries, diffSeries, stemCells, differentiatedCells);
        }
        return new GrowthSimulation(stemSeries, diffSeries, capacity, seconds);
    }

    private static void addSimulationPoint(List<Double> stemSeries, List<Double> diffSeries, int stemCells,
        int differentiatedCells) {
        stemSeries.add((double) stemCells);
        diffSeries.add((double) differentiatedCells);
    }

    private static void decimateSimulationSeries(List<Double> stemSeries, List<Double> diffSeries) {
        for (int i = stemSeries.size() - 1; i >= 0; i--) {
            if (i % 2 == 0) continue;
            stemSeries.remove(i);
            diffSeries.remove(i);
        }
    }

    private void growStemCells() {
        int capacity = getTotalCellCapacity();
        if (capacity <= 0 || storedStemCells <= 0) return;
        int room = capacity - storedStemCells - storedDifferentiatedCells;
        if (room <= 0) return;

        double growthRate;
        int nutrientType = getStoredNutrientType();
        if (nutrientType == 3) {
            xenoxeneGrowthPhase = !xenoxeneGrowthPhase;
            if (!xenoxeneGrowthPhase) return;
            growthRate = GROWTH_RATE_PSYCOFLUX;
        } else if (nutrientType == 1) {
            growthRate = GROWTH_RATE_STERILE;
        } else {
            growthRate = GROWTH_RATE_PSYCOFLUX;
        }
        int next = (int) Math.round(capacity * Math.pow((double) storedStemCells / capacity, 1 - growthRate));
        if (next <= storedStemCells) next = storedStemCells + 1;
        storedStemCells += Math.min(next - storedStemCells, room);
        getBaseMetaTileEntity().markDirty();
    }

    private void differentiateStemCells() {
        if (getStoredNutrientType() == 3) return;
        if (structureTier != 2 || storedStemCells <= 0
            || storedDifferentiatedAgents <= 0
            || differentiatedCellType == null) return;
        if (storedStemCells + storedDifferentiatedCells >= getTotalCellCapacity()) return;
        int nutrient = nutrientTank.getFluidAmount();
        if (nutrient <= 0) return;

        double fraction = Math.min(
            MAX_DIFFERENTIATION_FRACTION,
            (double) storedDifferentiatedAgents / nutrient * DIFFERENTIATION_RATE_SCALE);
        int converted = Math.min((int) Math.round(storedStemCells * fraction), storedStemCells);
        if (converted <= 0) return;

        ArtificialOrganism organism = getAO();
        if (organism == null || organism.getIntelligence() < differentiatedCellType.requiredIntelligence) return;
        int tier = GTUtility.getTier(getMaxInputVoltage());
        int aoCost = (int) Math.round(
            DIFFERENTIATION_AO_COST_PER_SECOND * Math.pow(2, Math.max(0, tier - VoltageIndex.UV))
                * organism.getAOConsumptionMultiplier());
        if (organism.consumeAOs(aoCost) < 0) return;

        storedStemCells -= converted;
        storedDifferentiatedCells += converted;
        getBaseMetaTileEntity().markDirty();
    }

    @Override
    public CheckRecipeResult checkProcessing() {
        if (storedStemCells <= 0 || nutrientTank.getFluidAmount() <= 0
            || storedStemCells + storedDifferentiatedCells >= getTotalCellCapacity()) {
            runningSeconds = 0;
            lEUt = 0;
            return CheckRecipeResultRegistry.NO_RECIPE;
        }

        if (runningSeconds >= SHARD_INTERVAL_SECONDS) {
            if (!consumeUnknownCrystalShard()) {
                lEUt = 0;
                return SimpleCheckRecipeResult.ofFailure("insufficient_mysterious_crystal");
            }
            runningSeconds = 0;
        }
        runningSeconds++;

        mEfficiency = 10000 - (getIdealStatus() - getRepairStatus()) * 1000;
        mEfficiencyIncrease = 10000;
        mMaxProgresstime = 20;
        lEUt = -getMaxInputVoltage();
        mOutputItems = null;
        mOutputFluids = null;
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    private boolean consumeUnknownCrystalShard() {
        ItemStack shard = GTModHandler.getModItem(GalaxySpace.ID, "item.UnknowCrystal", 1, 0);
        if (shard == null) return false;

        for (MTEHatchInputBus bus : GTUtility.filterValidMTEs(mInputBusses)) {
            for (int i = 0; i < bus.getSizeInventory(); i++) {
                ItemStack stack = bus.getStackInSlot(i);
                if (stack == null || !GTUtility.areStacksEqual(stack, shard, true)) continue;
                bus.decrStackSize(i, 1);
                return true;
            }
        }
        return false;
    }

    private static boolean isNutrientFluid(FluidStack stack) {
        return stack != null && (stack.getFluid() == Materials.GrowthMediumSterilized.mFluid
            || stack.getFluid() == Materials.PsycofluxSubstrate.mFluid
            || stack.getFluid() == Materials.XenoxeneMedium.mFluid);
    }

    private boolean isStemCellFor(Fluid nutrient, ItemStack stack) {
        if (ItemList.Circuit_Chip_Stemcell.isStackEqual(stack, false, true)) return true;
        return nutrient == Materials.XenoxeneMedium.mFluid
            && ItemList.Xenoxene_Stemcell.isStackEqual(stack, false, true);
    }

    private void tryAbsorbInputs() {
        if (storedStemCells > 0 || nutrientTank.getFluidAmount() > 0) return;

        Fluid targetFluid = findInputNutrientFluid();
        if (targetFluid == null || countInputStemCells(targetFluid) <= 0) return;

        int fluidRoom = getNutrientCapacity() - nutrientTank.getFluidAmount();
        if (fluidRoom > 0) {
            long drained = depleteInputQuantity(new FluidStack(targetFluid, fluidRoom), false);
            if (drained > 0) nutrientTank.fill(new FluidStack(targetFluid, (int) drained), true);
        }

        int cellRoom = getTotalCellCapacity() - storedStemCells - storedDifferentiatedCells;
        for (MTEHatchInputBus bus : GTUtility.filterValidMTEs(mInputBusses)) {
            for (int i = bus.getSizeInventory() - 1; i >= 0 && cellRoom > 0; i--) {
                ItemStack stack = bus.getStackInSlot(i);
                if (!isStemCellFor(targetFluid, stack)) continue;
                int taken = Math.min(cellRoom, stack.stackSize);
                bus.decrStackSize(i, taken);
                storedStemCells += taken;
                cellRoom -= taken;
            }
            if (cellRoom <= 0) break;
        }

        if (structureTier == 2 && getStoredNutrientType() != 3) {
            if (differentiatedCellType == null) differentiatedCellType = findInputAgentType();
            if (differentiatedCellType != null) {
                int agentCap = Math.max(
                    1,
                    (nutrientTank.getFluidAmount() + NUTRIENT_PER_AGENT_AT_CAP - 1) / NUTRIENT_PER_AGENT_AT_CAP);
                int agentRoom = agentCap - storedDifferentiatedAgents;
                for (MTEHatchInputBus bus : GTUtility.filterValidMTEs(mInputBusses)) {
                    for (int i = bus.getSizeInventory() - 1; i >= 0 && agentRoom > 0; i--) {
                        ItemStack stack = bus.getStackInSlot(i);
                        if (!differentiatedCellType.agentItem.isStackEqual(stack, false, true)) continue;
                        int taken = Math.min(agentRoom, stack.stackSize);
                        bus.decrStackSize(i, taken);
                        storedDifferentiatedAgents += taken;
                        agentRoom -= taken;
                    }
                    if (agentRoom <= 0) break;
                }
            }
        }

        if (storedStemCells > 0 || nutrientTank.getFluidAmount() > 0) {
            runningSeconds = 0;
            getBaseMetaTileEntity().markDirty();
            scheduleRecipeCheck(RecipeCheckReason.IMMEDIATE);
        }
    }

    private Fluid findInputNutrientFluid() {
        if (hasStoredFluid(Materials.XenoxeneMedium.mFluid, 1)) return Materials.XenoxeneMedium.mFluid;
        if (hasStoredFluid(Materials.PsycofluxSubstrate.mFluid, 1)) return Materials.PsycofluxSubstrate.mFluid;
        if (hasStoredFluid(Materials.GrowthMediumSterilized.mFluid, 1)) return Materials.GrowthMediumSterilized.mFluid;
        return null;
    }

    private boolean hasStoredFluid(Fluid fluid, int amount) {
        return depleteInputQuantity(new FluidStack(fluid, amount), true) >= amount;
    }

    private int countInputStemCells(Fluid nutrient) {
        int count = 0;
        for (MTEHatchInputBus bus : GTUtility.filterValidMTEs(mInputBusses)) {
            for (int i = 0; i < bus.getSizeInventory(); i++) {
                ItemStack stack = bus.getStackInSlot(i);
                if (isStemCellFor(nutrient, stack)) count += stack.stackSize;
            }
        }
        return count;
    }

    private DifferentiatedCellType findInputAgentType() {
        for (DifferentiatedCellType type : DifferentiatedCellType.values()) {
            for (MTEHatchInputBus bus : GTUtility.filterValidMTEs(mInputBusses)) {
                for (int i = 0; i < bus.getSizeInventory(); i++) {
                    if (type.agentItem.isStackEqual(bus.getStackInSlot(i), false, true)) return type;
                }
            }
        }
        return null;
    }

    private boolean tryFlushWithProtease() {
        if (storedStemCells <= 0 && storedDifferentiatedCells <= 0
            && storedDifferentiatedAgents <= 0
            && nutrientTank.getFluidAmount() <= 0) return false;
        Fluid protease = FluidRegistry.getFluid(ACTIVATED_PROTEASE);
        if (protease == null) return false;

        FluidStack request = new FluidStack(protease, PROTEASE_FLUSH_AMOUNT);
        if (depleteInputQuantity(request, true) < PROTEASE_FLUSH_AMOUNT) return false;
        depleteInputQuantity(request, false);

        ItemList stemCellItem = getStoredNutrientType() == 3 ? ItemList.Xenoxene_Stemcell
            : ItemList.Circuit_Chip_Stemcell;
        if (storedStemCells > 0) {
            ItemStack cells = GTUtility.copyAmountUnsafe(storedStemCells, stemCellItem.get(1));
            if (cells != null) {
                addOutputPartial(cells);
                storedStemCells = Math.max(0, cells.stackSize);
            }
        }
        if (storedDifferentiatedCells > 0) {
            DifferentiatedCellType type = differentiatedCellType == null ? DifferentiatedCellType.values()[0]
                : differentiatedCellType;
            ItemStack cells = GTUtility.copyAmountUnsafe(storedDifferentiatedCells, type.cellItem.get(1));
            if (cells != null) {
                addOutputPartial(cells);
                storedDifferentiatedCells = Math.max(0, cells.stackSize);
            }
        }
        storedDifferentiatedAgents = 0;
        differentiatedCellType = null;
        nutrientTank.setFluid(null);
        runningSeconds = 0;
        mMaxProgresstime = 0;
        mProgresstime = 0;
        lEUt = 0;
        getBaseMetaTileEntity().markDirty();
        return true;
    }

    public MTEBioSynthesizer(final int aID, final String aName, final String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEBioSynthesizer(String aName) {
        super(aName);
    }

    @Override
    public IStructureDefinition<MTEBioSynthesizer> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public boolean isCorrectMachinePart(ItemStack aStack) {
        return true;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEBioSynthesizer(this.mName);
    }

    @Override
    protected boolean forceUseMui2() {
        return true;
    }

    @Override
    public GTGuiTheme getGuiTheme() {
        return GTGuiThemes.ORGANIC;
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<MTEBioSynthesizer> getGui() {
        return new MTEBioSynthesizerGui(this);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        ITexture[] rTexture;
        if (side == aFacing) {
            if (aActive) {
                rTexture = new ITexture[] {
                    Textures.BlockIcons.getCasingTextureForId(Casings.HazardShieldedCasing.getTextureId()),
                    TextureFactory.builder()
                        .addIcon(OVERLAY_FRONT_MULTI_CANNER_ACTIVE)
                        .extFacing()
                        .build(),
                    TextureFactory.builder()
                        .addIcon(OVERLAY_FRONT_MULTI_CANNER_ACTIVE_GLOW)
                        .extFacing()
                        .glow()
                        .build() };
            } else {
                rTexture = new ITexture[] {
                    Textures.BlockIcons.getCasingTextureForId(Casings.HazardShieldedCasing.getTextureId()),
                    TextureFactory.builder()
                        .addIcon(OVERLAY_FRONT_MULTI_CANNER)
                        .extFacing()
                        .build(),
                    TextureFactory.builder()
                        .addIcon(OVERLAY_FRONT_MULTI_CANNER_GLOW)
                        .extFacing()
                        .glow()
                        .build() };
            }
        } else {
            rTexture = new ITexture[] {
                Textures.BlockIcons.getCasingTextureForId(Casings.HazardShieldedCasing.getTextureId()) };
        }
        return rTexture;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType("Bio Synthesizer")
            .addInfo("Cultures stem cells and differentiates them into specialized cells")
            .addSeparator()
            .addInfo(
                "In initiation, absorbs " + coloredText("stem cells", NAME_COLOR)
                    + " and one kind of "
                    + coloredText("nutrient fluid", NAME_COLOR)
                    + " when both are present")
            .addInfo(
                "Accepts " + coloredText("Sterilized Growth Medium", MISC_COLOR)
                    + ", "
                    + coloredText("Psycoflux Regenerative Substrate", MISC_COLOR)
                    + ", or "
                    + coloredText("Xenoxene Medium", MISC_COLOR))
            .addInfo(
                "Nutrient capacity: " + coloredText(formatNumber(NUTRIENT_CAPACITY) + " L", AMOUNT_COLOR)
                    + ", doubled per energy hatch tier above "
                    + coloredText("UV", TIER_COLOR))
            .addInfo(
                coloredText("Crystalline", NAME_COLOR) + " AOs double the nutrient capacity after an hour of "
                    + "continuous running")
            .addInfo("Total cell capacity: " + coloredText("current nutrient / " + NUTRIENT_PER_CELL, AMOUNT_COLOR))
            .addInfo("Stem cells and differentiated cells share this capacity")
            .addInfo("Nutrient is " + coloredText("not consumed in the machine", NOTE_COLOR))
            .addInfo("The machine uses " + coloredText("1A", AMP_COLOR) + " at the input voltage")
            .addInfo(
                "Consumes one " + coloredText("Unknown Crystal Shard", MISC_COLOR)
                    + " every "
                    + coloredText(SHARD_INTERVAL_SECONDS + " s", TIME_COLOR))
            .addInfo(
                "Stem cells grow while running: Each second, stem cells will be multiplied by "
                    + coloredText("(stemcells before / capacity) ^ (1 - growth rate)", AMOUNT_COLOR))
            .addInfo(
                "Growth rate equals to " + coloredText("1.2%/s", SPEED_COLOR)
                    + " with Growth Medium, "
                    + coloredText("1.5%/s", SPEED_COLOR)
                    + " with Psycoflux Regenerative Substrate")
            .addInfo(
                coloredText("Xenoxene Medium", MISC_COLOR) + " grows "
                    + coloredText("Xenoxene Stemcells", NAME_COLOR)
                    + " at half the Psycoflux growth speed (one growth tick every 2 seconds)")
            .addSeparator()
            .addInfo(
                "Tier 2 annex and AO Receiver Hatch are required for " + coloredText("differentiation", MECHANIC_COLOR))
            .addInfo("Absorbs a " + coloredText("differentiation agent", MISC_COLOR) + " during the initial absorption")
            .addInfo(
                "Each cycle, a certain ratio of stemcells are differentiated based on the "
                    + coloredText("agent : nutrient", NAME_COLOR)
                    + " ratio")
            .addInfo(
                "  1:" + coloredText(formatNumber(NUTRIENT_CAPACITY) + " L", AMOUNT_COLOR)
                    + " = "
                    + coloredText("1%/s", SPEED_COLOR)
                    + ", capped at "
                    + coloredText((int) (MAX_DIFFERENTIATION_FRACTION * 100) + "%/s", SPEED_COLOR)
                    + " (1:"
                    + coloredText(formatNumber(NUTRIENT_PER_AGENT_AT_CAP) + " L", AMOUNT_COLOR)
                    + ")")
            .addInfo("Differentiation happens after stemcell growth")
            .addInfo("Differentiated cells are stored separately and " + coloredText("never grow", NOTE_COLOR))
            .addInfo(
                "Requires " + coloredText("AO Intelligence 4", AMOUNT_COLOR)
                    + " (neural, glial) or "
                    + coloredText("10", AMOUNT_COLOR)
                    + " (muscle, fibroblast)")
            .addInfo(
                "Consumes " + coloredText(DIFFERENTIATION_AO_COST_PER_SECOND + " AOs/s at UV", EU_USAGE_COLOR)
                    + ", doubled per tier above UV, while differentiating")
            .addSeparator()
            .addInfo(
                "Flush: supply " + coloredText(formatNumber(PROTEASE_FLUSH_AMOUNT) + " L", AMOUNT_COLOR)
                    + " of "
                    + coloredText("Activated Protease", MISC_COLOR))
            .addInfo("Ejects all stored cells and clears the nutrient and differentiation agent")
            .addInfo("Use it to stop the batch or to switch the " + coloredText("differentiated cell type", NAME_COLOR))
            .addSeparator()
            .beginStructureBlock(15, 7, 7, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_2nd_layer"))
            .addInputBus("Any Hazard-Shielded Casing", 1)
            .addOutputBus("Any Hazard-Shielded Casing", 1)
            .addInputHatch("Any Hazard-Shielded Casing", 1)
            .addOutputHatch("Any Hazard-Shielded Casing", 1)
            .addEnergyHatch("Any Hazard-Shielded Casing", 1)
            .addMaintenanceHatch("Any Hazard-Shielded Casing", 1)
            .addMiscHatch("1", "AO Receiver Hatch", "Right side face centre of the Tier 2 structure", 2)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.One") + " (11x7x6)")
            .addCasingInfoExactly("Hazard-Shielded Casing", 106, false)
            .addCasingInfoExactly("Chemical-Grade Glass", 71, false)
            .addCasingInfoExactly("Radiant Naquadah Alloy Casing", 32, false)
            .addCasingInfoExactly("Slick Sterile Flocculation Casing", 24, false)
            .addCasingInfoExactly("Naquadria-Reinforced Water Plant Casing", 16, false)
            .addCasingInfoExactly("Netherite Frame", 10, false)
            .addCasingInfoExactly("Black Plutonium Frame", 10, false)
            .addCasingInfoExactly("High-Energy Ultraviolet Emitter Casing", 5, false)
            .addCasingInfoExactly("Electrode Casing", 4, false)
            .addCasingInfoExactly("PBI Pipe Casing", 4, false)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.Two") + " (15x7x7, includes Tier 1)")
            .addCasingInfoExactly("Hazard-Shielded Casing", 168, false)
            .addCasingInfoExactly("Chemical-Grade Glass", 94, false)
            .addCasingInfoExactly("Radiant Naquadah Alloy Casing", 50, false)
            .addCasingInfoExactly("Slick Sterile Flocculation Casing", 38, false)
            .addCasingInfoExactly("Reactive Gas Containment Casing", 18, false)
            .addCasingInfoExactly("Naquadria-Reinforced Water Plant Casing", 16, false)
            .addCasingInfoExactly("Advanced Filter Casing", 10, false)
            .addCasingInfoExactly("Netherite Frame", 10, false)
            .addCasingInfoExactly("Black Plutonium Frame", 10, false)
            .addCasingInfoExactly("Electrode Casing", 7, false)
            .addCasingInfoExactly("High-Energy Ultraviolet Emitter Casing", 5, false)
            .addCasingInfoExactly("Dynamic Bio Regulation Casing", 5, false)
            .addCasingInfoExactly("PBI Pipe Casing", 5, false)
            .addCasingInfoExactly("Naquadria Frame", 3, false)
            .toolTipFinisher("GregTech");
        return tt;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        if (stackSize.stackSize == 1) {
            buildPiece(STRUCTURE_TIER_1, stackSize, hintsOnly, 5, 5, 0);
        } else {
            buildPiece(STRUCTURE_TIER_2, stackSize, hintsOnly, 5, 5, 1);
        }
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        // A partially built T2 is already a valid T1, so keep building the annex until tier 2 is reached.
        if (mMachine && (stackSize.stackSize < 2 || structureTier >= 2)) return -1;
        if (stackSize.stackSize == 1) {
            return survivalBuildPiece(STRUCTURE_TIER_1, stackSize, 5, 5, 0, elementBudget, env, false, true);
        }
        return survivalBuildPiece(STRUCTURE_TIER_2, stackSize, 5, 5, 1, elementBudget, env, false, true);
    }

    private int mCasingAmount;

    private void onCasingAdded() {
        mCasingAmount++;
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        clearHatches();
        mCasingAmount = 0;
        structureTier = 0;

        if (checkPiece(STRUCTURE_TIER_2, 5, 5, 1, null)) {
            structureTier = 2;
        } else {
            clearHatches();
            mCasingAmount = 0;
            if (!checkPiece(STRUCTURE_TIER_1, 5, 5, 0, errors)) return;
            structureTier = 1;
        }

        checkHasInputBus(errors);
        checkHasInputHatch(errors);
        checkHasOutputBus(errors);
        nutrientTank.setCapacity(getNutrientCapacity());
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.bioSynthesizerRecipes;
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setLong("crystalAdaptTicks", crystalAdaptTicks);
        aNBT.setBoolean("xenoxeneGrowthPhase", xenoxeneGrowthPhase);
        aNBT.setInteger("structureTier", structureTier);
        aNBT.setInteger("storedStemCells", storedStemCells);
        aNBT.setInteger("storedDifferentiatedCells", storedDifferentiatedCells);
        aNBT.setInteger("storedDifferentiatedAgents", storedDifferentiatedAgents);
        aNBT.setString("differentiatedCellType", differentiatedCellType == null ? "" : differentiatedCellType.name());
        aNBT.setInteger("runningSeconds", runningSeconds);
        if (nutrientTank.getFluid() != null) {
            aNBT.setTag(
                "nutrientTank",
                nutrientTank.getFluid()
                    .writeToNBT(new NBTTagCompound()));
        }
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        crystalAdaptTicks = aNBT.getLong("crystalAdaptTicks");
        xenoxeneGrowthPhase = aNBT.getBoolean("xenoxeneGrowthPhase");
        structureTier = aNBT.getInteger("structureTier");
        storedStemCells = aNBT.getInteger("storedStemCells");
        storedDifferentiatedCells = aNBT.getInteger("storedDifferentiatedCells");
        storedDifferentiatedAgents = aNBT.getInteger("storedDifferentiatedAgents");
        differentiatedCellType = DifferentiatedCellType.byName(aNBT.getString("differentiatedCellType"));
        if (differentiatedCellType == null && storedDifferentiatedCells > 0) {
            differentiatedCellType = DifferentiatedCellType.values()[0];
        }
        runningSeconds = aNBT.getInteger("runningSeconds");
        nutrientTank.setCapacity(getNutrientCapacity());
        if (aNBT.hasKey("nutrientTank")) {
            nutrientTank.setFluid(FluidStack.loadFluidStackFromNBT(aNBT.getCompoundTag("nutrientTank")));
        }
    }

    @Override
    public int getMaxEfficiency(ItemStack aStack) {
        return 10000;
    }

    @Override
    public int getDamageToComponent(ItemStack aStack) {
        return 0;
    }

    @Override
    public boolean explodesOnComponentBreak(ItemStack aStack) {
        return false;
    }

    @Override
    protected void setProcessingLogicPower(ProcessingLogic logic) {
        logic.setAvailableVoltage(GTUtility.roundUpVoltage(this.getMaxInputVoltage()));
        logic.setAvailableAmperage(1L);
    }

}
