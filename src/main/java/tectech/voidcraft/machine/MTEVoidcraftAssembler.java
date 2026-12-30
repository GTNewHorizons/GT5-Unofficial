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
 * Voidcraft Assembler digitizes a placed assembly bay into a ship item.
 *
 * <p>
 * The controller validates the build volume and the placed components. The scan, digitization, and controller screen
 * are shared with the Voidbase Assembler ({@link MTEAssemblerBase}). This machine does not use the legacy Eye of
 * Harmony code paths.
 */
@IMetaTileEntity.SkipGenerateDescription
public class MTEVoidcraftAssembler extends MTEAssemblerBase {

    /** The structure definition is built lazily because the Assembly Bay Casing block registers first. */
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
