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
 * The StructureLib definition defines an assembly bay from {@link AssemblyBayLayout} pieces.
 *
 * <p>
 * The definition has one fixed control room and one bay piece per tier. The tier check validates the room first and
 * then the largest complete bay.
 */
public final class AssemblyBayStructure {

    /** The control room piece is identical at every tier. */
    public static final String ROOM = "room";

    private AssemblyBayStructure() {}

    public static String bay(int tier) {
        return "bay" + tier;
    }

    /**
     * The method returns the structure definition for an assembler of the given kind.
     *
     * <p>
     * The definition has the control room and three bay pieces with casings, Quantum Glass windows, and hatch slots.
     * Hatch slots accept energy, maintenance, input, and output hatches. The hatch element falls back to white hull.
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
     * Check the assembler structure and return the formed tier.
     *
     * <p>
     * The room is checked first, then bays from the largest tier down. Room errors are reported on failure. If the room
     * is valid but all bays are incomplete, the tier-1 bay errors are reported.
     *
     * @return the formed tier from 1 through {@link AssemblyBayLayout#TIERS}, or 0 when the structure is incomplete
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
     * The method returns the shared structure tooltip for an assembler kind.
     *
     * <p>
     * The tooltip has build volumes for each tier, the largest tier size, per-tier block counts, and hatch locations.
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

    /**
     * The method returns the part count at each tier.
     *
     * <p>
     * Hatch slots without a hatch count as hull.
     */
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

    /**
     * The method returns the trigger tier from the stack size.
     *
     * <p>
     * The stack size is clamped to 1 through {@link AssemblyBayLayout#TIERS}.
     */
    public static int triggerTier(net.minecraft.item.ItemStack trigger) {
        final int size = trigger == null ? 1 : trigger.stackSize;
        return Math.max(1, Math.min(AssemblyBayLayout.TIERS, size));
    }
}
