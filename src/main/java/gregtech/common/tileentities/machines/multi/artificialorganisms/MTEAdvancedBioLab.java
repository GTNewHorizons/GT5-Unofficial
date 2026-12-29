package gregtech.common.tileentities.machines.multi.artificialorganisms;

import static bartworks.API.recipe.BartWorksRecipeMaps.bioLabRecipes;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_CANNER;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_CANNER_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_CANNER_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_CANNER_GLOW;
import static gregtech.api.objects.XSTR.XSTR_INSTANCE;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.GTStructureUtility.ofSheetMetal;
import static gregtech.api.util.tooltip.TooltipHelper.AMOUNT_COLOR;
import static gregtech.api.util.tooltip.TooltipHelper.AMP_COLOR;
import static gregtech.api.util.tooltip.TooltipHelper.MISC_COLOR;
import static gregtech.api.util.tooltip.TooltipHelper.SPEED_COLOR;
import static gregtech.api.util.tooltip.TooltipHelper.coloredText;

import java.util.Arrays;

import javax.annotation.Nonnull;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import bartworks.common.items.ItemLabModule;
import bartworks.util.BioLabModuleRecipe;
import goodgenerator.items.GGMaterial;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Textures;
import gregtech.api.factory.artificialorganisms.MTEHatchAOInput;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.objects.ArtificialOrganism;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.ParallelHelper;
import gregtech.api.util.shutdown.SimpleShutDownReason;
import gtnhlanth.common.register.LanthItemList;

public class MTEAdvancedBioLab extends MTEAOUnitBase<MTEAdvancedBioLab> implements ISurvivalConstructable {

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final int CHANCE_MULTIPLIER = 3;
    private static final int AO_PER_SECOND = 500;
    private static final int AO_PER_TICK = AO_PER_SECOND / 20;
    private boolean consumingAO;
    private static final IStructureDefinition<MTEAdvancedBioLab> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEAdvancedBioLab>builder()
        .addShape(
            STRUCTURE_PIECE_MAIN,
            // spotless:off
            new String[][]{
                {"  J     J  ",
                " DJ     JD ",
                "  J DDD J  ",
                "  J DDD J  ",
                "  JD   DJ  ",
                "  JD   DJ  ",
                "  JD   DJ  ",
                " DJ KKK JD "
            },{
                " J  KKK  J ",
                "DDD GGG DDD",
                " E FGGGF E ",
                " L FGGGF L ",
                " L F   F L ",
                " L F   F L ",
                " E F   F E ",
                "DDD EEE DDD"
            },{
                "J A     A J",
                "JDADMMMDADJ",
                "J A     A J",
                "J A     A J",
                "J A     A J",
                "J A     A J",
                "J A     A J",
                "JDDEEEEEDDJ"
            },{
                "    EEE    ",
                "  DDKKKDD  ",
                " F       F ",
                " F       F ",
                " F       F ",
                " F  D~D  F ",
                " F  DDD  F ",
                "  EECECEE  "
            },{
                " K EE EE K ",
                " GMK H KMG ",
                "DG   L   GD",
                "DG   L   GD",
                "DG   L   GD",
                "DG  DLD  GD",
                "DG JDDDJ GD",
                "KGECCHCCEGK"
            },{
                " K E   E K ",
                " GMKHHHKMG ",
                "DL  LLL  LD",
                "DL  LLL  LD",
                "DL  LLL  LD",
                "DL  LLL  LD",
                "DDDDDBDDDDD",
                "KGEEHHHEEGK"
            },{
                " K EE EE K ",
                " GMK H KMG ",
                "DG   L   GD",
                "DG   L   GD",
                "DG   L   GD",
                "DG   L   GD",
                "DG J L J GD",
                "KGECCHCCEGK"
            },{
                "    EEE    ",
                "  DDKKKDD  ",
                " F       F ",
                " F       F ",
                " F       F ",
                " F       F ",
                " F  JJJ  F ",
                "  EECECEE  "
            },{
                "J A     A J",
                "JDADMMMDADJ",
                "J A KHK A J",
                "J A K K A J",
                "J A KHK A J",
                "J A K K A J",
                "J A KHK A J",
                "JDDEEEEEDDJ"
            },{
                " J  KKK  J ",
                "DDD GGG DDD",
                " E FGNGF E ",
                " L FGLGF L ",
                " L FGNGF L ",
                " L FGLGF L ",
                " E FGNGF E ",
                "DDD GGG DDD"
            },{
                "  J     J  ",
                " DJ     JD ",
                "  J DDD J  ",
                "  J DDD J  ",
                "  J DDD J  ",
                "  J DDD J  ",
                "  J DDD J  ",
                " DJ KKK JD "
            }}
            // spotless:on
        )
        .addElement('A', ofSheetMetal(GGMaterial.tairitsu))
        .addElement('B', ofBlock(LanthItemList.ELECTRODE_CASING, 0))
        .addElement('C', Casings.ProcessorMachineCasing.asElement())
        .addElement(
            'D',
            ofChain(
                buildHatchAdder(MTEAdvancedBioLab.class).adder(MTEAOUnitBase::addBioHatch)
                    .hatchClass(MTEHatchAOInput.class)
                    .shouldReject(t -> !(t.bioHatch == null))
                    .casingIndex(Casings.HazardShieldedCasing.getTextureId())
                    .hint(2)
                    .buildAndChain(
                        onElementPass(MTEAdvancedBioLab::onCasingAdded, Casings.HazardShieldedCasing.asElement())),
                buildHatchAdder(MTEAdvancedBioLab.class)
                    .atLeast(InputBus, OutputBus, Maintenance, Energy, InputHatch, OutputHatch)
                    .casingIndex(Casings.HazardShieldedCasing.getTextureId())
                    .hint(1)
                    .buildAndChain(
                        onElementPass(MTEAdvancedBioLab::onCasingAdded, Casings.HazardShieldedCasing.asElement()))))
        .addElement('E', Casings.RadiantNaquadahAlloyCasing.asElement())
        .addElement('F', Casings.AdvancedFilterCasing.asElement())
        .addElement('G', Casings.SlickSterileFlocculationCasing.asElement())
        .addElement('H', Casings.NaquadriaReinforcedWaterPlantCasing.asElement())
        .addElement('J', ofFrame(Materials.Adamantium))
        .addElement('K', ofFrame(Materials.BlackPlutonium))
        .addElement('L', Casings.ChemicalGradeGlass.asElement())
        .addElement('M', ofBlock(GregTechAPI.sBlockTintedGlass, 0))
        .addElement('N', ofSheetMetal(Materials.MysteriousCrystal))
        .build();

