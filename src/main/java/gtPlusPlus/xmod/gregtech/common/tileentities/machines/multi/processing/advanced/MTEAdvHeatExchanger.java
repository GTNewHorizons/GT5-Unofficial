package gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.processing.advanced;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofFrame;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.ruling_0.materiallib.api.MaterialLibAPI;

import gregtech.api.casing.Casings;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.material.MaterialUtils;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.registries.LHECoolantRegistry;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTLog;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.IGTHatchAdder;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.items.ItemIntegratedCircuit;
import gregtech.common.tileentities.machines.IRecipeProcessingAwareHatch;
import gregtech.common.tileentities.machines.MTEHatchInputME;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;

@IMetaTileEntity.SkipGenerateDescription
public class MTEAdvHeatExchanger extends MTEExtendedPowerMultiBlockBase<MTEAdvHeatExchanger>
    implements ISurvivalConstructable, ICasingTextureProvider {

    // spotless:off
    private static final String[][] structure = {
        { " AAA ", "ACCCA", "ACCCA", "ACCCA", " AAA " },
        { " AAA ", "APPPA", "APPPA", "APPPA", " AAA " },
        { " AAA ", "APPPA", "APPPA", "APPPA", " AAA " },
        { " AAA ", "APPPA", "APPPA", "APPPA", " AAA " },
        { " AAA ", "APPPA", "APPPA", "APPPA", " AAA " },
        { " A~A ", "APPPA", "APPPA", "APPPA", " AAA " },
        { " BBB ", "BHHHB", "BHHHB", "BHHHB", " BBB " },
        { " F F ", "F   F", "     ", "F   F", " F F " },
        { " F F ", "F   F", "     ", "F   F", " F F " }, };
    // spotless:on`
    private static final String STRUCTURE_PIECE_MAIN = "main";

    private static final IStructureDefinition<MTEAdvHeatExchanger> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEAdvHeatExchanger>builder()
        .addShape(STRUCTURE_PIECE_MAIN, transpose(structure))
        .addElement('P', Casings.TungstensteelPipeCasing.asElement())
        .addElement('F', ofFrame(Materials.Talonite))
        .addElement(
            'C',
            ofChain(
                buildHatchAdder(MTEAdvHeatExchanger.class).atLeast(AdvHEHatches.ColdOutputHatch)
                    .hint(3)
                    .casingIndex(Casings.ReinforcedHeatExchangerCasing.textureId)
                    .build(),
                onElementPass(t -> t.casingAmount++, Casings.ReinforcedHeatExchangerCasing.asElement())))
        .addElement(
            'H',
            ofChain(
                buildHatchAdder(MTEAdvHeatExchanger.class).atLeast(AdvHEHatches.HotInputHatch)
                    .hint(2)
                    .casingIndex(Casings.ReinforcedHeatExchangerCasing.textureId)
                    .build(),
                onElementPass(t -> t.casingAmount++, Casings.ReinforcedHeatExchangerCasing.asElement())))
        .addElement(
            'B',
            ofChain(
                buildHatchAdder(MTEAdvHeatExchanger.class).atLeast(InputHatch, OutputHatch, Maintenance)
                    .hint(1)
                    .casingIndex(Casings.ReinforcedHeatExchangerCasing.textureId)
                    .build(),
                onElementPass(t -> t.casingAmount++, Casings.ReinforcedHeatExchangerCasing.asElement())))
        .addElement(
            'A',
            ofChain(onElementPass(t -> t.casingAmount++, Casings.ReinforcedHeatExchangerCasing.asElement())))
        .build();
    public static float PENALTY_PER_CONFIG = 0.015f; // penalize 1.5% efficiency per circuitry level (1-24)
    private static final int BASE_SH_THRESHOLD = 128000; // L per second, scaled by the coolant
    private static final int SH_THRESHOLD_REDUCTION_PER_CONFIG = 4800; // L per second per circuitry level (1-24)
    private static final float BASE_STEAM_MULTIPLIER = 20f; // scaled by the coolant
    private static final int MIN_CIRCUIT_CONFIG = 1; // circuit level without penalty or threshold reduction

    private MTEHatchInput hotFluidInputHatch;
    private MTEHatchOutput coldFluidOutputHatch;
    private boolean superheated = false;
    private float water;
    private int casingAmount;

    public MTEAdvHeatExchanger(int id, String langKey, String regionalName) {
        super(id, langKey, regionalName);
    }

    public MTEAdvHeatExchanger(String langKey) {
        super(langKey);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        final ImmutableMap.Builder<String, Object> vars = ImmutableMap.builder();
        vars.put("threshold_reduction", 100.0 * SH_THRESHOLD_REDUCTION_PER_CONFIG / BASE_SH_THRESHOLD)
            .put("steam_penalty", 100.0 * PENALTY_PER_CONFIG)
            .put("min_circuit", MIN_CIRCUIT_CONFIG);
        putCoolantVars(vars, "lava", "lava");
        putCoolantVars(vars, "coolant", "ic2hotcoolant");
        putCoolantVars(vars, "salt", LHECoolantRegistry.solarSaltHotName());
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.extra_large_heat_exchanger"))
            .addMarkdown(new ResourceLocation("gregtech", "advanced-heat-exchanger"), vars.build())
            .beginStructureBlock(5, 9, 5, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_4th_layer"))
            .addCasing("90-96", Casings.ReinforcedHeatExchangerCasing.getLocalizedName(), false)
            .addCasing("45", Casings.TungstensteelPipeCasing.getLocalizedName(), false)
            .addCasing(
                "16",
                OrePrefixes.frameGt.getLocalizedNameForItem(MaterialUtils.internalName(Materials.Talonite)),
                false)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_edge_casing"), 1)
            .addInputHatch(
                "2+",
                StatCollector.translateToLocal("gt.mbtt.structure.advanced_heat_exchanger_input_hatch"),
                1,
                2)
            .addOutputHatch(
                "2+",
                StatCollector.translateToLocal("gt.mbtt.structure.advanced_heat_exchanger_output_hatch"),
                1,
                3)
            .toolTipFinisher();
        return tt;
    }

    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        superheated = nbt.getBoolean("superheated");
        super.loadNBTData(nbt);
    }

    @Override
    public void saveNBTData(NBTTagCompound nbt) {
        nbt.setBoolean("superheated", superheated);
        super.saveNBTData(nbt);
    }

    @Override
    public boolean supportsPowerPanel() {
        return false;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean active, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            facing,
            active,
            TexturesGtBlock.oMCAAdvancedHeatExchanger,
            TexturesGtBlock.oMCAAdvancedHeatExchangerGlow,
            TexturesGtBlock.oMCAAdvancedHeatExchangerActive,
            TexturesGtBlock.oMCAAdvancedHeatExchangerActiveGlow);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.ReinforcedHeatExchangerCasing.getCasingTexture();
    }

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        return (d, r, f) -> !r.isUpsideDown() && !f.isVerticallyFliped();
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        FluidStack hotFluid = null;
        if (hotFluidInputHatch instanceof MTEHatchInputME inputME) {
            FluidStack[] fluids = inputME.getStoredFluids();
            if (fluids.length > 0) {
                hotFluid = fluids[0];
            }
        } else {
            hotFluid = hotFluidInputHatch.getFluid();
        }
        if (hotFluid == null) return CheckRecipeResultRegistry.SUCCESSFUL;

        int fluidAmountToConsume = hotFluid.amount; // how much fluid is in hatch

        // The XL LHE works as fast as 32 regular LHEs. These are the comments from the original LHE,
        // with changes where the values needed to change for the 32x speed multiplier
        int superheatedThreshold = BASE_SH_THRESHOLD; // default: must have 4000L -> 128000L per second to generate
        // superheated steam
        float efficiency = 1f; // default: operate at 100% efficiency with no integrated circuitry
        float steamOutputMultiplier = BASE_STEAM_MULTIPLIER; // default: multiply output by 4 * 10 (boosted x5)
        float penalty = 0.0f; // penalty to apply to output based on circuitry level (1-24).

        // Do we have an integrated circuit with a valid configuration?
        if (mInventory[1] != null && mInventory[1].getUnlocalizedName()
            .startsWith("gt.integrated_circuit")) {
            int circuit_config = mInventory[1].getItemDamage();
            if (circuit_config >= MIN_CIRCUIT_CONFIG && circuit_config <= ItemIntegratedCircuit.MAX_CIRCUIT_NUMBER) {
                // If so, apply the penalty and reduced threshold.
                penalty = (circuit_config - MIN_CIRCUIT_CONFIG) * PENALTY_PER_CONFIG;
                superheatedThreshold -= (SH_THRESHOLD_REDUCTION_PER_CONFIG * (circuit_config - MIN_CIRCUIT_CONFIG));
            }
        }

        efficiency -= penalty;

        var coolant = LHECoolantRegistry.getCoolant(hotFluid.getFluid());
        if (coolant == null) return CheckRecipeResultRegistry.NO_RECIPE;

        steamOutputMultiplier *= coolant.steamMultiplier;
        superheatedThreshold *= coolant.superheatedThreshold;

        // set the internal superheated flag if we have enough hot fluid. Used in the onRunningTick method.
        this.superheated = fluidAmountToConsume >= superheatedThreshold;

        // Don't consume too much hot fluid per second, maximum is 2x SH threshold.
        fluidAmountToConsume = Math.min(fluidAmountToConsume, superheatedThreshold * 2);
        // the 3-arg drain will work on both normal hatch and ME hatch
        hotFluidInputHatch
            .drain(ForgeDirection.UNKNOWN, new FluidStack(hotFluid.getFluid(), fluidAmountToConsume), true);
        coldFluidOutputHatch.fill(coolant.getColdFluid(fluidAmountToConsume), true);

        this.mMaxProgresstime = 20;
        this.lEUt = (long) (fluidAmountToConsume * steamOutputMultiplier * efficiency);
        this.mEfficiencyIncrease = 80;

        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    private int useWater(float input) {
        water = water + input;
        int usage = (int) water;
        water = water - usage;
        return usage;
    }

    @Override
    public boolean onRunningTick(ItemStack stack) {
        if (this.lEUt <= 0) return true;
        int generatedEU = (int) (this.lEUt * 2L * this.mEfficiency / 10000L); // APPROXIMATELY how much steam to
        // generate.
        if (generatedEU <= 0) return true;
        if (superheated) generatedEU /= 2; // We produce half as much superheated steam if necessary

        int distilledConsumed = useWater(generatedEU / 160f); // how much distilled water to consume
        // generatedEU = distilledConsumed * 160; // EXACTLY how much steam to generate, producing a perfect
        // 1:160 ratio with distilled water consumption

        FluidStack distilledStack = GTModHandler.getDistilledWater(distilledConsumed);
        startRecipeProcessing();
        // Consume the distilled water
        if (depleteInput(distilledStack)) {
            if (superheated) {
                addOutputPartial(FluidRegistry.getFluidStack("ic2superheatedsteam", generatedEU)); // Generate
                                                                                                   // superheated steam
            } else {
                addOutputPartial(MaterialLibAPI.getFluidStack(Materials.Steam, FluidShapes.fluidGas, generatedEU));
            }
        } else {
            GTLog.writeExplosionLog(this, "had no more Distilled water!");
            explodeMultiblock(); // Generate crater
        }
        endRecipeProcessing();
        return true;
    }

    @Override
    public IStructureDefinition<MTEAdvHeatExchanger> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void checkMachine(IGregTechTileEntity igte, ItemStack stack, List<StructureError> errors) {
        coldFluidOutputHatch = null;
        hotFluidInputHatch = null;
        casingAmount = 0;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 2, 5, 0, errors)) return;
        checkCasingMin(errors, casingAmount, 90);
        checkHasMaintenanceHatch(errors);
        if (coldFluidOutputHatch == null) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.wwxl_missing_cold_fluid_hatch"));
        }
        if (hotFluidInputHatch == null) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.wwxl_missing_hot_fluid_hatch"));
        }
        checkHasInputHatch(errors);
        checkHasOutputHatch(errors);
    }

    public boolean addColdFluidOutputToMachineList(IGregTechTileEntity igte, int baseCasingIndex) {
        if (igte == null || !(igte.getMetaTileEntity() instanceof MTEHatchOutput hatch)) return false;
        addIfSmartInput(hatch);
        hatch.updateTexture(baseCasingIndex);
        coldFluidOutputHatch = hatch;
        return true;
    }

    public boolean addHotFluidInputToMachineList(IGregTechTileEntity igte, int baseCasingIndex) {
        if (igte == null || !(igte.getMetaTileEntity() instanceof MTEHatchInput hatch)) return false;
        addIfSmartInput(hatch);
        hatch.updateTexture(baseCasingIndex);
        hatch.mRecipeMap = getRecipeMap();
        hotFluidInputHatch = hatch;
        return true;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity igte) {
        return new MTEAdvHeatExchanger(this.mName);
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 2, 5, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 2, 5, 0, elementBudget, env, false, true);
    }

    private static void putCoolantVars(ImmutableMap.Builder<String, Object> vars, String prefix, String hotFluid) {
        // Same math as checkProcessing() at full efficiency without a circuit
        LHECoolantRegistry.LHECoolantInfo coolant = LHECoolantRegistry.getCoolant(hotFluid);
        int threshold = (int) (BASE_SH_THRESHOLD * coolant.superheatedThreshold);
        int maxInput = threshold * 2;
        vars.put(prefix + "_threshold", threshold)
            .put(prefix + "_max_input", maxInput)
            .put(prefix + "_max_output", (int) (maxInput * BASE_STEAM_MULTIPLIER * coolant.steamMultiplier));
    }

    @Override
    public int getMaxParallelRecipes() {
        return 0;
    }

    @Override
    public void startRecipeProcessing() {
        super.startRecipeProcessing();
        if (hotFluidInputHatch instanceof IRecipeProcessingAwareHatch aware && hotFluidInputHatch.isValid()) {
            aware.startRecipeProcessing();
        }
    }

    @Override
    public void endRecipeProcessing() {
        super.endRecipeProcessing();
        if (hotFluidInputHatch instanceof IRecipeProcessingAwareHatch aware && hotFluidInputHatch.isValid()) {
            aware.endRecipeProcessing(this);
        }
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    private enum AdvHEHatches implements IHatchElement<MTEAdvHeatExchanger> {

        HotInputHatch("GT5U.MBTT.InputHatch", MTEAdvHeatExchanger::addHotFluidInputToMachineList, MTEHatchInput.class) {

            @Override
            public long count(MTEAdvHeatExchanger t) {
                if (t.hotFluidInputHatch == null) return 0;
                return 1;
            }
        },
        ColdOutputHatch("GT5U.MBTT.OutputHatch", MTEAdvHeatExchanger::addColdFluidOutputToMachineList,
            MTEHatchOutput.class) {

            @Override
            public long count(MTEAdvHeatExchanger t) {
                if (t.coldFluidOutputHatch == null) return 0;
                return 1;
            }
        };

        private final String name;
        private final List<Class<? extends IMetaTileEntity>> mteClasses;
        private final IGTHatchAdder<MTEAdvHeatExchanger> adder;

        @SafeVarargs
        AdvHEHatches(String name, IGTHatchAdder<MTEAdvHeatExchanger> adder,
            Class<? extends IMetaTileEntity>... mteClasses) {
            this.name = name;
            this.mteClasses = Collections.unmodifiableList(Arrays.asList(mteClasses));
            this.adder = adder;
        }

        @Override
        public List<? extends Class<? extends IMetaTileEntity>> mteClasses() {
            return mteClasses;
        }

        @Override
        public IGTHatchAdder<? super MTEAdvHeatExchanger> adder() {
            return adder;
        }

        @Override
        public String getDisplayName() {
            return StatCollector.translateToLocal(name);
        }

        @Override
        public String getDescriptionLangKey() {
            return name;
        }
    }
}
