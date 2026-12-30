package gregtech.api.logic.knob;

import java.util.AbstractList;
import java.util.List;
import java.util.function.Supplier;

import javax.annotation.Nullable;

/** Reads the elements on first use. Mods register hatches, materials, and fluids after the class of a knob loads. */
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
