package gregtech.api.logic.knob;

import java.util.function.BiConsumer;
import java.util.function.Function;

import com.gtnewhorizon.structurelib.structure.IStructureElement;

import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;

/**
 * Creates the structure element of a knob whose blocks come from several mods, such as heating coils. The element reads
 * and writes the knob value of the machine with {@code getter} and {@code setter}.
 */
@FunctionalInterface
public interface StructureElementFactory<T> {

    IStructureElement<MTEMultiBlockBase> createElement(BiConsumer<MTEMultiBlockBase, T> setter,
        Function<MTEMultiBlockBase, T> getter);
}
