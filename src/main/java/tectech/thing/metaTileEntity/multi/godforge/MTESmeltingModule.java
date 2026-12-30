package tectech.thing.metaTileEntity.multi.godforge;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static gregtech.api.casing.Casings.BoundlessGravitationallySeveredStructureCasing;
import static gregtech.api.casing.Casings.CelestialMatterGuidanceCasing;
import static gregtech.api.casing.Casings.HypogenCoilBlock;
import static gregtech.api.casing.Casings.SingularityReinforcedStellarShieldingCasing;
import static gregtech.api.casing.Casings.StellarEnergySiphonCasing;
import static gregtech.common.misc.WirelessNetworkManager.addEUToGlobalEnergyMap;
import static gregtech.common.misc.WirelessNetworkManager.getUserEU;
import static net.minecraft.util.EnumChatFormatting.GREEN;
import static net.minecraft.util.EnumChatFormatting.RED;
import static net.minecraft.util.EnumChatFormatting.RESET;
import static net.minecraft.util.EnumChatFormatting.YELLOW;

import java.math.BigInteger;
import java.util.ArrayList;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.jetbrains.annotations.NotNull;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechDeviceInformation;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.MachineMode;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.logic.spec.MachineSpec;
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.gui.modularui.multiblock.godforge.MTESmeltingModuleGui;

@IMetaTileEntity.SkipGenerateDescription
public class MTESmeltingModule extends MTEBaseModule {

    private long EUt = 0;
    private long currentParallel = 0;

    private static final MachineMode BLAST = new MachineMode(
        RecipeMaps.blastFurnaceRecipes,
        "gt.recipe.blastfurnace",
        GTGuiTextures.TT_OVERLAY_BUTTON_FURNACE_MODE_OFF);
    private static final MachineMode FURNACE = new MachineMode(
        RecipeMaps.furnaceRecipes,
        "gt.recipe.furnace",
        GTGuiTextures.TT_OVERLAY_BUTTON_FURNACE_MODE);
    public static final MachineSpec<MTESmeltingModule> SPEC = MachineSpec
        .machineBuilder(MTESmeltingModule.class, MTEBaseModule.SPEC)
        .modes(BLAST, FURNACE)
        .requires("gt.spec.godforge.heat_and_voltage", MTESmeltingModule::validateHeatAndVoltage)
        .build();

    public MTESmeltingModule(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTESmeltingModule(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTESmeltingModule(mName);
    }

    // `MTEBaseModule` returns the blast furnace recipes
    @Override
    public RecipeMap<?> getRecipeMap() {
        return getCurrentMachineMode().recipeMap();
    }

    @Override
    public int getRecipeCatalystPriority() {
        return -10;
    }

    @Override
    protected OverclockCalculator createModuleCalculator() {
        return super.createModuleCalculator().setHeatOC(true)
            .setHeatDiscount(true)
            .setHeatDiscountMultiplier(getHeatEnergyDiscount())
            .setRecipeRule(
                (calculator, recipe) -> calculator.setRecipeHeat(recipe.mSpecialValue)
                    .setMachineHeat(Math.max(recipe.mSpecialValue, getHeatForOC())));
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new GorgeModuleProcessingLogic() {

            @NotNull
            @Override
            protected CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
                BigInteger powerForRecipe = predictDrainedEnergy(recipe);
                if (getUserEU(userUUID).compareTo(powerForRecipe) < 0) {
                    return CheckRecipeResultRegistry.insufficientStartupPower(powerForRecipe);
                }
                return CheckRecipeResultRegistry.SUCCESSFUL;
            }

            @NotNull
            @Override
            protected CheckRecipeResult onRecipeStart(@NotNull GTRecipe recipe) {
                BigInteger powerForRecipe = BigInteger.valueOf(calculatedEut)
                    .multiply(BigInteger.valueOf(duration));
                if (!addEUToGlobalEnergyMap(userUUID, powerForRecipe.negate())) {
                    stopMachine(ShutDownReasonRegistry.POWER_LOSS);
                    return CheckRecipeResultRegistry.insufficientStartupPower(powerForRecipe);
                }
                addToPowerTally(powerForRecipe);
                if (getCurrentMachineMode() == BLAST) {
                    addToRecipeTally(calculatedParallels);
                }
                currentParallel = calculatedParallels;
                EUt = calculatedEut;
                overwriteCalculatedEut(0);
                setCurrentRecipeHeat(recipe.mSpecialValue);
                return CheckRecipeResultRegistry.SUCCESSFUL;
            }
        };
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTESmeltingModuleGui(this);
    }

