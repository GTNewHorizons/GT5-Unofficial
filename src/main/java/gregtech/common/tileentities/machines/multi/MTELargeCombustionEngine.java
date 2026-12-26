package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.Dynamo;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_COMBUSTION_ENGINE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_COMBUSTION_ENGINE_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_COMBUSTION_ENGINE_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_COMBUSTION_ENGINE_GLOW;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.GTUtility.validMTEList;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.GTMod;
import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatchDynamo;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.recipe.maps.FuelBackend;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.scanner.ChatComponentFluidUnit;

@IMetaTileEntity.SkipGenerateDescription
public class MTELargeCombustionEngine extends MTEExtendedPowerMultiBlockBase<MTELargeCombustionEngine>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final int LUBRICANT_PER_HOUR = 1000;
    private static final int OXYGEN_RATE = 40;
    private static final int DEFAULT_OUTPUT_EU = 2048;
    private static final int DEFAULT_EFFICIENCY_PERCENT = 100;
    private static final int BOOSTED_OUTPUT_EU = 6144;
    private static final int BOOSTED_EFFICIENCY_PERCENT = 150;
    private static final int WAIT_POWER_PERCENT = 300;

    private int casingAmount;
    private static final int OFFSET_X = 1;
    private static final int OFFSET_Y = 1;
    private static final int OFFSET_Z = 1;
    private static final String STRUCTURE_PIECE_MAIN = "main";
    protected int fuelConsumption = 0;
    protected int fuelValue = 0;
    protected int fuelRemaining = 0;
    protected boolean boostEu = false;

    @Override
    public IStructureDefinition<MTELargeCombustionEngine> getStructureDefinition() {
        return StructureDefinition.<MTELargeCombustionEngine>builder()
            .addShape(
                STRUCTURE_PIECE_MAIN,
                new String[][] { { "   ---- ", "   ---- ", "        " }, { "EBECCCCE", "E~ECCCCE", "EDEDDDDE" },
                    { "EBEFFFFE", "DBBAAAAG", "DDDDDDDD" }, { "EBEBBBBE", "EBEFFFFE", "EDEDDDDE" } })
            .addElement('A', Casings.TitaniumGearBoxCasing.asElement())
            .addElement(
                'B',
                buildHatchAdder(MTELargeCombustionEngine.class).atLeast(Maintenance, Muffler)
                    .casingIndex(Casings.StableTitaniumMachineCasing.textureId)
                    .hint(2)
                    .buildAndChain(
                        onElementPass(x -> ++x.casingAmount, Casings.StableTitaniumMachineCasing.asElement())))
            .addElement('C', Casings.EngineIntakeCasing.asElement())
            .addElement('D', Casings.ChemicallyInertMachineCasing.asElement())
            .addElement('E', ofFrame(Materials.Polytetrafluoroethylene))
            .addElement(
                'F',
                buildHatchAdder(MTELargeCombustionEngine.class).atLeast(InputHatch)
                    .casingIndex(Casings.StableTitaniumMachineCasing.textureId)
                    .hint(1)
                    .buildAndChain(
                        onElementPass(x -> ++x.casingAmount, Casings.StableTitaniumMachineCasing.asElement())))
            .addElement('G', Dynamo.newAny(Casings.ChemicallyInertMachineCasing.textureId, 3))
            .build();
    }

    public MTELargeCombustionEngine(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTELargeCombustionEngine(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(final IGregTechTileEntity aTileEntity) {
        return new MTELargeCombustionEngine(this.mName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.multiblock.large_combustion_engine.machine_type"))
            .addMarkdown(
                new ResourceLocation("gregtech", "large-combustion-engine"),
                ImmutableMap.<String, Object>builder()
                    .put("lubricant", formatNumber(LUBRICANT_PER_HOUR))
                    .put("lubricant_boosted", formatNumber(LUBRICANT_PER_HOUR * 2))
                    .put("oxygen", formatNumber(OXYGEN_RATE))
                    .put("default_output", formatNumber(DEFAULT_OUTPUT_EU))
                    .put("default_eff", formatNumber(DEFAULT_EFFICIENCY_PERCENT))
                    .put("boosted_output", formatNumber(BOOSTED_OUTPUT_EU))
                    .put("boosted_eff", formatNumber(BOOSTED_EFFICIENCY_PERCENT))
                    .put("wait_power", formatNumber(WAIT_POWER_PERCENT))
                    .build())
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(8, 3, 3, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_left_2nd_layer"))
            .addCasing("21", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Polytetrafluoroethylene), false)
            .addCasing("19", Casings.ChemicallyInertMachineCasing.getLocalizedName(), false)
            .addCasing("10-15", Casings.StableTitaniumMachineCasing.getLocalizedName(), false)
            .addCasing("8", Casings.EngineIntakeCasing.getLocalizedName(), false)
            .addCasing("4", Casings.TitaniumGearBoxCasing.getLocalizedName(), false)
            .addDynamoHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.right_center_casing"), 3)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_titanium_casing_not_next_to_gearbox"), 2)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_titanium_casing_not_next_to_gearbox"), 2)
            .addInputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_titanium_casing_next_to_gearbox"), 1)
            .addAir(StatCollector.translateToLocal("gt.mbtt.structure.area_in_front_of_engine_intakes"))
            .addStructureInfo("")
            .addStructureFooter(StatCollector.translateToLocal("GT5U.MBTT.Structure.DynamoLimit"))
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            OVERLAY_FRONT_COMBUSTION_ENGINE,
            OVERLAY_FRONT_COMBUSTION_ENGINE_GLOW,
            OVERLAY_FRONT_COMBUSTION_ENGINE_ACTIVE,
            OVERLAY_FRONT_COMBUSTION_ENGINE_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.StableTitaniumMachineCasing.getCasingTexture();
    }

    @Override
    public boolean supportsPowerPanel() {
        return false;
    }

    @Override
    public boolean isCorrectMachinePart(ItemStack aStack) {
        return getMaxEfficiency(aStack) > 0;
    }

    @Override
    public RecipeMap<FuelBackend> getRecipeMap() {
        return RecipeMaps.dieselFuels;
    }

    @Override
    protected boolean filtersFluid() {
        return false;
    }

    /**
     * The nominal energy output This can be further multiplied by {@link #getMaxEfficiency(ItemStack)} when boosted
     */
    protected int getNominalOutput() {
        return 2048;
    }

    protected FluidStack getBooster(long amount) {
        return Materials.Oxygen.getGas(amount);
    }

    /**
     * x times fuel will be consumed when boosted This will however NOT increase power output Go tweak
     * {@link #getMaxEfficiency(ItemStack)} and {@link #getNominalOutput()} instead
     */
    protected int getBoostFactor() {
        return 2;
    }

    /**
     * x times of additive will be consumed when boosted
     */
    protected int getAdditiveFactor() {
        return 1;
    }

    /**
     * Efficiency will increase by this amount every tick
     */
    protected int getEfficiencyIncrease() {
        return 15;
    }

    @Override
    @NotNull
    public CheckRecipeResult checkProcessing() {
        ArrayList<FluidStack> tFluids = getStoredFluids();

        // fast track lookup
        if (!tFluids.isEmpty()) {
            double boostedFuelValue = 0;
            double boostedOutput = 0;
            double extraFuelFraction = 0;
            for (FluidStack tFluid : tFluids) {
                GTRecipe tRecipe = getRecipeMap().getBackend()
                    .findFuel(tFluid);
                if (tRecipe == null) continue;
                fuelValue = tRecipe.mSpecialValue;

                FluidStack tLiquid = tFluid.copy();
                if (boostEu) {
                    boostedFuelValue = GTUtility.safeInt((long) (fuelValue * 1.5));
                    boostedOutput = getNominalOutput() * 3;

                    fuelConsumption = tLiquid.amount = getBoostFactor() * getNominalOutput() / fuelValue;

                    // HOG consumption rate is normally 1 L/t, when it's supposed to be around 1.64 L/t
                    // This code increases fuel consumption by 1 at random, but with a weighted chance
                    if (boostedFuelValue * 2 > boostedOutput) {
                        extraFuelFraction = boostedOutput / boostedFuelValue;
                        extraFuelFraction = extraFuelFraction - (int) extraFuelFraction;
                        double rand = Math.random();
                        if (rand < extraFuelFraction) {
                            tLiquid.amount += 1;
                        }
                    }

                } else {
                    fuelConsumption = tLiquid.amount = getNominalOutput() / fuelValue;
                }

                // Deplete that amount, try next fuel if this one is insufficient
                if (!depleteInput(tLiquid)) continue;
                boostEu = depleteInput(getBooster(2L * getAdditiveFactor()));

                // Check to prevent burning HOG without consuming it, if not boosted
                if (!boostEu && fuelValue > getNominalOutput()) {
                    return SimpleCheckRecipeResult.ofFailure("fuel_quality_too_high");
                }

                // Deplete Lubricant. 1000L should = 1 hour of runtime (if baseEU = 2048)
                if ((mRuntime % 72 == 0 || mRuntime == 0)
                    && !depleteInput(Materials.Lubricant.getFluid((boostEu ? 2L : 1L) * getAdditiveFactor())))
                    return SimpleCheckRecipeResult.ofFailure("no_lubricant");

                fuelRemaining = tFluid.amount; // Record available fuel
                this.lEUt = mEfficiency < 2000 ? 0 : getNominalOutput(); // Output 0 if startup is less than 20%
                this.mProgresstime = 1;
                this.mMaxProgresstime = 1;
                this.mEfficiencyIncrease = getEfficiencyIncrease();
                return CheckRecipeResultRegistry.GENERATING;
            }
        }
        this.lEUt = 0;
        this.mEfficiency = 0;
        return CheckRecipeResultRegistry.NO_FUEL_FOUND;
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        casingAmount = 0;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, OFFSET_X, OFFSET_Y, OFFSET_Z, errors)) return;
        checkCasingMin(errors, casingAmount, 10);
        checkHasMaintenanceHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasInputHatch(errors);
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setInteger("mEfficiency", mEfficiency);
        aNBT.setBoolean("boostEu", boostEu);
        aNBT.setInteger("fuelConsumption", fuelConsumption);
        aNBT.setInteger("fuelValue", fuelValue);
        aNBT.setInteger("fuelRemaining", fuelRemaining);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        mEfficiency = aNBT.getInteger("mEfficiency");
        boostEu = aNBT.getBoolean("boostEu");
        fuelConsumption = aNBT.getInteger("fuelConsumption");
        fuelValue = aNBT.getInteger("fuelValue");
        fuelRemaining = aNBT.getInteger("fuelRemaining");
    }

    @Override
    public int getDamageToComponent(ItemStack aStack) {
        return 1;
    }

    @Override
    public int getMaxEfficiency(ItemStack aStack) {
        return boostEu ? 30000 : 10000;
    }

    @Override
    public int getPollutionPerSecond(ItemStack aStack) {
        return GTMod.proxy.mPollutionLargeCombustionEnginePerSecond;
    }

    @Override
    public boolean explodesOnComponentBreak(ItemStack aStack) {
        return true;
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        long storedEnergy = 0;
        long maxEnergy = 0;
        for (MTEHatchDynamo tHatch : validMTEList(mDynamoHatches)) {
            storedEnergy += tHatch.getBaseMetaTileEntity()
                .getStoredEU();
            maxEnergy += tHatch.getBaseMetaTileEntity()
                .getEUCapacity();
        }

        info.add(new ChatComponentTranslation("GT5U.infodata.engine.diesel_title"));
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.energy.fmt",
                new ChatComponentNumber(storedEnergy).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(maxEnergy).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            getIdealStatus() == getRepairStatus() ? new ChatComponentTranslation("GT5U.infodata.engine.maintenance.ok")
                : new ChatComponentTranslation("GT5U.infodata.engine.maintenance.needed"));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.engine.output",
                new ChatComponentNumber(lEUt * mEfficiency / 10000)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.engine.consumption",
                ChatComponentFluidUnit.amount(fuelConsumption, EnumChatFormatting.YELLOW)));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.engine.value",
                new ChatComponentNumber(fuelValue).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW)),
                new ChatComponentFluidUnit()));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.engine.fuel_remaining",
                ChatComponentFluidUnit.amount(fuelRemaining, EnumChatFormatting.GOLD)));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.engine.efficiency",
                new ChatComponentNumber(mEfficiency / 100F)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.pollution.fmt",
                new ChatComponentNumber(getAveragePollutionPercentage())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.recipesDone.fmt",
                new ChatComponentNumber(recipesDone).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
    }

    @Override
    public boolean showRecipeTextInGUI() {
        return false;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, OFFSET_X, OFFSET_Y, OFFSET_Z);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            OFFSET_X,
            OFFSET_Y,
            OFFSET_Z,
            elementBudget,
            env,
            false,
            true);
    }
}
