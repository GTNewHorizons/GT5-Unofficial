package gregtech.api.logic.knob;

import java.util.function.BiConsumer;
import java.util.function.Function;

import com.gtnewhorizon.structurelib.structure.IStructureElement;

import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;

/**
 * {@link StructureKnob#element} calls the factory of a knob whose blocks include blocks of other mods, such as heating
 * coils. The setter and the getter write and read the knob state of the machine.
 */
@FunctionalInterface
public interface StructureElementFactory<T> {

    IStructureElement<MTEMultiBlockBase> createElement(BiConsumer<MTEMultiBlockBase, T> setter,
        Function<MTEMultiBlockBase, T> getter);
}
