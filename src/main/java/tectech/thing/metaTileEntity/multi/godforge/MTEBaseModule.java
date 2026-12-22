package tectech.thing.metaTileEntity.multi.godforge;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static gregtech.common.misc.WirelessNetworkManager.addEUToGlobalEnergyMap;
import static gregtech.common.misc.WirelessNetworkManager.processInitialSettings;
import static tectech.thing.casing.TTCasingsContainer.GodforgeCasings;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.LongStream;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Mods;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.spec.MachineSpec;
import gregtech.api.modularui2.GTGuiTheme;
import gregtech.api.modularui2.GTGuiThemes;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTStructureUtility;
import gregtech.api.util.GTUtility;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.ParallelHelper;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import tectech.thing.metaTileEntity.multi.base.TTMultiblockBase;
import tectech.thing.metaTileEntity.multi.godforge.upgrade.ForgeOfGodsUpgrade;
import tectech.thing.metaTileEntity.multi.godforge.util.ForgeOfGodsData;
import tectech.thing.metaTileEntity.multi.godforge.util.GodforgeMath;

public abstract class MTEBaseModule extends TTMultiblockBase implements ISurvivalConstructable {

    protected final int tier = getTier();
    protected boolean isConnected = false;
    protected double overclockTimeFactor = 2d;
    protected boolean isUpgrade83Unlocked = false;
    protected boolean isMultiStepPlasmaCapable = false;
    protected boolean isMagmatterCapable = false;
    private boolean isVoltageConfigUnlocked = false;
    private boolean isInversionUnlocked = false;
    protected UUID userUUID;
    protected int machineHeat = 0;
    protected int overclockHeat = 0;
    protected int calculatedMaxParallel = 0;
    protected int plasmaTier = 0;
    protected double processingSpeedBonus = 0;
    protected double energyDiscount = 0;
    protected long processingVoltage = 2_000_000_000;
    protected BigInteger powerTally = BigInteger.ZERO;
    protected long recipeTally = 0;
    private long currentRecipeHeat = 0;
    private ForgeOfGodsData forgeData = new ForgeOfGodsData();
    private static IIconContainer ScreenON;
    private static IIconContainer ScreenOFF;

    private static final Knob<Integer> FUEL_FACTOR = Knob.ofInt("tectech:godforge_fuel_factor", 1, Integer.MAX_VALUE);
    private static final Knob<Integer> RING_AMOUNT = Knob.ofInt("tectech:godforge_ring_amount", 1, 3);
    private static final List<Long> POWERS_OF_TEN = LongStream.iterate(1, power -> power * 10)
        .limit(19)
        .boxed()
        .toList();
    /** A player can type any charge in the battery window of the Forge of the Gods. */
    private static final Knob<Long> MAX_BATTERY_CHARGE = Knob
        .ofValues("tectech:godforge_max_battery_charge", POWERS_OF_TEN, String::valueOf);
    private static final Knob<Long> BATTERY_CHARGE = Knob
        .ofValues("tectech:godforge_battery_charge", POWERS_OF_TEN, String::valueOf);
    /** The calculator reads this voltage when the upgrade {@link ForgeOfGodsUpgrade#TBF} is active. */
    private static final Knob<Long> PROCESSING_VOLTAGE = Knob.ofValues(
        "tectech:godforge_processing_voltage",
        Arrays.stream(GTValues.V)
            .boxed()
            .toList(),
        voltage -> GTValues.VN[GTUtility.getTier(voltage)]);
    private static final Knob<Integer> PARALLEL_LIMIT = Knob
        .ofInt("tectech:godforge_parallel_limit", 1, Integer.MAX_VALUE);
    private static final Map<ForgeOfGodsUpgrade, Knob<Boolean>> UPGRADES = createUpgradeKnobs();

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final int TEXTURE_INDEX = 960;

    public static final MachineSpec<?> SPEC = createSpec();

