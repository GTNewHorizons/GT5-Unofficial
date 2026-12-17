package tectech.thing.metaTileEntity.multi.godforge;

import static gregtech.api.casing.Casings.BoundlessGravitationallySeveredStructureCasing;
import static gregtech.api.casing.Casings.CelestialMatterGuidanceCasing;
import static gregtech.api.casing.Casings.HypogenCoilBlock;
import static gregtech.api.casing.Casings.SingularityReinforcedStellarShieldingCasing;
import static gregtech.api.casing.Casings.StellarEnergySiphonCasing;
import static gregtech.common.misc.WirelessNetworkManager.addEUToGlobalEnergyMap;
import static gregtech.common.misc.WirelessNetworkManager.getUserEU;
import static net.minecraft.util.EnumChatFormatting.RED;
import static net.minecraft.util.EnumChatFormatting.YELLOW;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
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
    private boolean furnaceMode = false;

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

    @Override
    public RecipeMap<?> getRecipeMap() {
        return furnaceMode ? RecipeMaps.furnaceRecipes : RecipeMaps.blastFurnaceRecipes;
    }

    @NotNull
    @Override
    public Collection<RecipeMap<?>> getAvailableRecipeMaps() {
        return Arrays.asList(RecipeMaps.blastFurnaceRecipes, RecipeMaps.furnaceRecipes);
    }

    @Override
    public int getRecipeCatalystPriority() {
        return -10;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new GorgeModuleProcessingLogic() {

            @NotNull
            @Override
            protected CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {

                if (recipe.mSpecialValue > getHeat()) {
                    return CheckRecipeResultRegistry.insufficientHeat(recipe.mSpecialValue);
                }

                if (recipe.mEUt > getProcessingVoltage()) {
                    return CheckRecipeResultRegistry.insufficientPower(recipe.mEUt);
                }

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
                if (!furnaceMode) {
                    addToRecipeTally(calculatedParallels);
                }
                currentParallel = calculatedParallels;
                EUt = calculatedEut;
                overwriteCalculatedEut(0);
                setCurrentRecipeHeat(recipe.mSpecialValue);
                return CheckRecipeResultRegistry.SUCCESSFUL;
            }

            @NotNull
            @Override
            protected OverclockCalculator createOverclockCalculator(@NotNull GTRecipe recipe) {
                return super.createOverclockCalculator(recipe).setEUt(getSafeProcessingVoltage())
                    .setRecipeHeat(recipe.mSpecialValue)
                    .setHeatOC(true)
                    .setHeatDiscount(true)
                    .setMachineHeat(Math.max(recipe.mSpecialValue, getHeatForOC()))
                    .setHeatDiscountMultiplier(getHeatEnergyDiscount())
                    .setDurationDecreasePerOC(getOverclockTimeFactor());
            }
        };
    }

    @Override
    protected void setProcessingLogicPower(ProcessingLogic logic) {
        logic.setAvailableVoltage(Long.MAX_VALUE);
        logic.setAvailableAmperage(Integer.MAX_VALUE);
        logic.setAmperageOC(false);
        logic.setUnlimitedTierSkips();
        logic.setMaxParallel(getActualParallel());
        logic.setSpeedBonus(getSpeedBonus());
        logic.setEuModifier(getEnergyDiscount());
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTESmeltingModuleGui(this);
    }

    public boolean isFurnaceModeOn() {
        return furnaceMode;
    }

    public void setFurnaceMode(boolean enabled) {
        // TODO: Replace with machineMode
        furnaceMode = enabled;
        // The machine is using a different recipemap now
        // Clear the cached recipe
        setSingleRecipeCheck(null);
    }

    @Override
    public void saveNBTData(NBTTagCompound NBT) {
        NBT.setBoolean("furnaceMode", furnaceMode);
        super.saveNBTData(NBT);
    }

    @Override
    public void loadNBTData(final NBTTagCompound NBT) {
        furnaceMode = NBT.getBoolean("furnaceMode");
        super.loadNBTData(NBT);
    }

    @Override
    public void getInfoData(List<IChatComponent> str) {
        str.add(
            new ChatComponentTranslation(
                "GT5U.infodata.progress",
                new ChatComponentNumber(mProgresstime / 20)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(mMaxProgresstime / 20)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        str.add(
            new ChatComponentTranslation(
                "tt.infodata.multi.currently_using",
                new ChatComponentNumber(getBaseMetaTileEntity().isActive() ? EUt : 0)
                    .setChatStyle(new ChatStyle().setColor(RED))));
        str.add(
            new ChatComponentTranslation(
                "tt.infodata.multi.max_parallel",
                new ChatComponentNumber(getActualParallel())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        str.add(
            new ChatComponentTranslation(
                "GT5U.infodata.parallel.current",
                new ChatComponentNumber(getBaseMetaTileEntity().isActive() ? currentParallel : 0)
                    .setChatStyle(new ChatStyle().setColor(YELLOW))));
        str.add(
            new ChatComponentTranslation(
                "tt.infodata.multi.capacity.heat",
                new ChatComponentNumber(getHeat()).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        str.add(
            new ChatComponentTranslation(
                "tt.infodata.multi.capacity.heat.effective",
                new ChatComponentNumber(getHeatForOC())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        str.add(
            new ChatComponentTranslation(
                "tt.infodata.multi.multiplier.recipe_time",
                new ChatComponentNumber(getSpeedBonus())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        str.add(
            new ChatComponentTranslation(
                "tt.infodata.multi.multiplier.energy",
                new ChatComponentNumber(getEnergyDiscount())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        str.add(
            new ChatComponentTranslation(
                "tt.infodata.multi.divisor.recipe_time.non_perfect_oc",
                new ChatComponentNumber(getOverclockTimeFactor())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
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