    @Override
    public boolean onRunningTick(ItemStack aStack) {
        if (!super.onRunningTick(aStack)) return false;
        if (consumingAO && mMaxProgresstime > 0) {
            ArtificialOrganism organism = getAO();
            if (organism == null || organism.consumeAOs(AO_PER_TICK) < 0) {
                stopMachine(SimpleShutDownReason.ofCritical("insufficient_ao"));
                return false;
            }
        }
        return true;
    }

    public MTEAdvancedBioLab(final int aID, final String aName, final String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEAdvancedBioLab(String aName) {
        super(aName);
    }

    @Override
    public IStructureDefinition<MTEAdvancedBioLab> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public boolean isCorrectMachinePart(ItemStack aStack) {
        return true;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEAdvancedBioLab(this.mName);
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
        tt.addMachineType("Advanced Bio Lab")
            .addInfo("Uses Artificial Organisms to form organic materials")
            .addInfo("Multiblock version of the Bio Lab")
            .addInfo(
                "Insert a " + coloredText("Bio Lab Module", MISC_COLOR)
                    + " into the controller slot to run module recipes")
            .addSeparator()
            .addInfo(
                "Optionally uses an " + coloredText("AO Receiver Hatch", MISC_COLOR)
                    + " connected to an AO network to speed up processing")
            .addInfo("Consumes " + coloredText("500 AOs", AMOUNT_COLOR) + " per second while running")
            .addInfo(
                "Speed: " + coloredText("100% + 10% x AO Strength", SPEED_COLOR)
                    + " when consuming AOs, otherwise "
                    + coloredText("100%", SPEED_COLOR))
            .addInfo(coloredText("3x", SPEED_COLOR) + " chanced output than single-block version, capped to 100%")
            .addInfo("Uses " + coloredText("1A", AMP_COLOR) + " at the input voltage")
            .addSeparator()
            .beginStructureBlock(11, 8, 11, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_4th_layer"))
            .addCasing("131", "Hazard-Shielded Casing", false)
            .addCasing("75", "Adamantium Frame", false)
            .addCasing("57", "Slick Sterile Flocculation Casing", false)
            .addCasing("55", "Radiant Naquadah Alloy Casing", false)
            .addCasing("46", "Black Plutonium Frame", false)
            .addCasing("43", "Chemical Grade Glass", false)
            .addCasing("40", "Advanced Filter Casing", false)
            .addCasing("28", "Tairitsu Sheetmetal", false)
            .addCasing("13", "Naquadria Reinforced Water Plant Casing", false)
            .addCasing("12", "Processor Machine Casing", false)
            .addCasing("12", "Tinted Glass", false)
            .addCasing("3", "Mysterious Crystal Sheetmetal", false)
            .addCasing("1", "Electrode Casing", false)
            .addInputBus("Any Hazard-Shielded Casing", 1)
            .addOutputBus("Any Hazard-Shielded Casing", 1)
            .addInputHatch("Any Hazard-Shielded Casing", 1)
            .addOutputHatch("Any Hazard-Shielded Casing", 1)
            .addEnergyHatch("Any Hazard-Shielded Casing", 1)
            .addMaintenanceHatch("Any Hazard-Shielded Casing", 1)
            .addMiscHatch("1", "AO Receiver Hatch", "Any Hazard-Shielded Casing", 2)
            .toolTipFinisher("GregTech");
        return tt;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 5, 5, 3);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 5, 5, 3, elementBudget, env, false, true);
    }

    private int mCasingAmount;

    private void onCasingAdded() {
        mCasingAmount++;
    }