    public MTEBaseModule(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEBaseModule(String aName) {
        super(aName);
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        if (aBaseMetaTileEntity.isServerSide() && isConnected) {
            super.onPostTick(aBaseMetaTileEntity, aTick);
            if (mEfficiency < 0) mEfficiency = 0;
        }
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.blastFurnaceRecipes;
    }

    @Override
    public boolean drainEnergyInput(long EUtEffective, long Amperes) {
        long EU_drain = EUtEffective * Amperes;
        if (EU_drain == 0L) {
            return true;
        } else {
            if (EU_drain > 0L) {
                EU_drain = -EU_drain;
            }
            return addEUToGlobalEnergyMap(userUUID, EU_drain);
        }
    }

    public void connect(ForgeOfGodsData data) {
        forgeData = data;
        isConnected = true;
    }

    public void disconnect() {
        isConnected = false;
    }

    public boolean isConnected() {
        return isConnected;
    }

    public void setConnected(boolean val) {
        isConnected = val;
    }

    public void setHeat(int heat) {
        machineHeat = heat;
    }

    public int getHeat() {
        return machineHeat;
    }

    public void setHeatForOC(int heat) {
        overclockHeat = heat;
    }

    public int getHeatForOC() {
        return overclockHeat;
    }

    public void setCalculatedMaxParallel(int parallel) {
        calculatedMaxParallel = parallel;
    }

    public int getCalculatedMaxParallel() {
        return calculatedMaxParallel;
    }

    public int getActualParallel() {
        return Math.max(
            1,
            alwaysMaxParallel ? getCalculatedMaxParallel()
                : Math.min(getCalculatedMaxParallel(), powerPanelMaxParallel));
    }

    public void setSpeedBonus(double bonus) {
        processingSpeedBonus = bonus;
    }

    public double getSpeedBonus() {
        return processingSpeedBonus;
    }

    public void setEnergyDiscount(double discount) {
        energyDiscount = discount;
    }

    public double getEnergyDiscount() {
        return energyDiscount;
    }

    public void setUpgrade83(boolean unlocked) {
        isUpgrade83Unlocked = unlocked;
    }

    public void setOverclockTimeFactor(double factor) {
        overclockTimeFactor = factor;
    }

    public double getOverclockTimeFactor() {
        return overclockTimeFactor;
    }

    public void setMultiStepPlasma(boolean isCapable) {
        isMultiStepPlasmaCapable = isCapable;
    }

    public boolean isMultiStepPlasma() {
        return isMultiStepPlasmaCapable;
    }

    public void setProcessingVoltage(long Voltage) {
        processingVoltage = Voltage;
    }

    public long getProcessingVoltage() {
        return processingVoltage;
    }

    public void setMagmatterCapable(boolean isCapable) {
        isMagmatterCapable = isCapable;
    }

    public boolean isMagmatterCapable() {
        return isMagmatterCapable;
    }

    public double getHeatEnergyDiscount() {
        return isUpgrade83Unlocked ? 0.92 : 0.95;
    }

    public void setPlasmaTier(int tier) {
        plasmaTier = tier;
    }

    public int getPlasmaTier() {
        return plasmaTier;
    }

    public void setVoltageConfig(boolean unlocked) {
        isVoltageConfigUnlocked = unlocked;
    }

    public boolean getVoltageConfig() {
        return isVoltageConfigUnlocked;
    }

    public boolean getInversionConfig() {
        return isInversionUnlocked;
    }

    public void setInversionConfig(boolean inversion) {
        isInversionUnlocked = inversion;
    }

    public void setPowerTally(BigInteger amount) {
        powerTally = amount;
    }

    public BigInteger getPowerTally() {
        return powerTally;
    }

    public void addToPowerTally(BigInteger amount) {
        powerTally = powerTally.add(amount);
    }

    public void setRecipeTally(long amount) {
        recipeTally = amount;
    }

    public long getRecipeTally() {
        return recipeTally;
    }

    public void addToRecipeTally(long amount) {
        recipeTally += amount;
    }

    public int getTier() {
        return tier;
    }

    public void setCurrentRecipeHeat(long heat) {
        currentRecipeHeat = heat;
    }

    public long getCurrentRecipeHeat() {
        return currentRecipeHeat;
    }

    @Override
    public long getMaxInputVoltage() {
        return GTValues.V[tier];
    }

    private static MachineSpec<?> createSpec() {
        final MachineSpec.MachineBuilder<MTEBaseModule> builder = MachineSpec.machineBuilder(MTEBaseModule.class)
            .withoutEnergyHatches()
            .knob(FUEL_FACTOR, module -> module.forgeData.getFuelConsumptionFactor())
            .knob(RING_AMOUNT, module -> module.forgeData.getRingAmount())
            .knob(MAX_BATTERY_CHARGE, module -> module.forgeData.getMaxBatteryCharge())
            .knob(BATTERY_CHARGE, module -> module.forgeData.getInternalBattery())
            .knob(PROCESSING_VOLTAGE, MTEBaseModule::getProcessingVoltage)
            .knob(PARALLEL_LIMIT, MTEBaseModule::getPowerPanelParallelLimit);
        UPGRADES.forEach((upgrade, knob) -> builder.knob(knob, module -> module.forgeData.isUpgradeActive(upgrade)));
        return builder.build();
    }

    private static Map<ForgeOfGodsUpgrade, Knob<Boolean>> createUpgradeKnobs() {
        final Map<ForgeOfGodsUpgrade, Knob<Boolean>> knobs = new EnumMap<>(ForgeOfGodsUpgrade.class);
        for (ForgeOfGodsUpgrade upgrade : ForgeOfGodsUpgrade.VALUES) {
            final String upgradeName = upgrade.name()
                .toLowerCase(Locale.ROOT);
            knobs.put(upgrade, Knob.ofBoolean("tectech:godforge_upgrade_" + upgradeName));
        }
        return knobs;
    }

    @Override
    public final OverclockCalculator createCalculator(KnobValues knobs) {
        return createModule(knobs).createModuleCalculator();
    }

    protected final MTEBaseModule createModule(KnobValues knobs) {
        final ForgeOfGodsData data = createForgeData(knobs);
        // GodforgeMath writes to the fields of a module, so a module without a tile entity gets the numbers of `knobs`
        final MTEBaseModule module = (MTEBaseModule) newMetaEntity(null);
        module.alwaysMaxParallel = false;
        module.powerPanelMaxParallel = knobs.get(PARALLEL_LIMIT);

        // the parallel depends on the heat, and the speed bonus depends on both
        GodforgeMath.calculateMaxHeatForModules(module, data);
        GodforgeMath.calculateMaxParallelForModules(module, data);
        GodforgeMath.calculateSpeedBonusForModules(module, data);
        GodforgeMath.calculateEnergyDiscountForModules(module, data);
        GodforgeMath.setMiscModuleParameters(module, data);
        if (module.getVoltageConfig()) module.setProcessingVoltage(knobs.get(PROCESSING_VOLTAGE));
        else GodforgeMath.calculateProcessingVoltageForModules(module, data);
        return module;
    }

    protected final CheckRecipeResult validateHeatAndVoltage(KnobValues knobs, GTRecipe recipe) {
        final MTEBaseModule module = createModule(knobs);
        if (recipe.mSpecialValue > module.getHeat()) {
            return CheckRecipeResultRegistry.insufficientHeat(recipe.mSpecialValue);
        }
        if (recipe.mEUt > module.getProcessingVoltage()) {
            return CheckRecipeResultRegistry.insufficientPower(recipe.mEUt);
        }
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    private static ForgeOfGodsData createForgeData(KnobValues knobs) {
        final ForgeOfGodsData data = new ForgeOfGodsData();
        data.setFuelConsumptionFactor(knobs.get(FUEL_FACTOR));
        data.setRingAmount(knobs.get(RING_AMOUNT));
        data.setMaxBatteryCharge(knobs.get(MAX_BATTERY_CHARGE));
        data.setInternalBattery(knobs.get(BATTERY_CHARGE));
        UPGRADES.forEach(
            (upgrade, knob) -> {
                if (knobs.get(knob)) data.getUpgrades()
                    .unlockUpgrade(upgrade);
            });
        return data;
    }

    /** Creates the calculator from the fields of this module. */
    protected OverclockCalculator createModuleCalculator() {
        // `ParallelHelper` splits an EU/t without a limit, and the overclock gets the safe processing voltage
        return new OverclockCalculator().setEUt(Long.MAX_VALUE)
            .setAmperage(Integer.MAX_VALUE)
            .setUnlimitedTierSkips()
            .setDurationModifier(getSpeedBonus())
            .setEUtDiscount(getEnergyDiscount())
            .pinParallelBudget()
            .setEUt(getSafeProcessingVoltage())
            .setDurationDecreasePerOC(getOverclockTimeFactor())
            .setParallel(getActualParallel());
    }

    // This prevents processingLogic from overflowing on energy, can be changed if/when it can handle > max long
    protected long getSafeProcessingVoltage() {
        return Math.min(getProcessingVoltage(), Long.MAX_VALUE / getActualParallel());
    }

    @Override
    public IStructureDefinition<? extends TTMultiblockBase> getStructure_EM() {
        if (this instanceof MTESmeltingModule) {
            return getStructureDefinition(GregTechAPI.sBlockCasings5, 12);
        }
        return getStructureDefinition(GodforgeCasings, 8);
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 3, 3, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        int realBudget = elementBudget >= 200 ? elementBudget : Math.min(1000, elementBudget * 5);
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 3, 3, 0, realBudget, env, false, true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 3, 3, 0, errors)) return;

        if (this instanceof MTEExoticModule) {
            checkHasOutputBus(errors);
            checkHasOutputHatch(errors);
        }
    }

