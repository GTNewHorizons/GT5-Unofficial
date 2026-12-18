package gregtech.common.tileentities.machines.multi.artificialorganisms;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.MultiAmpEnergy;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_CANNER;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_CANNER_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_CANNER_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_CANNER_GLOW;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.tooltip.TooltipHelper.MISC_COLOR;
import static gregtech.api.util.tooltip.TooltipHelper.NAME_COLOR;
import static gregtech.api.util.tooltip.TooltipHelper.PARALLEL_COLOR;
import static gregtech.api.util.tooltip.TooltipHelper.SPEED_COLOR;
import static gregtech.api.util.tooltip.TooltipHelper.coloredText;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Textures;
import gregtech.api.factory.artificialorganisms.MTEHatchAOInput;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.objects.ArtificialOrganism;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gtnhlanth.common.register.LanthItemList;

public class MTEBioProgrammer extends MTEAOUnitBase<MTEBioProgrammer> implements ISurvivalConstructable {

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final IStructureDefinition<MTEBioProgrammer> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEBioProgrammer>builder()
        .addShape(
            STRUCTURE_PIECE_MAIN,
            new String[][] { { "     ", " JJJ ", " F~F ", " FFF " }, { "     ", "FFFFF", "FHHHF", "FGGGF" },
                { "     ", "FKKKF", "FCJBF", "FGGGF" }, { "     ", " KKK ", "FC BF", "BGGGB" },
                { "     ", " KKK ", "FCJBF", "BGGGB" }, { "     ", " KKK ", "FADAF", "BGGGB" },
                { "     ", " KKK ", "FEDEF", "BGGGB" }, { "     ", " KKK ", "FEDEF", "BGGGB" },
                { "     ", " KKK ", "FEDEF", "BGGGB" }, { "     ", " KKK ", "FADAF", "BGGGB" },
                { "     ", " KKK ", "FCJBF", "BGGGB" }, { "     ", " KKK ", "FC BF", "BGGGB" },
                { "     ", "FKKKF", "FCJBF", "FGGGF" }, { "J   J", "FFFFF", "FHHHF", "FGGGF" },
                { "JJJJJ", "FIIIF", "FIMIF", "FIIIF" } })
        .addElement('A', ofBlock(LanthItemList.ELECTRODE_CASING, 0))
        .addElement('B', Casings.PressureContainmentCasing.asElement())
        .addElement('C', Casings.InsulatedFluidPipeCasing.asElement())
        .addElement('D', Casings.AssemblyLineCasing.asElement())
        .addElement('E', Casings.AssemblerMachineCasing.asElement())
        .addElement(
            'F',
            buildHatchAdder(MTEBioProgrammer.class)
                .atLeast(InputBus, OutputBus, Maintenance, Energy, MultiAmpEnergy, InputHatch, OutputHatch)
                .casingIndex(Casings.HazardShieldedCasing.getTextureId())
                .hint(1)
                .buildAndChain(
                    onElementPass(MTEBioProgrammer::onCasingAdded, Casings.HazardShieldedCasing.asElement())))
        .addElement('G', Casings.RadiantNaquadahAlloyCasing.asElement())
        .addElement('H', Casings.PBIPipeCasing.asElement())
        .addElement('I', Casings.NaquadriaReinforcedWaterPlantCasing.asElement())
        .addElement('J', ofFrame(Materials.Adamantium))
        .addElement('K', Casings.ChemicalGradeGlass.asElement())
        .addElement(
            'M',
            buildHatchAdder(MTEBioProgrammer.class).adder(MTEAOUnitBase::addBioHatch)
                .hatchClass(MTEHatchAOInput.class)
                .casingIndex(Casings.NaquadriaReinforcedWaterPlantCasing.getTextureId())
                .hint(2)
                .build())
        .build();

    @Override
    public boolean onRunningTick(ItemStack aStack) {
        return super.onRunningTick(aStack);
    }

