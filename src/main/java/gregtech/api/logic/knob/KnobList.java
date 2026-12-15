package gregtech.api.logic.knob;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import javax.annotation.Nullable;

/**
 * Pairs each knob of {@code declareKnobs()} with a getter. A getter reads the value of the knob from a placed machine.
 */
public final class KnobList {

    private final List<Entry<?>> entries = new ArrayList<>();

    public <T> KnobList add(Knob<T> knob, Supplier<T> getter) {
        entries.add(new Entry<>(knob, getter));
        return this;
    }

    public List<Knob<?>> getKnobs() {
        final List<Knob<?>> knobs = new ArrayList<>(entries.size());
        for (Entry<?> entry : entries) knobs.add(entry.knob());
        return Collections.unmodifiableList(knobs);
    }

    /** Calls each getter. */
    public KnobValues readValues(@Nullable KnobValues.Energy liveEnergy) {
        final Map<String, Object> values = new HashMap<>();
        for (Entry<?> entry : entries) values.put(
            entry.knob().id,
            entry.getter()
                .get());
        return new KnobValues(Collections.unmodifiableMap(values), liveEnergy);
    }

    private record Entry<T> (Knob<T> knob, Supplier<T> getter) {}
}
