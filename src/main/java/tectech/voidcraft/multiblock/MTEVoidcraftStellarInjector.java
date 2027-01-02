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

/**
 * The Stellar Injector is a 7 by 7 by 12 Voidcraft multiblock with one controller block and 587 plain casing blocks.
 * The base class does not run a recipe. The structure is validated by {@link #checkMachine}. A formed structure is
 * required before the component is digitized with stats by assemblers. The injector is an internal Unstable Solar
 * System component contributed by the host base. The injector is not an in-world machine. Station-only structures are
 * rejected in ship blueprints.
 */
public class MTEVoidcraftStellarInjector extends MTEVoidcraftMultiblockBase {

    public static final IStructureDefinition<MTEVoidcraftStellarInjector> STRUCTURE_DEFINITION = IStructureDefinition
        .<MTEVoidcraftStellarInjector>builder()
        .addShape(STRUCTURE_PIECE_MAIN, transpose(StellarInjectorStructure.RAW_SHAPE))
        .addElement('A', ofBlock(GregTechAPI.sBlockMachines, MetaTileEntityIDs.VoidcraftStellarInjectorCasing.ID))
        .build();

    private static final int[] ANCHOR = StellarInjectorStructure.ANCHOR;

    public MTEVoidcraftStellarInjector(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional, VoidcraftComponent.STELLAR_INJECTOR);
    }

    public MTEVoidcraftStellarInjector(String aName) {
        super(aName, VoidcraftComponent.STELLAR_INJECTOR);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return newMetaEntity(mName);
    }

    @Override
    protected MTEVoidcraftMultiblockBase newMetaEntity(String aName) {
        return new MTEVoidcraftStellarInjector(aName);
    }

    @Override
    public IStructureDefinition<MTEVoidcraftStellarInjector> getStructure_EM() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    protected List<VoidcraftComponent> getCasingComponents() {
        return Collections.singletonList(VoidcraftComponent.STELLAR_INJECTOR_CASING);
    }

    @Override
    protected int getExpectedCells() {
        return StellarInjectorStructure.EXPECTED_CELLS;
    }

    @Override
    protected int[] getAnchorOffset() {
        return ANCHOR;
    }

    @Override
    protected String componentTooltipHint() {
        return "tt.voidcraft_component.stellar_injector_hint";
    }
}