    public MTEBioProgrammer(final int aID, final String aName, final String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEBioProgrammer(String aName) {
        super(aName);
    }

    @Override
    public IStructureDefinition<MTEBioProgrammer> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public boolean isCorrectMachinePart(ItemStack aStack) {
        return true;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEBioProgrammer(this.mName);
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
        tt.addMachineType("Bio Programmer")
            .addInfo("Uses Artificial Organisms to design living circuitry")
            .addSeparator()
            .addInfo("Requires an " + coloredText("AO Receiver Hatch", MISC_COLOR) + " connected to an AO network")
            .addInfo("Some recipes require a minimum " + coloredText("AO Intelligence", NAME_COLOR))
            .addInfo("Speed: " + coloredText("100% + 10% x AO Strength", SPEED_COLOR))
            .addSeparator()
            .addInfo("Parallel: " + coloredText("16 x (1 + 0.1 x AO Intelligence)", PARALLEL_COLOR))
            .addInfo(
                coloredText("Immortal", NAME_COLOR) + " AOs grant " + coloredText("unlimited parallel", PARALLEL_COLOR))
            .addInfo("Can accept exactly one " + coloredText("Multi-Amp Energy Hatch", MISC_COLOR))
            .addSeparator()
            .beginStructureBlock(5, 4, 15, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_2nd_layer"))
            .addCasingInfoExactly("Hazard-Shielded Casing", 59, false)
            .addCasingInfoExactly("Radiant Naquadah Alloy Casing", 39, false)
            .addCasingInfoExactly("Chemical Grade Glass", 33, false)
            .addCasingInfoExactly("Pressure Containment Casing", 24, false)
            .addCasingInfoExactly("Adamantium Frame", 14, false)
            .addCasingInfoExactly("Naquadria Reinforced Water Plant Casing", 8, false)
            .addCasingInfoExactly("Insulated Fluid Pipe Casing", 6, false)
            .addCasingInfoExactly("Assembler Machine Casing", 6, false)
            .addCasingInfoExactly("PBI Pipe Casing", 6, false)
            .addCasingInfoExactly("Assembly Line Casing", 5, false)
            .addCasingInfoExactly("Electrode Casing", 4, false)
            .addInputBus("Any Hazard-Shielded Casing", 1)
            .addOutputBus("Any Hazard-Shielded Casing", 1)
            .addInputHatch("Any Hazard-Shielded Casing", 1)
            .addOutputHatch("Any Hazard-Shielded Casing", 1)
            .addEnergyHatch("Any Hazard-Shielded Casing", 1)
            .addMaintenanceHatch("Any Hazard-Shielded Casing", 1)
            .addMiscHatch("1", "AO Receiver Hatch", "Centre of the far end", 2)
            .toolTipFinisher("GregTech");
        return tt;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 2, 2, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 2, 2, 0, elementBudget, env, false, true);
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

        if (!checkPiece(STRUCTURE_PIECE_MAIN, 2, 2, 0)) return false;
        if (mExoticEnergyHatches.size() > 1) return false;
        if (!mExoticEnergyHatches.isEmpty() && !mEnergyHatches.isEmpty()) return false;
        return mCasingAmount >= 0;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.bioProgrammerRecipes;
    }

    @Override
    protected int getAORecipeParallelLevel() {
        ArtificialOrganism organism = getAO();
        if (organism == null) return 1;
        if (organism.immortal) return Integer.MAX_VALUE;
        // floor(16 * (1 + 0.1 * intelligence))
        return 16 + 8 * organism.getIntelligence() / 5;
    }

    @Override
    public boolean supportsBatchMode() {
        return true;
    }

    @Override
    public boolean getDefaultBatchMode() {
        return true;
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
        logic.setAvailableAmperage(
            !debugEnergyPresent && mEnergyHatches.size() == 1 && mExoticEnergyHatches.isEmpty() ? 1
                : getMaxInputAmps());
    }

}
