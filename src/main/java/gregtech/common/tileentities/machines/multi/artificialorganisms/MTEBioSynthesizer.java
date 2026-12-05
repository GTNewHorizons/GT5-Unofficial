package gregtech.common.tileentities.machines.multi.artificialorganisms;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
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
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.GregTechAPI;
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
import gregtech.common.blocks.BlockCasings2;

public class MTEBioSynthesizer extends MTEAOUnitBase<MTEBioSynthesizer> implements ISurvivalConstructable {

    private static final String STRUCTURE_TIER_1 = "t1";
    private static final String STRUCTURE_TIER_2 = "t2";

    /** Ticks a Crystalline population must run continuously to fully strengthen (1 hour). */
    private static final long CRYSTAL_FULL_ADAPT_TICKS = 20L * 60L * 60L;

    /** Ticks this machine has run continuously since its Crystalline population began strengthening. */
    private long crystalAdaptTicks;
    /** 1 for the base structure, 2 when the back annex with an AO Receiver Hatch is present. */
    private int structureTier;
    // WIP structure
    private static final IStructureDefinition<MTEBioSynthesizer> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEBioSynthesizer>builder()
        .addShape(
            STRUCTURE_TIER_1,
            new String[][] { { "BBB", "AAA", "B~B" }, { "BBB", "A A", "BBB" }, { "BBB", "AAA", "BBB" } })
        .addShape(
            STRUCTURE_TIER_2,
            new String[][] { { "BBB", "AAA", "B~B" }, { "BBB", "A A", "BBB" }, { "BBB", "AAA", "BBB" },
                { "BBB", "B B", "BBB" }, { "BBB", "B B", "BBB" }, { "BBB", "BHB", "BBB" } })
        .addElement(
            'B',
            buildHatchAdder(MTEBioSynthesizer.class)
                .atLeast(InputBus, OutputBus, Maintenance, Energy, InputHatch, OutputHatch)
                .casingIndex(((BlockCasings2) GregTechAPI.sBlockCasings2).getTextureIndex(0))
                .hint(1)
                .buildAndChain(onElementPass(MTEBioSynthesizer::onCasingAdded, ofBlock(GregTechAPI.sBlockCasings2, 0))))
        .addElement(
            'H',
            buildHatchAdder(MTEBioSynthesizer.class).adder(MTEAOUnitBase::addBioHatch)
                .hatchClass(MTEHatchAOInput.class)
                .casingIndex(((BlockCasings2) GregTechAPI.sBlockCasings2).getTextureIndex(0))
                .hint(2)
                .build())
        .addElement('A', chainAllGlasses())
        .build();

    @Override
    public boolean onRunningTick(ItemStack aStack) {
        return super.onRunningTick(aStack);
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        // A Crystalline population strengthens while its machine runs continuously
        ArtificialOrganism organism = getAO();
        if (organism == null || !organism.crystalline || !aBaseMetaTileEntity.isActive()) {
            crystalAdaptTicks = 0;
        } else {
            crystalAdaptTicks = Math.min(crystalAdaptTicks + 1, CRYSTAL_FULL_ADAPT_TICKS);
        }
    }

    @Override
    protected int getAORecipeParallelLevel() {
        ArtificialOrganism organism = getAO();
        if (organism == null || !organism.crystalline) return 1;
        double progress = Math.min(1.0, (double) crystalAdaptTicks / CRYSTAL_FULL_ADAPT_TICKS);
        // 1 -> 4 as the population strengthens: unadapted, then +1 level every 20 minutes up to a full hour.
        return Math.min(4, 1 + (int) Math.floor(3.0 * progress));
    }

    public int getStructureTier() {
        return structureTier;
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
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        ITexture[] rTexture;
        if (side == aFacing) {
            if (aActive) {
                rTexture = new ITexture[] {
                    Textures.BlockIcons
                        .getCasingTextureForId(GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings2, 0)),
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
                    Textures.BlockIcons
                        .getCasingTextureForId(GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings2, 0)),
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
            rTexture = new ITexture[] { Textures.BlockIcons
                .getCasingTextureForId(GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings2, 0)) };
        }
        return rTexture;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType("Bio Synthesizer")
            .addInfo("Uses Artificial Organisms to form organic materials")
            .addSeparator()
            .beginStructureBlock(3, 3, 6, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasingInfoMin("Solid Steel Machine Casing", 20, false)
            .addCasingInfoExactly("Any Glass", 8, false)
            .addInputBus("Any Solid Steel Casing", 1)
            .addOutputBus("Any Solid Steel Casing", 1)
            .addInputHatch("Any Solid Steel Casing", 1)
            .addOutputHatch("Any Solid Steel Casing", 1)
            .addEnergyHatch("Any Solid Steel Casing", 1)
            .addMaintenanceHatch("Any Solid Steel Casing", 1)
            .addMiscHatch("1", "AO Receiver Hatch", "Back wall centre of the Tier 2 annex", 2)
            .toolTipFinisher("GregTech");
        return tt;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        if (stackSize.stackSize == 1) {
            buildPiece(STRUCTURE_TIER_1, stackSize, hintsOnly, 1, 2, 0);
        } else {
            buildPiece(STRUCTURE_TIER_2, stackSize, hintsOnly, 1, 2, 0);
        }
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        // A partially built T2 is already a valid T1, so keep building the annex until tier 2 is reached.
        if (mMachine && (stackSize.stackSize < 2 || structureTier >= 2)) return -1;
        if (stackSize.stackSize == 1) {
            return survivalBuildPiece(STRUCTURE_TIER_1, stackSize, 1, 2, 0, elementBudget, env, false, true);
        }
        return survivalBuildPiece(STRUCTURE_TIER_2, stackSize, 1, 2, 0, elementBudget, env, false, true);
    }

    private int mCasingAmount;

    private void onCasingAdded() {
        mCasingAmount++;
    }

    @Override
    public boolean checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack) {
        clearHatches();
        mCasingAmount = 0;
        structureTier = 0;

        if (checkPiece(STRUCTURE_TIER_2, 1, 2, 0)) {
            structureTier = 2;
            return true;
        }

        clearHatches();
        mCasingAmount = 0;

        if (!checkPiece(STRUCTURE_TIER_1, 1, 2, 0)) return false;
        structureTier = 1;
        return true;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.bioSynthesizerRecipes;
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setLong("crystalAdaptTicks", crystalAdaptTicks);
        aNBT.setInteger("structureTier", structureTier);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        crystalAdaptTicks = aNBT.getLong("crystalAdaptTicks");
        structureTier = aNBT.getInteger("structureTier");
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
