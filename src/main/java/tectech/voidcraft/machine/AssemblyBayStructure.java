package tectech.voidcraft.machine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;

import java.util.ArrayList;
import java.util.List;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.metatileentity.implementations.MTEEnhancedMultiBlockBase;
import gregtech.api.structure.error.StructureError;
import tectech.thing.block.BlockQuantumGlass;
import tectech.thing.metaTileEntity.multi.base.TTMultiblockBase;
import tectech.voidcraft.block.BlockAssemblyBayCasing;
import tectech.voidcraft.machine.AssemblyBayLayout.Kind;
import tectech.voidcraft.machine.AssemblyBayLayout.Piece;

/**
 * The StructureLib side of the assembly bay (see {@link AssemblyBayLayout}): one {@code room} piece (the fixed
 * control room — the controller and the hatch slots) plus one {@code bayN} piece per tier, and the tier check
 * (the room first, then the largest complete bay).
 */
public final class AssemblyBayStructure {

    /** The control room piece (identical at every tier). */
    public static final String ROOM = "room";

    private AssemblyBayStructure() {}

    /** @return the bay piece name for the tier (1..{@link AssemblyBayLayout#TIERS}) */
    public static String bay(int tier) {
        return "bay" + tier;
    }

    /**
     * The structure definition for an assembler of the given kind: the room and the three bays, with the bay
     * casings, Quantum Glass windows, and hatch slots (energy, maintenance, input bus, output bus — or white hull).
     */
    public static <T extends TTMultiblockBase> IStructureDefinition<T> define(Class<T> type, Kind kind) {
        final StructureDefinition.Builder<T> builder = StructureDefinition.<T>builder()
            .addShape(ROOM, transpose(AssemblyBayLayout.roomPiece(kind).shape));
        for (int tier = 1; tier <= AssemblyBayLayout.TIERS; tier++) {
            builder.addShape(bay(tier), transpose(AssemblyBayLayout.bayPiece(kind, tier).shape));
        }
        final BlockAssemblyBayCasing casing = BlockAssemblyBayCasing.INSTANCE;
        return builder.addElement(AssemblyBayLayout.HULL, ofBlock(casing, BlockAssemblyBayCasing.HULL))
            .addElement(AssemblyBayLayout.DECK, ofBlock(casing, BlockAssemblyBayCasing.DECK))
            .addElement(AssemblyBayLayout.FRAME, ofBlock(casing, BlockAssemblyBayCasing.FRAME))
            .addElement(AssemblyBayLayout.LIGHT, ofBlock(casing, BlockAssemblyBayCasing.LIGHT))
            .addElement(AssemblyBayLayout.PROJECTOR, ofBlock(casing, BlockAssemblyBayCasing.PROJECTOR))
            .addElement(AssemblyBayLayout.GLASS, ofBlock(BlockQuantumGlass.INSTANCE, 0))
            .addElement(
                AssemblyBayLayout.HATCH,
                buildHatchAdder(type)
                    .atLeast(Energy.or(TTMultiblockBase.HatchElement.EnergyMulti), Maintenance, InputBus, OutputBus)
                    .casingIndex(BlockAssemblyBayCasing.TEXTURE_ID_BASE + BlockAssemblyBayCasing.HULL)
                    .hint(1)
                    .buildAndChain(ofBlock(casing, BlockAssemblyBayCasing.HULL)))
            .build();
    }

    /**
     * Check the assembler's structure: the control room, then the bays from the largest tier down — the first
     * complete bay is the tier. On failure the room's errors, or (room fine, no bay complete) the tier-1 bay's
     * errors, are reported.
     *
     * @return the formed tier (1..{@link AssemblyBayLayout#TIERS}), or 0 when the structure is incomplete
     */
    public static int checkTier(MTEEnhancedMultiBlockBase<?> mte, Kind kind, List<StructureError> errors) {
        final Piece room = AssemblyBayLayout.roomPiece(kind);
        if (!mte.checkPiece(ROOM, room.offsetA, room.offsetB, room.offsetC, errors)) {
            return 0;
        }
        for (int tier = AssemblyBayLayout.TIERS; tier >= 1; tier--) {
            final Piece bay = AssemblyBayLayout.bayPiece(kind, tier);
            final List<StructureError> tierErrors = new ArrayList<>();
            if (mte.checkPiece(bay(tier), bay.offsetA, bay.offsetB, bay.offsetC, tierErrors)) {
                return tier;
            }
            if (tier == 1) {
                errors.addAll(tierErrors);
            }
        }
        return 0;
    }