    @Override
    public boolean checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack) {
        mCasingAmount = 0;
        bioHatch = null;
        mEnergyHatches.clear();

        if (!checkPiece(STRUCTURE_PIECE_MAIN, 5, 5, 3)) return false;
        return mCasingAmount >= 0;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return bioLabRecipes;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @NotNull
            @Override
            protected CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
                // Bio lab recipes do not have AO data, so these recipes have a base count and no intelligence
                // requirement. TODO: adapt this into a formula based on the recipe stats
                CheckRecipeResult result = validateAO();
                return result.wasSuccessful() ? super.validateRecipe(recipe) : result;
            }

            @Nonnull
            @Override
            protected ParallelHelper createParallelHelper(@Nonnull GTRecipe recipe) {
                return super.createParallelHelper(recipe).setChanceMultiplier(CHANCE_MULTIPLIER);
            }

            @Nonnull
            @Override
            public CheckRecipeResult process() {
                ItemStack module = getControllerSlot();
                if (module != null && module.getItem() instanceof ItemLabModule) {
                    return processModuleRecipe(module.getItemDamage());
                }
                return super.process();
            }

            private CheckRecipeResult processModuleRecipe(int module) {
                if (inputItems == null) inputItems = GTValues.emptyItemStackArray;
                if (inputFluids == null) inputFluids = GTValues.emptyFluidStackArray;
                if (maxParallelSupplier != null) maxParallel = maxParallelSupplier.get();
                if (euModSupplier != null) euModifier = euModSupplier.get();
                if (speedBoostSupplier != null) speedBoost = speedBoostSupplier.get();

                BioLabModuleRecipe.Match match = BioLabModuleRecipe.find(module, Arrays.asList(inputItems));
                if (match == null) return CheckRecipeResultRegistry.NO_RECIPE;
                if (!hasFluid(match.fluid)) return CheckRecipeResultRegistry.NO_RECIPE;

                long baseEUt = (long) Math.ceil(GTValues.V[match.tier] * euModifier);
                if (availableVoltage * availableAmperage < baseEUt) {
                    return CheckRecipeResultRegistry.insufficientPower(baseEUt);
                }

                ItemStack[] outputs = rollOutputs(match);
                if (!MTEAdvancedBioLab.this.canOutputAll(outputs)) {
                    return CheckRecipeResultRegistry.ITEM_OUTPUT_FULL;
                }

                CheckRecipeResult aoResult = validateAO();
                if (!aoResult.wasSuccessful()) return aoResult;

                for (int slot : match.consumedSlots) {
                    inputItems[slot].stackSize--;
                }
                consumeFluid(match.fluid);

                outputItems = outputs;
                outputFluids = GTValues.emptyFluidStackArray;
                OverclockCalculator calculator = new OverclockCalculator().setRecipeEUt(GTValues.V[match.tier])
                    .setAmperage(availableAmperage)
                    .setEUt(availableVoltage)
                    .setMaxTierSkips(maxTierSkips)
                    .setDuration(500)
                    .setDurationModifier(speedBoost)
                    .setEUtDiscount(euModifier)
                    .setAmperageOC(amperageOC)
                    .setDurationDecreasePerOC(overClockTimeReduction)
                    .setEUtIncreasePerOC(overClockPowerIncrease)
                    .calculate();
                calculatedEut = calculator.getConsumption();
                duration = calculator.getDuration();
                calculatedParallels = 1;
                return CheckRecipeResultRegistry.SUCCESSFUL;
            }

            private CheckRecipeResult validateAO() {
                ArtificialOrganism currentOrganism = getAO();
                boolean useAO = currentOrganism != null && (currentOrganism.immortal || currentOrganism.getCount() > 0);
                consumingAO = useAO;
                setSpeedBonus(useAO ? currentOrganism.calculateSpeedBonus() : 1.0);
                return CheckRecipeResultRegistry.SUCCESSFUL;
            }

            private boolean hasFluid(FluidStack required) {
                long total = 0;
                for (FluidStack provided : inputFluids) {
                    if (provided != null && provided.isFluidEqual(required)) {
                        total += GTUtility.getFluidAmount(provided);
                    }
                }
                return total >= required.amount;
            }

            private void consumeFluid(FluidStack required) {
                long remaining = required.amount;
                for (FluidStack provided : inputFluids) {
                    if (provided == null || !provided.isFluidEqual(required)) continue;
                    long taken = Math.min(GTUtility.getFluidAmount(provided), remaining);
                    GTUtility.decFluidAmount(provided, taken);
                    remaining -= taken;
                    if (remaining <= 0) return;
                }
            }

            private ItemStack[] rollOutputs(BioLabModuleRecipe.Match match) {
                ItemStack[] outputs = new ItemStack[match.outputs.length];
                for (int i = 0; i < outputs.length; i++) {
                    int chance = Math.min(100_00, match.outputChances[i] * CHANCE_MULTIPLIER);
                    if (chance >= 100_00 || chance > XSTR_INSTANCE.nextInt(100_00)) {
                        outputs[i] = match.outputs[i].copy();
                    }
                }
                return outputs;
            }
        };
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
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
