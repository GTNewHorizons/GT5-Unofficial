package gregtech.api.logic.knob;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

import org.apache.commons.lang3.tuple.Pair;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.util.GTStructureUtility;
import gregtech.api.util.GlassTier;
import gregtech.common.blocks.BlockCasings5;

/**
 * Each structure channel has a knob in this class. Block classes read these knobs when they register their blocks as
 * channel indicators, so this class doesn't load the classes of the other knobs, such as {@link TurbineRotor}.
 */
public final class StructureKnobs {

    // the coil hint of a structure sets channel value 1 to the LV coil
    public static final StructureKnob<HeatingCoilLevel> COIL = StructureKnob
        .ofValues("gregtech:coil", "coil", readCoilLevels(), HeatingCoilLevel::getName)
        .withBlock(StructureKnobs::getCoilBlock)
        .withElement(GTStructureUtility::ofCoil);
    // GlassTier.getGlassList() sets channel value 1 to the HV glass
    public static final StructureKnob<Integer> GLASS = StructureKnob
        .ofTier("gregtech:glass", "glass", VoltageIndex.HV, VoltageIndex.UXV)
        .withBlock(StructureKnobs::getGlassBlock)
        // a glass tier has blocks of several mods
        .withElement((setter, getter) -> GTStructureUtility.chainAllGlasses(-1, setter, machine -> {
            final Integer tier = getter.apply(machine);
            return tier == null ? -1 : tier;
        }));
    public static final StructureKnob<Integer> HEIGHT = StructureKnob.ofSize("gregtech:height", "height", 1, 256);
    public static final StructureKnob<Integer> LENGTH = StructureKnob.ofSize("gregtech:length", "length", 1, 256);
    public static final StructureKnob<Integer> SOLENOID = StructureKnob
        .ofTier("gregtech:solenoid", "solenoid", VoltageIndex.MV, VoltageIndex.UMV)
        .withBlock(tier -> new ItemStack(GregTechAPI.sSolenoidCoilCasings, 1, tier - VoltageIndex.MV))
        // the solenoid level of a block is the voltage tier of the block
        .withElement((setter, getter) -> {
            final BiConsumer<MTEMultiBlockBase, Byte> levelSetter = (machine, level) -> setter
                .accept(machine, (int) level);
            return GTStructureUtility.ofSolenoidCoil(levelSetter, machine -> {
                final Integer tier = getter.apply(machine);
                return tier == null ? null : tier.byteValue();
            });
        });
    public static final StructureKnob<Integer> ITEM_PIPE_CASING = StructureKnob
        .ofTier("gregtech:item_pipe_casing", "item_pipe", 1, 8)
        .withBlock(tier -> new ItemStack(GregTechAPI.sBlockCasings11, 1, tier - 1));
    public static final StructureKnob<Integer> PIPE_CASING = StructureKnob.ofTier("gregtech:pipe_casing", "pipe", 1, 10)
        .withBlock(StructureKnobs::getFluidPipeCasing);
    /** `HatchElementBuilder` skips the hatches of a survival build when the trigger item doesn't have this channel. */
    public static final StructureKnob<Boolean> HATCH = StructureKnob.ofSwitch("gregtech:hatch_placement", "gt_hatch");
    public static final StructureKnob<Integer> MACHINE_CASING = StructureKnob
        .ofTier("gregtech:machine_casing", "machine_casing", VoltageIndex.ULV, VoltageIndex.UHV);
    // `CasingTier.addCasing()` registers the ULV machine casing at channel value 1
    public static final StructureKnob<Integer> CASING_TIER = StructureKnob
        .ofTier("gregtech:casing_tier", "casing", 1, 15);
    public static final StructureKnob<Integer> METAL_MACHINE_CASING = StructureKnob
        .ofTier("gregtech:chemical_plant_casing_tier", "casing", 0, 7);
    public static final StructureKnob<Integer> ALCHEMICAL_CASING = StructureKnob
        .ofTier("gregtech:entropic_casing_tier", "casing", 0, 2);
    public static final StructureKnob<Integer> ALCHEMICAL_CONSTRUCT = StructureKnob
        .ofTier("gregtech:entropic_construct_tier", "construct", 0, 1);
    public static final StructureKnob<Integer> COKE_OVEN_CASING = StructureKnob
        .ofTier("gregtech:coke_oven_tier", "coke_oven_casing", 0, 1);
    public static final StructureKnob<Integer> FIELD_RESTRICTION_COIL = StructureKnob
        .ofTier("gregtech:naquadah_fuel_refinery_coil_tier", "field_restriction_coil", 1, 4);
    public static final StructureKnob<Integer> PISTON_BLOCK = StructureKnob
        .ofTier("gregtech:piston_tier", "piston_block", 1, 5);
    public static final StructureKnob<Integer> SUPER_CHEST = StructureKnob
        .ofTier("gregtech:super_chest", "super_chest", 1, 10);
    public static final StructureKnob<Integer> MAGNETIC_CHASSIS = StructureKnob
        .ofTier("gregtech:foundry_tier", "chassis", 1, 3);
    public static final StructureKnob<Integer> QFT_MANIPULATOR = StructureKnob
        .ofTier("gregtech:quantum_force_transformer_crafting_tier", "manipulator", 1, 4);
    public static final StructureKnob<Integer> QFT_SHIELDING = StructureKnob
        .ofTier("gregtech:quantum_force_transformer_focusing_tier", "shielding", 1, 4);
    public static final StructureKnob<Integer> PSS_CELL = StructureKnob.ofTier("gregtech:pss_cell", "cell", 1, 6);
    // `Loaders` registers the Imprecise Electronic Unit Casing at channel value 1
    public static final StructureKnob<Integer> PRECISE_UNIT_CASING = StructureKnob
        .ofTier("goodgenerator:precise_assembler_casing_tier", "unit_casing", -1, 3);
    public static final StructureKnob<Integer> COMPONENT_CASING = StructureKnob
        .ofTier("goodgenerator:component_assembly_line_casing", "component_casing", 0, 13);
    public static final StructureKnob<Integer> ESSENTIA_CELL = StructureKnob
        .ofTier("goodgenerator:essentia_cell", "essentia_cell", 1, 4);
    public static final StructureKnob<Integer> LSC_CAPACITOR = StructureKnob
        .ofTier("kekztech:lsc_capacitor", "capacitor", 1, 10);
    public static final StructureKnob<Integer> TFFT_FIELD = StructureKnob.ofTier("kekztech:tfft_field", "field", 1, 10);
    public static final StructureKnob<Integer> SYNCHROTRON_ANTENNA = StructureKnob
        .ofTier("gtnhlanth:synchrotron_antenna", "antenna", 1, 2);
    public static final StructureKnob<Integer> SPACE_ELEVATOR_MOTOR = StructureKnob
        .ofTier("gtnhintergalactic:space_elevator_motor", "motor", 1, 5);
    public static final StructureKnob<Integer> EOH_COMPRESSION = StructureKnob
        .ofTier("tectech:eoh_compression", "spacetime_compression", 0, 8);
    public static final StructureKnob<Integer> EOH_STABILISATION = StructureKnob
        .ofTier("tectech:eoh_stabilisation", "stabilisation", 0, 8);
    public static final StructureKnob<Integer> EOH_TIME_DILATION = StructureKnob
        .ofTier("tectech:eoh_time_dilation", "time_dilation", 0, 8);

    private StructureKnobs() {}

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