    /**
     * The shared structure tooltip: the three tiers' build volumes, the largest tier's size, the per-tier block
     * counts, and where the hatches go.
     *
     * @param machineType the machine-type line (already translated)
     * @param markdown    the markdown tooltip page name (gregtech domain)
     */
    public static gregtech.api.util.MultiblockTooltipBuilder tooltip(Kind kind, String machineType, String markdown) {
        final gregtech.api.util.MultiblockTooltipBuilder tt = new gregtech.api.util.MultiblockTooltipBuilder();
        final int[] size = AssemblyBayLayout.size(kind, AssemblyBayLayout.TIERS);
        final String[] volumes = new String[AssemblyBayLayout.TIERS];
        for (int t = 1; t <= AssemblyBayLayout.TIERS; t++) {
            volumes[t - 1] = kind.interior(t) + "x" + kind.interior(t) + "x" + kind.depth(t);
        }
        tt.addMachineType(machineType)
            .addMarkdown(new net.minecraft.util.ResourceLocation("gregtech", markdown))
            .addInfo(
                net.minecraft.util.StatCollector
                    .translateToLocalFormatted("tt.voidcraft.bay.tooltip.tiers", volumes[0], volumes[1], volumes[2]))
            .addInfo(net.minecraft.util.StatCollector.translateToLocal("tt.voidcraft.bay.tooltip.upgrade"))
            .beginStructureBlock(size[0], size[1], size[2], false)
            .addController(net.minecraft.util.StatCollector.translateToLocal("tt.voidcraft.bay.tooltip.controller"));
        final char[] parts = { AssemblyBayLayout.HULL, AssemblyBayLayout.DECK, AssemblyBayLayout.FRAME,
            AssemblyBayLayout.LIGHT, AssemblyBayLayout.PROJECTOR };
        final int[] metas = { BlockAssemblyBayCasing.HULL, BlockAssemblyBayCasing.DECK, BlockAssemblyBayCasing.FRAME,
            BlockAssemblyBayCasing.LIGHT, BlockAssemblyBayCasing.PROJECTOR };
        for (int i = 0; i < parts.length; i++) {
            tt.addCasing(
                perTier(kind, parts[i]),
                new net.minecraft.item.ItemStack(BlockAssemblyBayCasing.INSTANCE, 1, metas[i]).getDisplayName(),
                false);
        }
        tt.addCasing(
            perTier(kind, AssemblyBayLayout.GLASS),
            new net.minecraft.item.ItemStack(BlockQuantumGlass.INSTANCE, 1, 0).getDisplayName(),
            false);
        final String hatches = net.minecraft.util.StatCollector.translateToLocal("tt.voidcraft.bay.tooltip.hatches");
        return tt.addEnergyHatch("1+", hatches, 1)
            .addMaintenanceHatch("1", hatches, 1)
            .addInputBus("1+", hatches, 1)
            .addOutputBus("1+", hatches, 1)
            .toolTipFinisher();
    }

    /** "n1 / n2 / n3": the part's count at each tier (the hatch slots that hold no hatch count as hull). */
    private static String perTier(Kind kind, char part) {
        final StringBuilder sb = new StringBuilder();
        for (int t = 1; t <= AssemblyBayLayout.TIERS; t++) {
            if (t > 1) {
                sb.append(" / ");
            }
            sb.append(AssemblyBayLayout.count(kind, t, part));
        }
        return sb.toString();
    }

    /** @return the tier a hologram-projector / survival-build trigger stack asks for (its size, clamped 1..3). */
    public static int triggerTier(net.minecraft.item.ItemStack trigger) {
        final int size = trigger == null ? 1 : trigger.stackSize;
        return Math.max(1, Math.min(AssemblyBayLayout.TIERS, size));
    }
}
