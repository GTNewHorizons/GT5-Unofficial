package tectech.thing.metaTileEntity.multi.base;

import static gregtech.api.util.GTUtility.validMTEList;

import javax.annotation.Nullable;

import com.google.common.collect.Iterables;

import gregtech.api.logic.CalculatorCache;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.spec.MachineSpec;
import gregtech.api.metatileentity.implementations.MTEGeneratorMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatchDynamo;
import gregtech.api.util.FuelCalculator;

/** A TecTech multiblock that makes EU from fuel. {@link MTEGeneratorMultiBlockBase} is the GregTech version. */
public abstract class TTGeneratorMultiblockBase extends TTMultiblockBase {

    private final CalculatorCache<FuelCalculator> fuelCalculators = new CalculatorCache<>();

    protected TTGeneratorMultiblockBase(int id, String name, String localizedName) {
        super(id, name, localizedName);
    }

    protected TTGeneratorMultiblockBase(String name) {
        super(name);
    }

    /** See {@link MTEGeneratorMultiBlockBase#createFuelCalculator}. */
    public FuelCalculator createFuelCalculator(KnobValues knobs) {
        return MachineSpec.of(getClass())
            .createFuelCalculator(getRegisteredMachine(), knobs);
    }

    protected final FuelCalculator readFuelCalculator() {
        return fuelCalculators.get(readKnobs(), this::createFuelCalculator);
    }

    /**
     * Adds {@code outputEUt} to the first dynamo hatch, up to the capacity of the hatch. The method is for a structure
     * with one dynamo hatch.
     *
     * @return false when the structure doesn't have a dynamo hatch, or when the hatch can't output {@code outputEUt}
     */
    protected final boolean addOutputToOnlyDynamo(long outputEUt) {
        final MTEHatchDynamo dynamo = getFirstDynamo();
        if (dynamo == null || outputEUt > dynamo.maxEUOutput() * dynamo.maxAmperesOut()) return false;

        final long storedEU = dynamo.getBaseMetaTileEntity()
            .getStoredEU();
        dynamo.setEUVar(Math.min(dynamo.maxEUStore(), storedEU + outputEUt));
        return true;
    }

    @Nullable
    protected final MTEHatchDynamo getFirstDynamo() {
        return Iterables.getFirst(Iterables.concat(validMTEList(mDynamoHatches), validMTEList(eDynamoMulti)), null);
    }
}
