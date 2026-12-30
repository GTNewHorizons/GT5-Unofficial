package tectech.voidcraft.multiblock;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;

import java.util.Collections;
import java.util.List;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import tectech.voidcraft.ship.VoidcraftComponent;

/** The Continuum Stabilizer is a 5 by 5 by 7 multiblock with one controller and 174 casings. */
public class MTEVoidcraftContinuumStabilizer extends MTEVoidcraftMultiblockBase {

    public static final IStructureDefinition<MTEVoidcraftContinuumStabilizer> STRUCTURE_DEFINITION = IStructureDefinition
        .<MTEVoidcraftContinuumStabilizer>builder()
        .addShape(STRUCTURE_PIECE_MAIN, transpose(ContinuumStabilizerStructure.RAW_SHAPE))
        .addElement('A', ofBlock(GregTechAPI.sBlockMachines, MetaTileEntityIDs.VoidcraftContinuumStabilizerCasing.ID))
        .build();

    private static final int[] ANCHOR = ContinuumStabilizerStructure.ANCHOR;

    public MTEVoidcraftContinuumStabilizer(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional, VoidcraftComponent.CONTINUUM_STABILIZER);
    }

    public MTEVoidcraftContinuumStabilizer(String aName) {
        super(aName, VoidcraftComponent.CONTINUUM_STABILIZER);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return newMetaEntity(mName);
    }

    @Override
    protected MTEVoidcraftMultiblockBase newMetaEntity(String aName) {
        return new MTEVoidcraftContinuumStabilizer(aName);
    }

    @Override
    public IStructureDefinition<MTEVoidcraftContinuumStabilizer> getStructure_EM() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    protected List<VoidcraftComponent> getCasingComponents() {
        return Collections.singletonList(VoidcraftComponent.CONTINUUM_STABILIZER_CASING);
    }

    @Override
    protected int getExpectedCells() {
        return ContinuumStabilizerStructure.EXPECTED_CELLS;
    }

    @Override
    protected int[] getAnchorOffset() {
        return ANCHOR;
    }

    @Override
    protected String componentTooltipHint() {
        return "tt.voidcraft_component.continuum_stabilizer_hint";
    }
}
