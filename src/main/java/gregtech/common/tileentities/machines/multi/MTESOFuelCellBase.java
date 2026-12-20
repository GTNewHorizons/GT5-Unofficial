package gregtech.common.tileentities.machines.multi;

import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_HEAT_EXCHANGER;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_HEAT_EXCHANGER_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_HEAT_EXCHANGER_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_HEAT_EXCHANGER_GLOW;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import javax.annotation.Nonnull;

import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;

import gregtech.api.enums.Materials;
import gregtech.api.enums.Textures;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.tileentity.FuelGenerator;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.CalculatorCache;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.spec.MachineSpec;
import gregtech.api.metatileentity.implementations.MTEEnhancedMultiBlockBase;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.FuelCalculator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

public abstract class MTESOFuelCellBase<T extends MTESOFuelCellBase<T>> extends MTEEnhancedMultiBlockBase<T>
    implements ISurvivalConstructable, ICasingTextureProvider, FuelGenerator {

    private final int steamPerTick;
    private final int oxygenPerTick;
    private final int euPerTick;
    private final CalculatorCache<FuelCalculator> fuelCalculators = new CalculatorCache<>();

    protected int glassTier = -1;
    protected int casingCount = 0;
    protected static final String STRUCTURE_PIECE_MAIN = "main";

    // spotless:off
    protected static final String[][] structure = new String[][] {
        { "CCC", "SSS", "SSS", "SSS", "CCC" },
        { "C~C", "GEG", "GEG", "GEG", "CDC" },
        { "CCC", "SSS", "SSS", "SSS", "CCC" },};
    // spotless:on

    public static final MachineSpec<?> SPEC = MachineSpec.builder(MTESOFuelCellBase.class)
        .withoutEnergyHatches()
        .build();

    protected MTESOFuelCellBase(int id, String langKey, String regionalName, int steamPerTick, int oxygenPerTick,
        int aEUPerTick) {
        super(id, langKey, regionalName);
        this.steamPerTick = steamPerTick;
        this.oxygenPerTick = oxygenPerTick;
        this.euPerTick = aEUPerTick;
    }

    public MTESOFuelCellBase(String langKey, int steamPerTick, int oxygenPerTick, int euPerTick) {
        super(langKey);
        this.steamPerTick = steamPerTick;
        this.oxygenPerTick = oxygenPerTick;
        this.euPerTick = euPerTick;
    }

    @Override
    public boolean supportsPowerPanel() {
        return false;
    }

    public abstract float getFuelEffiencyMultiplier(GTRecipe fuel);

    public abstract FluidStack getSteamOutput(long stackSize);

    // the generator doesn't have energy hatches

    @Override
    public FuelCalculator createFuelCalculator(KnobValues knobs) {
        return new FuelCalculator()
            .setFuelUse(fuel -> (int) (euPerTick / (fuel.mSpecialValue * getFuelEffiencyMultiplier(fuel))))
            .setOutput((fuel, fuelUse, litres) -> euPerTick);
    }

    @Nonnull
    @Override
    public CheckRecipeResult checkProcessing() {
        final ArrayList<FluidStack> storedFluids = super.getStoredFluids();
        final FuelCalculator fuelCalculator = fuelCalculators.get(readKnobs(), this::createFuelCalculator);
        Collection<GTRecipe> validFuels = RecipeMaps.gasTurbineFuels.getAllRecipes();

        for (FluidStack hatchFluid : storedFluids) {
            for (GTRecipe fuel : validFuels) {
                FluidStack liquid;
                if ((liquid = GTUtility.getFluidForFilledItem(fuel.getRepresentativeInput(0), true)) != null
                    && hatchFluid.isFluidEqual(liquid)) {

                    liquid.amount = (int) fuelCalculator.forFuel(fuel)
                        .getFuelUse();

                    if (this.depleteInput(liquid)) {

                        if (!this.depleteInput(Materials.Oxygen.getGas(this.oxygenPerTick))) {
                            this.mEUt = 0;
                            this.mEfficiency = 0;
                            return CheckRecipeResultRegistry.NO_FUEL_FOUND;
                        }

                        this.mEUt = this.euPerTick;
                        this.mMaxProgresstime = 1;
                        this.mEfficiencyIncrease = 10;
                        if (this.mEfficiency > 0) {
                            float steamEfficiency = (float) this.mEfficiency / getMaxEfficiency(null);
                            this.addOutputPartial(getSteamOutput((int) (this.steamPerTick * steamEfficiency)));
                        }
                        return CheckRecipeResultRegistry.GENERATING;
                    }
                }
            }
        }

        this.mEUt = 0;
        this.mEfficiency = 0;
        return CheckRecipeResultRegistry.NO_FUEL_FOUND;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean active, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            facing,
            active,
            OVERLAY_FRONT_HEAT_EXCHANGER,
            OVERLAY_FRONT_HEAT_EXCHANGER_GLOW,
            OVERLAY_FRONT_HEAT_EXCHANGER_ACTIVE,
            OVERLAY_FRONT_HEAT_EXCHANGER_ACTIVE_GLOW);
    }

    @Override
    public void checkMachine(IGregTechTileEntity thisController, ItemStack guiSlotItem, List<StructureError> errors) {
        this.casingCount = 0;
        this.glassTier = -1;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 1, 1, 0, errors)) return;
        checkCasingMin(errors, this.casingCount, 12);
        checkHasMaintenanceHatch(errors);
        checkHasInputHatch(errors);
        checkHasOutputHatch(errors);

        if (this.glassTier < VoltageIndex.EV) {
            errors.add(StructureErrors.glassTierNotEnough(VoltageIndex.EV));
        }
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 1, 1, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 1, 1, 0, elementBudget, env, false, true);
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    @Override
    public boolean showRecipeTextInGUI() {
        return false;
    }
}
