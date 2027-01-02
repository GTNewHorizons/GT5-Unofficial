package tectech.voidcraft.multiblock;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;

import java.util.Arrays;
import java.util.List;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import tectech.voidcraft.ship.VoidcraftComponent;

/**
 * Represents the Satellite Rail Launcher multiblock.
 *
 * <p>
 * The structure is seven blocks wide, seven blocks tall, and twelve blocks deep. The structure has one controller, nine
 * plain casing layers, and a three-layer panel launch deck.
 *
 * <p>
 * The base class does not run a recipe. The formed structure is converted into a blueprint with stats. The structure
 * fits the Voidbase Assembler scan volume. Ship builds that contain this component are rejected.
 */
public class MTEVoidcraftSatelliteLauncher extends MTEVoidcraftMultiblockBase {

    public static final IStructureDefinition<MTEVoidcraftSatelliteLauncher> STRUCTURE_DEFINITION = IStructureDefinition
        .<MTEVoidcraftSatelliteLauncher>builder()
        .addShape(STRUCTURE_PIECE_MAIN, transpose(SatelliteLauncherStructure.RAW_SHAPE))
        .addElement('A', ofBlock(GregTechAPI.sBlockMachines, MetaTileEntityIDs.VoidcraftSatelliteLauncherCasing.ID))
        .addElement('B', ofBlock(GregTechAPI.sBlockMachines, MetaTileEntityIDs.VoidcraftSatelliteLauncherPanel.ID))
        .build();

    private static final int[] ANCHOR = SatelliteLauncherStructure.ANCHOR;

    public MTEVoidcraftSatelliteLauncher(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional, VoidcraftComponent.SATELLITE_LAUNCHER);
    }

    public MTEVoidcraftSatelliteLauncher(String aName) {
        super(aName, VoidcraftComponent.SATELLITE_LAUNCHER);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return newMetaEntity(mName);
    }

    @Override
    protected MTEVoidcraftMultiblockBase newMetaEntity(String aName) {
        return new MTEVoidcraftSatelliteLauncher(aName);
    }

    @Override
    public IStructureDefinition<MTEVoidcraftSatelliteLauncher> getStructure_EM() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    protected List<VoidcraftComponent> getCasingComponents() {
        return Arrays.asList(VoidcraftComponent.SATELLITE_LAUNCHER_CASING, VoidcraftComponent.SATELLITE_LAUNCHER_PANEL);
    }

    @Override
    protected int getExpectedCells() {
        return SatelliteLauncherStructure.EXPECTED_CELLS;
    }

    @Override
    protected int[] getAnchorOffset() {
        return ANCHOR;
    }

    @Override
    protected String componentTooltipHint() {
        return "tt.voidcraft_component.satellite_launcher_hint";
    }
}
