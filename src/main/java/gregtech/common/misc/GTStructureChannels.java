package gregtech.common.misc;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import gregtech.api.logic.knob.StructureKnob;
import gregtech.api.logic.knob.StructureKnobs;
import gregtech.api.structure.IStructureChannels;

/**
 * Mods outside GT5, such as BlockRenderer6343 and CropsNH, read the structure channels of GT through this enum. Each
 * constant has the channel of a knob in {@link StructureKnobs}.
 *
 * @deprecated Use the knob of the channel in {@link StructureKnobs}.
 */
@Deprecated
public enum GTStructureChannels implements IStructureChannels {

    QFT_MANIPULATOR(StructureKnobs.QFT_MANIPULATOR),
    QFT_SHIELDING(StructureKnobs.QFT_SHIELDING),
    HEATING_COIL(StructureKnobs.COIL),
    FIELD_RESTRICTION_COIL(StructureKnobs.FIELD_RESTRICTION_COIL),
    BOROGLASS(StructureKnobs.GLASS),
    PRASS_UNIT_CASING(StructureKnobs.PRECISE_UNIT_CASING),
    METAL_MACHINE_CASING(StructureKnobs.METAL_MACHINE_CASING),
    TIER_MACHINE_CASING(StructureKnobs.MACHINE_CASING),
    TIER_CASING(StructureKnobs.CASING_TIER),
    SOLENOID(StructureKnobs.SOLENOID),
    LSC_CAPACITOR(StructureKnobs.LSC_CAPACITOR),
    STRUCTURE_HEIGHT(StructureKnobs.HEIGHT),
    STRUCTURE_LENGTH(StructureKnobs.LENGTH),
    PIPE_CASING(StructureKnobs.PIPE_CASING),
    ITEM_PIPE_CASING(StructureKnobs.ITEM_PIPE_CASING),
    PSS_CELL(StructureKnobs.PSS_CELL),
    SYNCHROTRON_ANTENNA(StructureKnobs.SYNCHROTRON_ANTENNA),
    SE_MOTOR(StructureKnobs.SPACE_ELEVATOR_MOTOR),
    EOH_COMPRESSION(StructureKnobs.EOH_COMPRESSION),
    EOH_STABILISATION(StructureKnobs.EOH_STABILISATION),
    EOH_DILATION(StructureKnobs.EOH_TIME_DILATION),
    HATCH(StructureKnobs.HATCH),
    TFFT_FIELD(StructureKnobs.TFFT_FIELD),
    EIC_PISTON(StructureKnobs.PISTON_BLOCK),
    ALCHEMICAL_CASING(StructureKnobs.ALCHEMICAL_CASING),
    ALCHEMICAL_CONSTRUCT(StructureKnobs.ALCHEMICAL_CONSTRUCT),
    SUPER_CHEST(StructureKnobs.SUPER_CHEST),
    MAGNETIC_CHASSIS(StructureKnobs.MAGNETIC_CHASSIS),
    COMPONENT_ASSEMBLYLINE_CASING(StructureKnobs.COMPONENT_CASING),
    LES_ESSENTIA_CELL(StructureKnobs.ESSENTIA_CELL),
    COKE_OVEN_CASING(StructureKnobs.COKE_OVEN_CASING);

    private final StructureKnob<?> knob;

    GTStructureChannels(StructureKnob<?> knob) {
        this.knob = knob;
    }

    @Override
    public String get() {
        return knob.channel();
    }

    @Override
    public String getDefaultTooltip() {
        return StatCollector.translateToLocal(knob.nameKey);
    }

    @Override
    public void registerAsIndicator(ItemStack indicator, int channelValue) {
        knob.registerAsIndicator(indicator, channelValue);
    }
}
