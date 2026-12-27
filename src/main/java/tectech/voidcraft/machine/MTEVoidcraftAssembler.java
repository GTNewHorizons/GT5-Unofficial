package tectech.voidcraft.machine;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import tectech.voidcraft.item.ItemVoidcraft;
import tectech.voidcraft.ship.VoidcraftBlueprint;

/**
 * Voidcraft Assembler (EoH rework, Phase 1).
 *
 * <p>
 * An assembly bay (see {@link AssemblyBayLayout}) whose controller looks out over the bay's build volume (1×1×3,
 * 3×3×6 or 5×5×10 by bay tier). It scans that volume, validates the placed components — full blocks plus any covers
 * mounted on their faces (exactly one controller, at least one engine, component/cover tier ≤ the bay tier: Mk I /
 * UIV at tier 1, Mk II / UMV at tier 2, Mk III / UXV at tier 3) — then digitizes the
 * ship into a single non-stackable {@code ItemVoidcraft} and clears the component blocks. The scan, the digitize
 * and the controller screen are shared with the Voidbase Assembler ({@link MTEAssemblerBase}).
 *
 * <p>
 * This machine is a complete parallel to the legacy Eye of Harmony: it shares no code paths with the EoH MTE and
 * never touches the legacy classes.
 */
@IMetaTileEntity.SkipGenerateDescription
public class MTEVoidcraftAssembler extends MTEAssemblerBase {

    /** Built lazily: it references the Assembly Bay Casing block, which registers just before this machine. */
    private static IStructureDefinition<MTEVoidcraftAssembler> structureDefinition;

    public MTEVoidcraftAssembler(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEVoidcraftAssembler(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEVoidcraftAssembler(mName);
    }

    /** The assembly bay kind: build volumes 1x1x3 / 3x3x6 / 5x5x10 by bay tier (see {@link AssemblyBayLayout}). */
    @Override
    protected AssemblyBayLayout.Kind kind() {
        return AssemblyBayLayout.Kind.VOIDCRAFT;
    }

    @Override
    public boolean isBaseAssembler() {
        return false;
    }

    @Override
    protected VoidcraftBlueprint blueprintOf(int width, int height, int depth, byte[] grid, byte[] facingGrid,
        byte[] coverGrid) {
        return VoidcraftBlueprint.of(width, height, depth, grid, facingGrid, coverGrid);
    }

    @Override
    protected boolean validateBuild(VoidcraftBlueprint blueprint, int maxComponentTier, List<String> errors) {
        return blueprint.validate(maxComponentTier, errors);
    }

    /** The controller's program rides the item NBT (vc_program) into the ship's payload. */
    @Override
    protected ItemStack outputItem(VoidcraftBlueprint build, long createdAt, @Nullable NBTTagList program) {
        return ItemVoidcraft.fromBlueprint(build, "Voidcraft", ItemVoidcraft.newUuid(), createdAt, program);
    }

    @Override
    protected String machineTypeKey() {
        return "gt.mbtt.machine_type.digitizer";
    }

    @Override
    protected String guidePage() {
        return "voidcraft-assembler";
    }

    @Override
    public IStructureDefinition<MTEVoidcraftAssembler> getStructure_EM() {
        if (structureDefinition == null) {
            structureDefinition = AssemblyBayStructure.define(MTEVoidcraftAssembler.class, kind());
        }
        return structureDefinition;
    }
}
