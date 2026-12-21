package gregtech.api.logic.knob;

import java.util.List;

import gregtech.api.enums.TieredVariant;
import gregtech.api.logic.MachineMode;

/** The knobs that many machines share. {@link StructureKnobs} has the knobs of the structure channels. */
public final class Knobs {

    public static final Knob<EnergyHatch> ENERGY_HATCH = Knob
        .ofValues("gregtech:energy_hatch", EnergyHatch::readRegisteredHatches, EnergyHatch::getName)
        .inItem("gt.knob.place.energy_hatch", EnergyHatch::getItem);
    public static final Knob<Integer> ENERGY_HATCH_COUNT = Knob.ofInt("gregtech:energy_hatch_count", 1, 16)
        .countOf(ENERGY_HATCH);
    /**
     * The axis of a tooltip line of a stat that changes with {@link KnobValues#inputEuTier}. The knob isn't in a spec.
     * The log4 of a long is at most 31.
     */
    public static final Knob<Integer> INPUT_EU_TIER = Knob.ofInt("gregtech:input_eu_tier", 0, 31);
    public static final Knob<Boolean> EXOTIC_ENERGY_HATCH = Knob.ofBoolean("gregtech:exotic_energy_hatch");
    public static final Knob<Boolean> ENGINE_BOOST = Knob.ofBoolean("gregtech:engine_boost");
    /** The engine efficiency reaches 100 at {@code getMaxEfficiency()}. */
    public static final Knob<Integer> ENGINE_EFFICIENCY = Knob.ofInt("gregtech:engine_efficiency", 0, 100);
    public static final Knob<TurbineRotor> TURBINE_ROTOR = Knob
        .ofValues("gregtech:turbine_rotor", TurbineRotor::createRotors, TurbineRotor::getName)
        .inItem("gt.knob.place.turbine_rotor", TurbineRotor::getItem);
    /** The screwdriver setting of a turbine. */
    public static final Knob<Boolean> LOOSE_FIT = Knob.ofBoolean("gregtech:loose_fit");
    public static final Knob<TieredVariant> STEAM_TIER = Knob
        .ofValues("gregtech:steam_tier", List.of(TieredVariant.BRONZE, TieredVariant.STEEL), TieredVariant::toString);
    static final String MODE_ID = "gregtech:mode";

    private Knobs() {}

    public static Knob<MachineMode> mode(List<MachineMode> modes) {
        return Knob.ofValues(MODE_ID, modes, MachineMode::nameKey);
    }
}
