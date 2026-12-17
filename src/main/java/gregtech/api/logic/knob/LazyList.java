package gregtech.api.logic.knob;

import java.util.AbstractList;
import java.util.List;
import java.util.function.Supplier;

import javax.annotation.Nullable;

/**
 * Mods register hatches, materials, and fluids after the class of a knob loads, so the list reads them on first use.
 */
final class LazyList<T> extends AbstractList<T> {

    private final Supplier<List<T>> reader;
    @Nullable
    private List<T> elements;

    LazyList(Supplier<List<T>> reader) {
        this.reader = reader;
    }

    @Override
    public T get(int index) {
        return getElements().get(index);
    }

    @Override
    public int size() {
        return getElements().size();
    }

    private List<T> getElements() {
        if (elements == null) elements = reader.get();
        return elements;
    }
}