    @Override
    public void onPreTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPreTick(aBaseMetaTileEntity, aTick);

        if (aBaseMetaTileEntity.isServerSide() && (aTick == 1)) {
            userUUID = processInitialSettings(aBaseMetaTileEntity);
        }
    }

    @Override
    protected boolean useMui2() {
        return true;
    }

    @Override
    protected abstract @NotNull MTEMultiBlockBaseGui<?> getGui();

    @Override
    public boolean supportsPowerPanel() {
        return false;
    }

    @Override
    public boolean supportsTerminalLeftCornerColumn() {
        return true;
    }

    @Override
    public boolean supportsInputSeparation() {
        return true;
    }

    @Override
    public boolean supportsBatchMode() {
        return true;
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public boolean willExplodeInRain() {
        return false;
    }

    private static IStructureDefinition<MTEBaseModule> getStructureDefinition(Block coilBlock, int meta) {
        return StructureDefinition.<MTEBaseModule>builder()
            .addShape(
                STRUCTURE_PIECE_MAIN,
                new String[][] { { "       ", "  BBB  ", " BBBBB ", " BB~BB ", " BBBBB ", "  BBB  ", "       " },
                    { "  CCC  ", " CFFFC ", "CFFFFFC", "CFFFFFC", "CFFFFFC", " CFFFC ", "  CCC  " },
                    { "       ", "       ", "   E   ", "  EAE  ", "   E   ", "       ", "       " },
                    { "       ", "       ", "   E   ", "  EAE  ", "   E   ", "       ", "       " },
                    { "       ", "       ", "   E   ", "  EAE  ", "   E   ", "       ", "       " },
                    { "       ", "       ", "   E   ", "  EAE  ", "   E   ", "       ", "       " },
                    { "       ", "       ", "   E   ", "  EAE  ", "   E   ", "       ", "       " },
                    { "       ", "       ", "       ", "   D   ", "       ", "       ", "       " },
                    { "       ", "       ", "       ", "   D   ", "       ", "       ", "       " },
                    { "       ", "       ", "       ", "   D   ", "       ", "       ", "       " },
                    { "       ", "       ", "       ", "   D   ", "       ", "       ", "       " },
                    { "       ", "       ", "       ", "   D   ", "       ", "       ", "       " },
                    { "       ", "       ", "       ", "   G   ", "       ", "       ", "       " } })
            .addElement('A', ofBlock(coilBlock, meta))
            .addElement(
                'B',
                GTStructureUtility
                    .ofHatchAdderOptional(MTEBaseModule::addClassicToMachineList, TEXTURE_INDEX, 1, GodforgeCasings, 0))
            .addElement('C', ofBlock(GodforgeCasings, 0))
            .addElement('D', ofBlock(GodforgeCasings, 1))
            .addElement('E', ofBlock(GodforgeCasings, 2))
            .addElement('F', ofBlock(GodforgeCasings, 3))
            .addElement('G', ofBlock(GodforgeCasings, 4))
            .build();
    }

    @Override
    public void saveNBTData(NBTTagCompound NBT) {
        NBT.setBoolean("isConnected", isConnected);
        NBT.setBoolean("isVoltageConfigUnlocked", isVoltageConfigUnlocked);
        NBT.setLong("processingVoltage", processingVoltage);
        NBT.setLong("recipeTally", recipeTally);
        NBT.setLong("currentRecipeHeat", currentRecipeHeat);
        NBT.setByteArray("powerTally", powerTally.toByteArray());
        super.saveNBTData(NBT);
    }

    @Override
    public void loadNBTData(final NBTTagCompound NBT) {
        isConnected = NBT.getBoolean("isConnected");
        isVoltageConfigUnlocked = NBT.getBoolean("isVoltageConfigUnlocked");
        processingVoltage = NBT.getLong("processingVoltage");
        recipeTally = NBT.getLong("recipeTally");
        currentRecipeHeat = NBT.getLong("currentRecipeHeat");
        powerTally = new BigInteger(NBT.getByteArray("powerTally"));
        super.loadNBTData(NBT);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister aBlockIconRegister) {
        ScreenON = Textures.BlockIcons.custom(Mods.GregTech.resourceDomain, "iconsets/GODFORGE_MODULE_ACTIVE");
        ScreenOFF = Textures.BlockIcons.custom(Mods.GregTech.resourceDomain, "iconsets/SCREEN_OFF");
        super.registerIcons(aBlockIconRegister);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean aActive, boolean aRedstone) {
        if (side == facing) {
            if (aActive) return new ITexture[] { Textures.BlockIcons.getCasingTextureForId(TEXTURE_INDEX),
                TextureFactory.builder()
                    .addIcon(ScreenON)
                    .extFacing()
                    .build(),
                TextureFactory.builder()
                    .addIcon(ScreenON)
                    .extFacing()
                    .glow()
                    .build() };
            return new ITexture[] { Textures.BlockIcons.getCasingTextureForId(TEXTURE_INDEX), TextureFactory.builder()
                .addIcon(ScreenOFF)
                .extFacing()
                .build() };
        }
        return new ITexture[] { Textures.BlockIcons.getCasingTextureForId(TEXTURE_INDEX) };
    }

    @Override
    public boolean getDefaultHasMaintenanceChecks() {
        return false;
    }

    @Override
    public GTGuiTheme getGuiTheme() {
        return GTGuiThemes.GORGE;
    }

    protected static class GorgeModuleProcessingLogic extends ProcessingLogic {

        protected final BigInteger predictDrainedEnergy(GTRecipe recipe) {
            OverclockCalculator calculator = this.createCalculator(recipe);
            ParallelHelper helper = this.createParallelHelper(recipe);
            helper.setConsumption(false);
            helper.setCalculator(calculator);
            helper.build();
            if (!helper.getResult()
                .wasSuccessful()) {
                return BigInteger.ZERO;
            }
            long eut = calculator.getConsumption();
            int duration = (int) calculateDuration(recipe, helper, calculator);
            return BigInteger.valueOf(eut)
                .multiply(BigInteger.valueOf(duration));
        }
    }
}
