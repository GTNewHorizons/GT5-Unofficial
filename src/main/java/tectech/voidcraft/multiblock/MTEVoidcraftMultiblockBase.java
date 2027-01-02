package tectech.voidcraft.multiblock;

import static net.minecraft.util.StatCollector.translateToLocal;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IItemSource;

import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.MultiblockTooltipBuilder;
import tectech.thing.metaTileEntity.multi.base.TTMultiblockBase;
import tectech.voidcraft.VoidcraftTextures;
import tectech.voidcraft.ship.VoidcraftComponent;

/**
 * A Voidcraft multiblock component is a ship part.
 *
 * <p>
 * The component is a StructureLib multiblock with casing blocks only. Hatch and bus slots are unused. The component
 * validates the component structure. The assembler scan includes a formed component and the component stats.
 *
 * <p>
 * The in-world machine is dormant. Recipe and energy flow are absent. The structure recheck interval is about 50 ticks.
 *
 * <p>
 * Each component subclass has a structure definition, catalog entry, and MTE id.
 */
public abstract class MTEVoidcraftMultiblockBase extends TTMultiblockBase implements ISurvivalConstructable {

    protected static final String STRUCTURE_PIECE_MAIN = "main";

    private final VoidcraftComponent controller;
    private final ITexture texture;

    protected MTEVoidcraftMultiblockBase(int aID, String aName, String aNameRegional, VoidcraftComponent controller) {
        super(aID, aName, aNameRegional);
        this.controller = controller;
        this.texture = VoidcraftTextures.componentTexture(controller);
    }

    protected MTEVoidcraftMultiblockBase(String aName, VoidcraftComponent controller) {
        super(aName);
        this.controller = controller;
        this.texture = VoidcraftTextures.componentTexture(controller);
    }

    /** The method returns the controller catalog entry with the component stats. */
    public VoidcraftComponent getControllerComponent() {
        return controller;
    }

    /** The method returns the casing catalog entries with zero stats. */
    protected abstract List<VoidcraftComponent> getCasingComponents();

    /** The method returns the total cell count for the controller and all casings. */
    protected abstract int getExpectedCells();

    /** The method returns the x, y, z offset of the anchor cell from the machine position. */
    protected abstract int[] getAnchorOffset();

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return newMetaEntity(mName);
    }

    protected abstract MTEVoidcraftMultiblockBase newMetaEntity(String aName);

    // ------------------------------------------------------------------
    // the structure check uses the component shape without hatches or energy
    // ------------------------------------------------------------------

    @Override
    public void checkMachine(IGregTechTileEntity mte, ItemStack stack, List<StructureError> errors) {
        int[] anchor = getAnchorOffset();
        checkPiece(STRUCTURE_PIECE_MAIN, anchor[0], anchor[1], anchor[2], errors);
    }

    @Override
    public boolean getDefaultHasMaintenanceChecks() {
        // no energy flow or service checks
        return false;
    }

    @Override
    public boolean isSafeVoidButtonEnabled() {
        return false;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    // ------------------------------------------------------------------
    // Texture / covers / block behaviour
    // ------------------------------------------------------------------

    /** The component icon appears on every face. */
    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection sideDirection,
        ForgeDirection facingDirection, int colorIndex, boolean active, boolean redstoneLevel) {
        return new ITexture[] { texture };
    }

    /** Multiblock component blocks do not allow covers. */
    @Override
    public boolean allowCoverOnSide(ForgeDirection side, ItemStack coverItem) {
        return false;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder().addMachineType("Voidcraft Multiblock Component")
            .addSupportAny()
            .addInfo(translateToLocal("tt.voidcraft_component.station_only"));
        String hint = translateToLocal(componentTooltipHint());
        if (!hint.isEmpty() && !hint.equals(componentTooltipHint())) {
            tt = tt.addInfo(hint);
        }
        return tt.toolTipFinisher();
    }

    /** The method returns the tooltip hint language key or an empty string when the hint is absent. */
    protected String componentTooltipHint() {
        return "";
    }

    // ------------------------------------------------------------------
    // autobuild has NEI and survival support
    // ------------------------------------------------------------------

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        int[] anchor = getAnchorOffset();
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, anchor[0], anchor[1], anchor[2]);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, IItemSource source, EntityPlayerMP actor) {
        if (mMachine) {
            return -1;
        }
        int[] anchor = getAnchorOffset();
        return survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            anchor[0],
            anchor[1],
            anchor[2],
            elementBudget,
            source,
            actor,
            false,
            true);
    }
}
