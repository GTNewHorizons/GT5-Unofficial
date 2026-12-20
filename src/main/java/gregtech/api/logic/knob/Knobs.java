package gregtech.api.logic.knob;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

import org.apache.commons.lang3.tuple.Pair;

import com.gtnewhorizon.structurelib.structure.IStructureElement;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.TieredVariant;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.logic.MachineMode;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.util.GTStructureUtility;
import gregtech.api.util.GlassTier;
import gregtech.common.blocks.BlockCasings5;
import gregtech.common.misc.GTStructureChannels;

/** The knobs that many machines share. */
public final class Knobs {

    public static final Knob<EnergyHatch> ENERGY_HATCH = Knob
        .ofValues("gregtech:energy_hatch", EnergyHatch::readRegisteredHatches, EnergyHatch::getName)
        .inItem("gt.knob.place.energy_hatch", EnergyHatch::getItem);
    public static final Knob<Integer> ENERGY_HATCH_COUNT = Knob.ofInt("gregtech:energy_hatch_count", 1, 16)
        .countOf(ENERGY_HATCH);
    // the coil hint of a structure sets channel value 1 to the LV coil
    public static final Knob<HeatingCoilLevel> COIL = Knob
        .ofValues("gregtech:coil", readCoilLevels(), HeatingCoilLevel::getName)
        .inStructure(GTStructureChannels.HEATING_COIL, Knobs::getCoilBlock)
        .withElement(new StructureElementFactory<>() {

            @Override
            public <M extends MTEMultiBlockBase> IStructureElement<M> createElement(
                BiConsumer<M, HeatingCoilLevel> setter, Function<M, HeatingCoilLevel> getter) {
                return GTStructureUtility.ofCoil(setter, getter);
            }
        });
    // GlassTier.getGlassList() sets channel value 1 to the HV glass
    public static final Knob<Integer> GLASS = Knob.ofInt("gregtech:glass", VoltageIndex.HV, VoltageIndex.UXV)
        .inStructure(GTStructureChannels.BOROGLASS, Knobs::getGlassBlock)
        .withElement(new StructureElementFactory<>() {

            // a glass tier has blocks of several mods
            @Override
            public <M extends MTEMultiBlockBase> IStructureElement<M> createElement(BiConsumer<M, Integer> setter,
                Function<M, Integer> getter) {
                return GTStructureUtility.chainAllGlasses(-1, setter, machine -> {
                    final Integer tier = getter.apply(machine);
                    return tier == null ? -1 : tier;
                });
            }
        });
    public static final Knob<Integer> HEIGHT = Knob.ofInt("gregtech:height", 1, 256)
        .inStructure(GTStructureChannels.STRUCTURE_HEIGHT);
    public static final Knob<Integer> SOLENOID = Knob.ofInt("gregtech:solenoid", VoltageIndex.MV, VoltageIndex.UMV)
        .inStructure(
            GTStructureChannels.SOLENOID,
            tier -> new ItemStack(GregTechAPI.sSolenoidCoilCasings, 1, tier - VoltageIndex.MV))
        .withElement(new StructureElementFactory<>() {

            // the solenoid level of a block is the voltage tier of the block
            @Override
            public <M extends MTEMultiBlockBase> IStructureElement<M> createElement(BiConsumer<M, Integer> setter,
                Function<M, Integer> getter) {
                final BiConsumer<M, Byte> levelSetter = (machine, level) -> setter.accept(machine, (int) level);
                return GTStructureUtility.ofSolenoidCoil(levelSetter, machine -> {
                    final Integer tier = getter.apply(machine);
                    return tier == null ? null : tier.byteValue();
                });
            }
        });
    public static final Knob<Boolean> EXOTIC_ENERGY_HATCH = Knob.ofBoolean("gregtech:exotic_energy_hatch");
    public static final Knob<Integer> ITEM_PIPE_CASING = Knob.ofInt("gregtech:item_pipe_casing", 1, 8)
        .inStructure(
            GTStructureChannels.ITEM_PIPE_CASING,
            tier -> new ItemStack(GregTechAPI.sBlockCasings11, 1, tier - 1));
    public static final Knob<Integer> PIPE_CASING = Knob.ofInt("gregtech:pipe_casing", 1, 10)
        .inStructure(GTStructureChannels.PIPE_CASING, Knobs::getFluidPipeCasing);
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

    private static List<HeatingCoilLevel> readCoilLevels() {
        final List<HeatingCoilLevel> levels = Arrays.asList(HeatingCoilLevel.values());
        return levels.subList(HeatingCoilLevel.LV.ordinal(), levels.size());
    }

    private static ItemStack getFluidPipeCasing(int tier) {
        if (tier <= 4) return new ItemStack(GregTechAPI.sBlockCasings2, 1, tier + 11);
        return new ItemStack(GregTechAPI.sBlockCasings14, 1, tier + 5);
    }

    private static ItemStack getCoilBlock(HeatingCoilLevel level) {
        return new ItemStack(GregTechAPI.sBlockCasings5, 1, BlockCasings5.getMetaFromCoilHeat(level));
    }

    private static ItemStack getGlassBlock(int glassTier) {
        final Pair<Block, Integer> glass = GlassTier.getGlassList()
            .get(glassTier - VoltageIndex.HV);
        return new ItemStack(glass.getLeft(), 1, glass.getRight());
    }
}
