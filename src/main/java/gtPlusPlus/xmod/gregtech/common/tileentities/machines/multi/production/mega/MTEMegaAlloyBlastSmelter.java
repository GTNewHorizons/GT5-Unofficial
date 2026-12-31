package gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.mega;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.*;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.ExoticEnergy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.util.GTStructureUtility.activeCoils;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofCoil;
import static gregtech.api.util.GTUtility.validMTEList;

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

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import bartworks.common.configs.Configuration;
import gregtech.api.casing.Casings;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.TAE;
import gregtech.api.enums.Textures;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.common.misc.GTStructureChannels;
import gtPlusPlus.core.block.ModBlocks;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;

@IMetaTileEntity.SkipGenerateDescription
public class MTEMegaAlloyBlastSmelter extends MTEExtendedPowerMultiBlockBase<MTEMegaAlloyBlastSmelter>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final int MAX_PARALLELS = 256;
    private static final float SPEED_BONUS_PER_COIL_TIER = 0.05f;
    private static final double ENERGY_DISCOUNT_PER_COIL_TIER = 0.05;
    private HeatingCoilLevel coilLevel;
    private int glassTier = -1;
    private double speedBonus = 1;
    private double energyDiscount = 1;
    private CoilType coilType = CoilType.Unknown;

    private static final IStructureDefinition<MTEMegaAlloyBlastSmelter> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEMegaAlloyBlastSmelter>builder()
        .addShape(
            "main",
            new String[][] {
                { "           ", "           ", "           ", "           ", "           ", "           ",
                    "           ", "           ", "           ", "           ", "           ", "           ",
                    "           ", "   DDDDD   ", "   CCCCC   ", "   AEEEA   ", "   AE~EA   ", "   AEEEA   ",
                    "   CCCCC   ", "   ZZZZZ   " },
                { "   DDDDD   ", "   AAAAA   ", "   AAAAA   ", "   AAAAA   ", "   AAAAA   ", "   AAAAA   ",
                    "   AAAAA   ", "   AAAAA   ", "   AAAAA   ", "   AAAAA   ", "   AAAAA   ", "   AAAAA   ",
                    "   DDDDD   ", "  D     D  ", "  C     C  ", "  A     A  ", "  A     A  ", "  A     A  ",
                    "  C     C  ", "  ZZZZZZZ  " },
                { "  DDDDDDD  ", "  ABBBBBA  ", "  ABBBBBA  ", "  ABBBBBA  ", "  ABBBBBA  ", "  ABBBBBA  ",
                    "  ABBBBBA  ", "  ABBBBBA  ", "  ABBBBBA  ", "  ABBBBBA  ", "  ABBBBBA  ", "  ABBBBBA  ",
                    "  DBBBBBD  ", " D BBBBB D ", " C BBBBB C ", " A BBBBB A ", " A BBBBB A ", " A BBBBB A ",
                    " C BBBBB C ", " ZZZZZZZZZ " },
                { " DDDDDDDDD ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ",
                    " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ",
                    " DB     BD ", "D B     B D", "C B     B C", "A B     B A", "A B     B A", "A B     B A",
                    "C B     B C", "ZZZZZZZZZZZ" },
                { " DDDDDDDDD ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ",
                    " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ",
                    " DB     BD ", "D B     B D", "C B     B C", "A B     B A", "A B     B A", "A B     B A",
                    "C B     B C", "ZZZZZZZZZZZ" },
                { " DDDDFDDDD ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ",
                    " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ",
                    " DB     BD ", "D B     B D", "C B     B C", "A B     B A", "A B     B A", "A B     B A",
                    "C B     B C", "ZZZZZZZZZZZ" },
                { " DDDDDDDDD ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ",
                    " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ",
                    " DB     BD ", "D B     B D", "C B     B C", "A B     B A", "A B     B A", "A B     B A",
                    "C B     B C", "ZZZZZZZZZZZ" },
                { " DDDDDDDDD ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ",
                    " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ", " AB     BA ",
                    " DB     BD ", "D B     B D", "C B     B C", "A B     B A", "A B     B A", "A B     B A",
                    "C B     B C", "ZZZZZZZZZZZ" },
                { "  DDDDDDD  ", "  ABBBBBA  ", "  ABBBBBA  ", "  ABBBBBA  ", "  ABBBBBA  ", "  ABBBBBA  ",
                    "  ABBBBBA  ", "  ABBBBBA  ", "  ABBBBBA  ", "  ABBBBBA  ", "  ABBBBBA  ", "  ABBBBBA  ",
                    "  DBBBBBD  ", " D BBBBB D ", " C BBBBB C ", " A BBBBB A ", " A BBBBB A ", " A BBBBB A ",
                    " C BBBBB C ", " ZZZZZZZZZ " },
                { "   DDDDD   ", "   AAAAA   ", "   AAAAA   ", "   AAAAA   ", "   AAAAA   ", "   AAAAA   ",
                    "   AAAAA   ", "   AAAAA   ", "   AAAAA   ", "   AAAAA   ", "   AAAAA   ", "   AAAAA   ",
                    "   DDDDD   ", "  D     D  ", "  C     C  ", "  A     A  ", "  A     A  ", "  A     A  ",
                    "  C     C  ", "  ZZZZZZZ  " },
                { "           ", "           ", "           ", "           ", "           ", "           ",
                    "           ", "           ", "           ", "           ", "           ", "           ",
                    "           ", "   DDDDD   ", "   CCCCC   ", "   AAAAA   ", "   AAAAA   ", "   AAAAA   ",
                    "   CCCCC   ", "   ZZZZZ   " } })
        .addElement('B', getCoilElement())
        .addElement(
            'Z',
            buildHatchAdder(MTEMegaAlloyBlastSmelter.class)
                .atLeast(InputHatch, OutputHatch, InputBus, OutputBus, Energy, ExoticEnergy)
                .casingIndex(TAE.GTPP_INDEX(15))
                .hint(1)
                .buildAndChain(ofBlock(ModBlocks.blockCasingsMisc, 15)))
        .addElement(
            'E',
            buildHatchAdder(MTEMegaAlloyBlastSmelter.class).atLeast(Maintenance)
                .casingIndex(TAE.GTPP_INDEX(15))
                .hint(2)
                .buildAndChain(ofBlock(ModBlocks.blockCasingsMisc, 15)))
        .addElement('D', ofBlock(ModBlocks.blockCasingsMisc, 15))
        .addElement('C', ofBlock(ModBlocks.blockCasingsMisc, 14))
        .addElement('A', chainAllGlasses(-1, (te, t) -> te.glassTier = t, te -> te.glassTier))
        .addElement('F', Muffler.newAny(TAE.GTPP_INDEX(15), 3))
        .build();

    private static IStructureElement<MTEMegaAlloyBlastSmelter> getCoilElement() {
        IStructureElement<MTEMegaAlloyBlastSmelter> heatingCoilElem = activeCoils(
            ofCoil(MTEMegaAlloyBlastSmelter::setCoilLevel, MTEMegaAlloyBlastSmelter::getCoilLevel));
        IStructureElement<MTEMegaAlloyBlastSmelter> basicCoilElem = ofBlock(ModBlocks.blockCasingsMisc, 14);
        return GTStructureChannels.HEATING_COIL.use(
            partitionBy(
                te -> te.coilType,
                ImmutableMap.of(
                    CoilType.Unknown,
                    ofChain(
                        onElementPass(te -> te.coilType = CoilType.HeatingCoil, heatingCoilElem),
                        onElementPass(te -> te.coilType = CoilType.BasicCoil, basicCoilElem)),
                    CoilType.HeatingCoil,
                    heatingCoilElem,
                    CoilType.BasicCoil,
                    basicCoilElem)));
    }

    public MTEMegaAlloyBlastSmelter(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEMegaAlloyBlastSmelter(String aName) {
        super(aName);
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @NotNull
            @Override
            protected CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
                if (glassTier < GTUtility.getTier(recipe.mEUt)) {
                    return CheckRecipeResultRegistry.insufficientMachineTier(GTUtility.getTier(recipe.mEUt));
                }
                return CheckRecipeResultRegistry.SUCCESSFUL;
            }

            @NotNull
            @Override
            protected OverclockCalculator createOverclockCalculator(@NotNull GTRecipe recipe) {
                calculateEnergyDiscount(coilLevel, recipe);
                return super.createOverclockCalculator(recipe).setDurationModifier(speedBonus)
                    .setEUtDiscount(energyDiscount);
            }
        }.setMaxParallelSupplier(this::getTrueParallel);
    }

    @Override
    public int getMaxParallelRecipes() {
        return MAX_PARALLELS;
    }

    @Override
    protected void setProcessingLogicPower(ProcessingLogic logic) {
        logic.setAvailableVoltage(getMaxInputEu());
        logic.setAvailableAmperage(1);
        logic.setUnlimitedTierSkips();
    }

    @Override
    public boolean addOutputToMachineList(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        boolean exotic = addExoticEnergyInputToMachineList(aTileEntity, aBaseCasingIndex);
        return super.addToMachineList(aTileEntity, aBaseCasingIndex) || exotic;
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        glassTier = -1;
        coilLevel = HeatingCoilLevel.None;
        coilType = CoilType.Unknown;
        if (!checkPiece("main", 5, 16, 0, errors)) return;
        if (coilType == CoilType.BasicCoil) coilLevel = HeatingCoilLevel.None;

        checkHasAnyEnergy(errors);
        checkHasMaintenanceHatch(errors);
        checkOneMufflerHatch(errors);
        checkHasAnyInput(errors);
        checkHasOutputHatch(errors);

        // Disallow lasers if the glass is below UV tier
        if (glassTier < VoltageIndex.UV) {
            for (MTEHatch hatchEnergy : getExoticEnergyHatches()) {
                if (hatchEnergy.getConnectionType() == MTEHatch.ConnectionType.LASER) {
                    errors.add(StructureErrors.glassTierNotEnough(VoltageIndex.UV));
                    break;
                }
            }
        }
        if (errors.isEmpty()) {
            calculateSpeedBonus(coilLevel);
        }
    }

    private void calculateSpeedBonus(HeatingCoilLevel lvl) {
        int bonusTier = lvl != null ? lvl.getTier() - 3 : 0;
        if (bonusTier <= 0) {
            speedBonus = 1;
            return;
        }
        speedBonus = 1 - SPEED_BONUS_PER_COIL_TIER * bonusTier;
    }

    private void calculateEnergyDiscount(HeatingCoilLevel lvl, GTRecipe recipe) {
        int recipeTier = GTUtility.getTier(recipe.mEUt);
        int tierDifference = lvl != null ? lvl.getTier() + 1 - recipeTier : 0;
        if (tierDifference < 0) {
            energyDiscount = 1;
            return;
        }
        energyDiscount = GTUtility.powInt(1 - ENERGY_DISCOUNT_PER_COIL_TIER, tierDifference);
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece("main", stackSize, hintsOnly, 5, 16, 0);
    }

    @Override
    public IStructureDefinition<MTEMegaAlloyBlastSmelter> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.mega_fluid_alloy_cooker"))
            .addMarkdown(
                new ResourceLocation("gregtech", "mega-alloy-blast-smelter"),
                ImmutableMap.of(
                    "parallels",
                    Configuration.Multiblocks.megaMachinesMax,
                    "speed_bonus",
                    Math.round(SPEED_BONUS_PER_COIL_TIER * 100),
                    "energy_discount",
                    Math.round(ENERGY_DISCOUNT_PER_COIL_TIER * 100)))
            .addSeparator()
            .addSupportAny()
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(11, 20, 11, true)
            .addMinGlassForLaser(VoltageIndex.UV)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_4th_layer"))
            .addCasing("360", StatCollector.translateToLocal("GT5U.structure.heating_coil"), true)
            .addCasing("339", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), true)
            .addCasing("129-220", Casings.BlastSmelterCasing.getLocalizedName(), false)
            .addCasing("56", Casings.BlastSmelterHeatContainmentCoil.getLocalizedName(), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addMaintenanceHatch(
                "1",
                StatCollector.translateToLocal("gt.mbtt.structure.any_casing_around_controller"),
                2)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.top_center_casing"), 3)
            .addInputAny("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addOutputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .addSubChannel(GTStructureChannels.HEATING_COIL)
            .toolTipFinisher();
        return tt;
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        long storedEnergy = 0;
        long maxEnergy = 0;
        int paras = getBaseMetaTileEntity().isActive() ? processingLogic.getCurrentParallels() : 0;
        int moreSpeed = (int) ((1 - speedBonus) * 100);
        int lessEnergy = (int) ((1 - energyDiscount) * 100);
        for (MTEHatch tHatch : validMTEList(mExoticEnergyHatches)) {
            storedEnergy += tHatch.getBaseMetaTileEntity()
                .getStoredEU();
            maxEnergy += tHatch.getBaseMetaTileEntity()
                .getEUCapacity();
        }

        info.add(new ChatComponentTranslation("GT5U.infodata.critical_info.hdr"));
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.Progress.fmt.t",
                new ChatComponentNumber(mProgresstime).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(mMaxProgresstime)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.energy.fmt",
                new ChatComponentNumber(storedEnergy).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(maxEnergy).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.usage.fmt",
                new ChatComponentNumber(-lEUt).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.mei.fmt.xA",
                new ChatComponentNumber(getAverageInputVoltage())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW)),
                new ChatComponentNumber(getMaxInputAmps())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW)),
                new ChatComponentText(GTValues.VN[GTUtility.getTier(getAverageInputVoltage())])
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "gtpp.infodata.abs.mega.parallels",
                new ChatComponentNumber(paras).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.BLUE))));
        info.add(
            new ChatComponentTranslation(
                "gtpp.infodata.abs.mega.speed_bonus",
                new ChatComponentNumber(moreSpeed).appendText("%")
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.BLUE))));
        info.add(
            new ChatComponentTranslation(
                "gtpp.infodata.abs.mega.energy_discount",
                new ChatComponentNumber(lessEnergy).appendText("%")
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.BLUE))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.recipesDone.fmt",
                new ChatComponentNumber(recipesDone).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
        info.add(new ChatComponentText("§m-----------------------------------------"));
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEMegaAlloyBlastSmelter(this.mName);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            TexturesGtBlock.oMCAMegaAlloyBlastSmelter,
            TexturesGtBlock.oMCAMegaAlloyBlastSmelterGlow,
            TexturesGtBlock.oMCAMegaAlloyBlastSmelterActive,
            TexturesGtBlock.oMCAMegaAlloyBlastSmelterActiveGlow);
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons.getCasingTextureForId(TAE.GTPP_INDEX(15));
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.alloyBlastSmelterRecipes;
    }

    public HeatingCoilLevel getCoilLevel() {
        return coilLevel;
    }

    public void setCoilLevel(HeatingCoilLevel coilLevel) {
        this.coilLevel = coilLevel;
    }

    @Override
    public final void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        if (aPlayer.isSneaking()) {
            // Lock to single recipe
            super.onScrewdriverRightClick(side, aPlayer, aX, aY, aZ, aTool);
        } else {
            inputSeparation = !inputSeparation;
            GTUtility.sendChatTrans(
                aPlayer,
                inputSeparation ? "GT5U.machines.separatebus.true" : "GT5U.machines.separatebus.false");
        }
    }

    @Override
    public int getPollutionPerSecond(ItemStack aStack) {
        return 102400;
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        return survivalBuildPiece("main", stackSize, 5, 16, 0, elementBudget, env, false, true);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        if (!aNBT.hasKey(INPUT_SEPARATION_NBT_KEY)) {
            inputSeparation = aNBT.getBoolean("separateBusses");
        }
    }

    @Override
    public boolean supportsInputSeparation() {
        return true;
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public boolean supportsBatchMode() {
        return true;
    }

    private enum CoilType {
        Unknown, // check not done yet, or not a valid structure
        HeatingCoil, // using tiered heating coil
        BasicCoil, // using containment coil
    }
}
