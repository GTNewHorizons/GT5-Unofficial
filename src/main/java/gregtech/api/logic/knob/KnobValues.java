package gregtech.api.logic.knob;

import static gregtech.api.enums.GTValues.V;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import javax.annotation.Nullable;

import gregtech.api.enums.VoltageIndex;
import gregtech.api.logic.MachineMode;
import gregtech.api.util.GTUtility;

/** Has one value for each knob of a machine, and the energy numbers of the machine. */
public final class KnobValues {

    private final Map<String, Object> values;
    @Nullable
    private final Energy liveEnergy;

    public KnobValues() {
        this(Collections.emptyMap(), null);
    }

    KnobValues(Map<String, Object> values, @Nullable Energy liveEnergy) {
        this.values = values;
        this.liveEnergy = liveEnergy;
    }

    /**
     * Returns a copy with {@code value} for {@code knob}. The copy for a new energy hatch value doesn't have the energy
     * numbers of the placed machine.
     */
    public <T> KnobValues with(Knob<T> knob, T value) {
        final Map<String, Object> copy = new HashMap<>(values);
        copy.put(knob.id, value);

        final boolean isEnergyKnob = knob.id.equals(Knobs.ENERGY_HATCH.id)
            || knob.id.equals(Knobs.ENERGY_HATCH_COUNT.id);
        return new KnobValues(Collections.unmodifiableMap(copy), isEnergyKnob ? null : liveEnergy);
    }

    /** Returns a copy with the value at {@code index} in {@link Knob#values} for {@code knob}. */
    public <T> KnobValues withValueAt(Knob<T> knob, int index) {
        return with(
            knob,
            knob.values()
                .get(index));
    }

    /** @throws IllegalArgumentException when the machine doesn't have modes */
    public MachineMode mode() {
        if (!values.containsKey(Knobs.MODE_ID)) throw new IllegalArgumentException("the machine doesn't have modes");
        return (MachineMode) values.get(Knobs.MODE_ID);
    }

    /** @throws IllegalArgumentException when {@code knob} isn't in the knob list of the machine */
    @SuppressWarnings("unchecked")
    public <T> T get(Knob<T> knob) {
        if (!values.containsKey(knob.id)) throw new IllegalArgumentException("knob " + knob.id + " isn't declared");
        return (T) values.get(knob.id);
    }

    /** Returns the position of the value of {@code knob} in {@link Knob#values}, or -1 when the value isn't there. */
    public int index(Knob<?> knob) {
        return knob.values()
            .indexOf(get(knob));
    }

    public long voltage() {
        return getEnergy().voltage();
    }

    public long amperage() {
        return getEnergy().amperage();
    }

    public long maxInputAmperage() {
        return getEnergy().maxInputAmperage();
    }

    public long maxInputVoltage() {
        return getEnergy().maxInputVoltage();
    }

    public long maxInputEu() {
        return getEnergy().maxInputEu();
    }

    public int inputEuTier() {
        return (int) GTUtility.log4(maxInputEu() / V[VoltageIndex.ULV]);
    }

    private Energy getEnergy() {
        if (liveEnergy != null) return liveEnergy;

        final EnergyHatch hatch = get(Knobs.ENERGY_HATCH);
        final int count = get(Knobs.ENERGY_HATCH_COUNT);
        final long maxInputAmperage = hatch.amperage() * count;
        final long amperage = count == 1 && !hatch.isExotic() ? 1 : maxInputAmperage;
        return new Energy(V[hatch.tier()], amperage, maxInputAmperage, V[hatch.tier()] * count, hatch.getEUt() * count);
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof KnobValues knobs)) return false;
        return values.equals(knobs.values) && Objects.equals(liveEnergy, knobs.liveEnergy);
    }

    @Override
    public int hashCode() {
        return Objects.hash(values, liveEnergy);
    }

    /**
     * The energy numbers of a placed machine come from these methods of the machine:
     * <ul>
     * <li>{@code voltage}: {@code getAverageInputVoltage()}
     * <li>{@code amperage}: 1 for a lone regular energy hatch, otherwise {@code getMaxInputAmps()}
     * <li>{@code maxInputAmperage}: {@code getMaxInputAmps()}
     * <li>{@code maxInputVoltage}: {@code getMaxInputVoltage()}
     * <li>{@code maxInputEu}: {@code getMaxInputEu()}
     * </ul>
     */
    public record Energy(long voltage, long amperage, long maxInputAmperage, long maxInputVoltage, long maxInputEu) {}
}