    // TODO remove after 2.10
    @Override
    protected void migrateMachineModeNBT(NBTTagCompound aNBT) {
        if (!aNBT.hasKey("furnaceMode")) return;
        aNBT.setInteger("machineMode", aNBT.getBoolean("furnaceMode") ? 1 : 0);
        aNBT.removeTag("furnaceMode");
    }

    @Override
    public String[] getInfoData() {
        ArrayList<String> str = new ArrayList<>();
        str.add(
            IGregTechDeviceInformation.encode(
                "GT5U.infodata.progress",
                GREEN + formatNumber(mProgresstime / 20) + RESET,
                YELLOW + formatNumber(mMaxProgresstime / 20) + RESET));
        str.add(
            IGregTechDeviceInformation.encode(
                "tt.infodata.multi.currently_using",
                RED + (getBaseMetaTileEntity().isActive() ? formatNumber(EUt) : "0") + RESET));
        str.add(
            IGregTechDeviceInformation
                .encode("tt.infodata.multi.max_parallel", YELLOW + formatNumber(getActualParallel()) + RESET));
        str.add(
            IGregTechDeviceInformation.encode(
                "GT5U.infodata.parallel.current",
                YELLOW + (getBaseMetaTileEntity().isActive() ? formatNumber(currentParallel) : "0") + RESET));
        str.add(
            IGregTechDeviceInformation
                .encode("tt.infodata.multi.capacity.heat", YELLOW + formatNumber(getHeat()) + RESET));
        str.add(
            IGregTechDeviceInformation
                .encode("tt.infodata.multi.capacity.heat.effective", YELLOW + formatNumber(getHeatForOC()) + RESET));
        str.add(
            IGregTechDeviceInformation
                .encode("tt.infodata.multi.multiplier.recipe_time", YELLOW + formatNumber(getSpeedBonus()) + RESET));
        str.add(
            IGregTechDeviceInformation
                .encode("tt.infodata.multi.multiplier.energy", YELLOW + formatNumber(getEnergyDiscount()) + RESET));
        str.add(
            IGregTechDeviceInformation.encode(
                "tt.infodata.multi.divisor.recipe_time.non_perfect_oc",
                YELLOW + formatNumber(getOverclockTimeFactor()) + RESET));
        return str.toArray(new String[0]);
    }

    @Override
    public MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.blast_furnace"))
            .addMarkdown(new ResourceLocation("gregtech", "godforge-smelting-module"))
            .beginStructureBlock(7, 7, 13, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_4th_layer"))
            .addCasing("0-20", SingularityReinforcedStellarShieldingCasing.getLocalizedName(), false)
            .addCasing("20", BoundlessGravitationallySeveredStructureCasing.getLocalizedName(), false)
            .addCasing("5", CelestialMatterGuidanceCasing.getLocalizedName(), false)
            .addCasing("5", HypogenCoilBlock.getLocalizedName(), false)
            .addCasing("1", StellarEnergySiphonCasing.getLocalizedName(), false)
            .addInputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_front_shielding_casing"), 1)
            .addInputHatch("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_front_shielding_casing"), 1)
            .addOutputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_front_shielding_casing"), 1)
            .addOutputHatch("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_front_shielding_casing"), 1)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

}
