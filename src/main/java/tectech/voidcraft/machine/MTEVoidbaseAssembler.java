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
 * A reusable {@code ItemVoidbaseBlueprint} is digitized from an immobile station by the Voidbase Assembler.
 *
 * <p>
 * The assembly bay is defined by {@link AssemblyBayLayout}. The build volume is scanned by the controller, and placed
 * components are validated with base rules. A valid build has one controller and a frame, and component and cover tiers
 * are within the assembler assembly-bay tier. The build is digitized into one non-stackable reusable blueprint item,
 * and component blocks are cleared.
 *
 * <p>
 * Constructor voidcrafts have blueprint data when launched from the gateway. Several constructors can build the same
 * base, with the first constructor creating the construction site and the rest filling the site. The scan, digitize,
 * and controller screen are shared with the Voidcraft Assembler through {@link MTEAssemblerBase}.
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

    /** The controller program is stored in item NBT under vc_program and is included in the base payload at launch. */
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
