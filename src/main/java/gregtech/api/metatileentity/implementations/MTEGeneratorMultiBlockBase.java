package gregtech.api.metatileentity.implementations;

import static gregtech.api.util.GTUtility.validMTEList;

import com.google.common.collect.Iterables;

import gregtech.api.logic.CalculatorCache;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.spec.MachineSpec;
import gregtech.api.util.FuelCalculator;

/** A multiblock that makes EU from fuel. {@link FuelCalculator} computes the output and the fuel use. */
public abstract class MTEGeneratorMultiBlockBase<T extends MTEGeneratorMultiBlockBase<T>>
    extends MTEExtendedPowerMultiBlockBase<T> {

    private final CalculatorCache<FuelCalculator> fuelCalculators = new CalculatorCache<>();

    protected MTEGeneratorMultiBlockBase(int id, String name, String localizedName) {
        super(id, name, localizedName);
    }

    protected MTEGeneratorMultiBlockBase(String name) {
        super(name);
    }

    /**
     * Returns the calculator of the generator for {@code knobs}. {@link FuelCalculator#forFuel} adds the numbers of
     * each fuel. The method reads only {@code knobs}, so a planner gets the numbers of a generator that isn't placed.
     */
    public FuelCalculator createFuelCalculator(KnobValues knobs) {
        return MachineSpec.of(getClass())
            .createFuelCalculator(getRegisteredMachine(), knobs);
    }

    protected final FuelCalculator readFuelCalculator() {
        return fuelCalculators.get(readKnobs(), this::createFuelCalculator);
    }

    /** Returns the EU/t that the dynamo hatches can output together. */
    public long getMaximumOutput() {
        long maximumOutput = 0;
        for (MTEHatch dynamo : Iterables.concat(validMTEList(mDynamoHatches), validMTEList(mExoticDynamoHatches))) {
            maximumOutput += dynamo.maxEUOutput() * dynamo.maxAmperesOut();
        }
        return maximumOutput;
    }

    @Override
    public boolean supportsPowerPanel() {
        // the panel is for the maximum parallel, and a generator doesn't have parallels
        return false;
    }
}
