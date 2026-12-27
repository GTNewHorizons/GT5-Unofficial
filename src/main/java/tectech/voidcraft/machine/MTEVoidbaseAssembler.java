package tectech.voidcraft.machine;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import tectech.voidcraft.item.ItemVoidbaseBlueprint;
import tectech.voidcraft.ship.VoidcraftBlueprint;

/**
 * Voidbase Assembler.
 *
 * <p>
 * An assembly bay (see {@link AssemblyBayLayout}) whose controller looks out over the bay's build volume (7³, 11³ or
 * 15³ by bay tier). It scans that volume,
 * validates the placed components with the BASE rules (the ship's structural rules, with thruster covers forbidden
 * — a Voidbase is an immobile station) — exactly one controller, a frame, component/cover tier ≤ the assembler
 * assembly-bay tier (Mk I / UIV at tier 1, Mk II / UMV at tier 2, Mk III / UXV at tier 3) — then digitizes the build
 * into a single non-stackable, REUSABLE {@code ItemVoidbaseBlueprint} and
 * clears the component blocks. Constructor voidcrafts carry the blueprint data when they are
 * launched from the gateway (the parts they build with are plain cargo on the input side); several constructors
 * can build the same base (the first one creates the construction
 * site, the rest fill it). The scan, the digitize and the controller screen are shared with the Voidcraft
 * Assembler ({@link MTEAssemblerBase}).
 */
@IMetaTileEntity.SkipGenerateDescription
public class MTEVoidbaseAssembler extends MTEAssemblerBase {

    /** Built lazily: it references the Assembly Bay Casing block, which registers just before this machine. */
    private static IStructureDefinition<MTEVoidbaseAssembler> structureDefinition;

    public MTEVoidbaseAssembler(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEVoidbaseAssembler(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEVoidbaseAssembler(mName);
    }

    /** The assembly bay kind: build volumes 7x7x7 / 11x11x11 / 15x15x15 by bay tier (see {@link AssemblyBayLayout}). */
    @Override
    protected AssemblyBayLayout.Kind kind() {
        return AssemblyBayLayout.Kind.VOIDBASE;
    }

    @Override
    public boolean isBaseAssembler() {
        return true;
    }

    @Override
    protected VoidcraftBlueprint blueprintOf(int width, int height, int depth, byte[] grid, byte[] facingGrid,
        byte[] coverGrid) {
        return VoidcraftBlueprint.ofBase(width, height, depth, grid, facingGrid, coverGrid);
    }

    @Override
    protected boolean validateBuild(VoidcraftBlueprint blueprint, int maxComponentTier, List<String> errors) {
        return blueprint.validateForBase(maxComponentTier, errors);
    }

    /** The controller's program rides the item NBT (vc_program) into the base payload at launch. */
    @Override
    protected ItemStack outputItem(VoidcraftBlueprint build, long createdAt, @Nullable NBTTagList program) {
        return ItemVoidbaseBlueprint
            .fromBlueprint(build, "Voidbase", ItemVoidbaseBlueprint.newUuid(), createdAt, program);
    }

    @Override
    protected String machineTypeKey() {
        return "gt.mbtt.machine_type.digitizer";
    }

    @Override
    protected String guidePage() {
        return "voidbase-assembler";
    }

    @Override
    public IStructureDefinition<MTEVoidbaseAssembler> getStructure_EM() {
        if (structureDefinition == null) {
            structureDefinition = AssemblyBayStructure.define(MTEVoidbaseAssembler.class, kind());
        }
        return structureDefinition;
    }
}
