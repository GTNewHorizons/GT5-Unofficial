package tectech.voidcraft.machine;

import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.ForgeDirection;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil;

import gregtech.api.enums.HarvestTool;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.modularui2.GTGuiTheme;
import gregtech.api.modularui2.GTGuiThemes;
import tectech.voidcraft.VoidcraftTextures;
import tectech.voidcraft.gui.VoidcraftProgramGui;
import tectech.voidcraft.gui.VoidcraftProgramSource;
import tectech.voidcraft.ship.VoidcraftComponent;
import tectech.voidcraft.ship.VoidcraftCoverComponent;
import tectech.voidcraft.ship.VoidcraftCoverRegistry;
import tectech.voidcraft.ship.VoidcraftNbt;
import tectech.voidcraft.uss.USSCapabilities;
import tectech.voidcraft.uss.USSCommand;
import tectech.voidcraft.uss.USSProgram;
import tectech.voidcraft.uss.USSProgramSync;
import tectech.voidcraft.uss.USSProgramView;

/**
 * MTEVoidcraftComponent is the full-block component used by Voidcraft ships.
 *
 * <p>
 * The Voidcraft Controller and Voidcraft Frame are the placeable full blocks. Ship functionality comes from covers
 * mounted on component faces. Thrust comes from a thruster cover on the back face. The component is non-electric, has
 * an empty inventory, and does not tick on the client.
 */
@IMetaTileEntity.SkipGenerateDescription
public class MTEVoidcraftComponent extends MetaTileEntity implements VoidcraftProgramSource {

    private final VoidcraftComponent component;
    private final ITexture texture;

    private NBTTagList program;

    public MTEVoidcraftComponent(int id, String name, String nameRegional, VoidcraftComponent component) {
        super(id, name, nameRegional, 0);
        this.component = component;
        this.texture = VoidcraftTextures.componentTexture(component);
    }

    public MTEVoidcraftComponent(String name, VoidcraftComponent component) {
        super(name, 0);
        this.component = component;
        this.texture = VoidcraftTextures.componentTexture(component);
    }

    /** @return the component this block represents */
    public VoidcraftComponent getComponent() {
        return component;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEVoidcraftComponent(mName, component);
    }

    // ------------------------------------------------------------------
    // Textures
    // ------------------------------------------------------------------

    /**
     * Uniform for now: the component icon on every face. A future art pass can return a different texture per side
     * (e.g. a nozzle on the front face) without changing any other part of the system.
     */
    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection sideDirection,
        ForgeDirection facingDirection, int colorIndex, boolean active, boolean redstoneLevel) {
        return new ITexture[] { texture };
    }

    // ------------------------------------------------------------------
    // Behaviour
    // ------------------------------------------------------------------

    /** All six facings are valid (wrench-rotatable hull). */
    @Override
    public boolean isFacingValid(ForgeDirection facing) {
        return true;
    }

    /** Only Voidcraft cover items may be mounted on a hull block. */
    @Override
    public boolean allowCoverOnSide(ForgeDirection side, ItemStack coverItem) {
        return VoidcraftCoverRegistry.isCover(coverItem);
    }

    @Override
    public boolean isElectric() {
        return false;
    }

    @Override
    public long maxEUStore() {
        return 0;
    }

    @Override
    public long maxEUInput() {
        return 0;
    }

    @Override
    public long maxEUOutput() {
        return 0;
    }

    /** This hull part is mined with a wrench like other casing-style blocks. */
    @Override
    public byte getTileEntityBaseType() {
        return HarvestTool.WrenchLevel2.toTileEntityBaseType();
    }

    /** The controller program is the payload. */
    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        program = null;
        if (component == VoidcraftComponent.CONTROLLER && aNBT.hasKey(VoidcraftNbt.TAG_PROGRAM)) {
            NBTBase tag = aNBT.getTag(VoidcraftNbt.TAG_PROGRAM);
            if (tag instanceof NBTTagList) {
                program = (USSProgram.readFromNBT((NBTTagList) tag) == null) ? null : (NBTTagList) tag;
            }
        }
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        if (component == VoidcraftComponent.CONTROLLER && program != null) {
            NBTBase copy = program.copy();
            if (copy instanceof NBTTagList) {
                aNBT.setTag(VoidcraftNbt.TAG_PROGRAM, (NBTTagList) copy);
            }
        }
    }

    // region program

    public NBTTagList getProgramTag() {
        return program;
    }

    /**
     * Replace the stored program on the controller.
     *
     * @param list the node list or null to clear the stored program
     * @return true when the program was stored or cleared
     */
    public boolean setProgramTag(NBTTagList list) {
        if (component != VoidcraftComponent.CONTROLLER) {
            return false;
        }
        if (list == null) {
            program = null;
            return true;
        }
        if (USSProgram.readFromNBT(list) == null) {
            return false;
        }
        NBTBase copy = list.copy();
        program = (copy instanceof NBTTagList) ? (NBTTagList) copy : null;
        return program != null;
    }

    /** The server-side rejection note for the GUI footer. */
    private String note;

    // endregion

    // region program GUI

    /** Return the stored program or an empty program. */
    public USSProgram getProgram() {
        USSProgram p = program == null ? null : USSProgram.readFromNBT(program);
        return p == null ? USSProgram.empty() : p;
    }

    /** Return the stored program as flat row wire strings. */
    public List<String> getProgramRows() {
        return USSProgramView.rowsJsonList(getProgram());
    }

    public String getNote() {
        return note == null ? "" : note;
    }

    public void setNote(String note) {
        this.note = note == null ? "" : note;
    }

    /**
     * Apply one GUI action JSON to the stored program.
     *
     * <p>
     * The new program is stored and the note is cleared for accepted actions. The stored program is kept and the
     * rejection note is set for rejected actions. Bad actions return a rejection instead of throwing.
     */
    @Override
    public String getTitle() {
        return "Voidcraft Controller";
    }

    @Override
    public void applyAction(String actionJson) {
        if (component != VoidcraftComponent.CONTROLLER) {
            setNote("not a controller");
            return;
        }
        USSProgramSync.Outcome outcome = USSProgramSync.handle(getProgram(), actionJson, getCommandCaps());
        if (!outcome.ok) {
            setNote(outcome.message);
            return;
        }
        setProgramTag(outcome.program.writeToNBT());
        setNote(null);
        if (!getBaseMetaTileEntity().isClientSide()) {
            markDirty();
        }
    }

    @Override
    public USSCapabilities getCommandCaps() {
        if (component != VoidcraftComponent.CONTROLLER) {
            return USSCapabilities.empty();
        }
        long[] stats = mountedCoverStats();
        int bits = 0;
        if (stats[0] > 0L) {
            bits |= USSCapabilities.MOVE;
        }
        if (stats[1] > 0L) {
            bits |= USSCapabilities.MINE;
        }
        if (stats[2] > 0L) {
            bits |= USSCapabilities.SCAN;
        }
        if (stats[3] > 0L) {
            bits |= USSCapabilities.SIPHON;
        }
        if (stats[4] > 0L) {
            bits |= USSCapabilities.CONSTRUCT;
        }
        if (stats[5] > 0L) {
            bits |= USSCapabilities.REPAIR;
        }
        if (stats[6] > 0L) {
            bits |= USSCapabilities.LOGISTICS;
        }
        return bits == 0 ? USSCapabilities.universal() : USSCapabilities.of(bits);
    }

    /**
     * The per-command STAT LINE for a command row's tooltip: the power the covers mounted on this controller block
     * contribute (thrust / mining / scan / siphon / construction / repair bays).
     */
    @Override
    public String getCommandStatLine(int commandId) {
        if (component != VoidcraftComponent.CONTROLLER) {
            return "";
        }
        long[] stats = mountedCoverStats();
        switch (commandId) {
            case USSCommand.MOVE:
                return stats[0] > 0L ? "Thrust: " + stats[0] : "";
            case USSCommand.MINE:
                return stats[1] > 0L ? "Mining power: " + stats[1] : "";
            case USSCommand.SCAN:
                return stats[2] > 0L ? "Scan power: " + stats[2] : "";
            case USSCommand.SIPHON:
                return stats[3] > 0L ? "Siphon power: " + stats[3] : "";
            case USSCommand.CONSTRUCT:
                return stats[4] > 0L ? "Construction power: " + stats[4] : "";
            case USSCommand.REPAIR:
                return stats[5] > 0L ? "Repair: " + stats[5] + " integrity/s" : "";
            case USSCommand.SEND:
            case USSCommand.TAKE:
                return stats[6] > 0L ? "Logistics power: " + stats[6] : "";
            default:
                return "";
        }
    }

    private long[] mountedCoverStats() {
        long[] out = new long[7];
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base == null) {
            return out;
        }
        for (int i = 0; i < 6; i++) {
            VoidcraftCoverComponent cover = VoidcraftCoverRegistry
                .byStack(base.getCoverItemAtSide(ForgeDirection.getOrientation(i)));
            if (cover == null) {
                continue;
            }
            out[0] += cover.getThrust();
            out[1] += cover.getMiningPower();
            out[2] += cover.getScanPower();
            out[3] += cover.getStarlifterPower();
            out[4] += cover.getConstructionPower();
            out[6] += cover.getLogisticsPower();
            out[5] += cover.getRepairRate();
        }
        return out;
    }

    /** Open the programming GUI on the controller. */
    @Override
    public boolean onRightclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        if (component != VoidcraftComponent.CONTROLLER) {
            return false;
        }
        if (aBaseMetaTileEntity.isClientSide()) {
            return true;
        }
        openGui(aPlayer);
        return true;
    }

    // endregion

    // region MUI2

    @Override
    protected boolean useMui2() {
        return component == VoidcraftComponent.CONTROLLER;
    }

    @Override
    public ModularPanel buildUI(PosGuiData guiData, PanelSyncManager syncManager, UISettings uiSettings) {
        return new VoidcraftProgramGui(this).build(guiData, syncManager, uiSettings);
    }

    @Override
    public GTGuiTheme getGuiTheme() {
        return GTGuiThemes.TECTECH_STANDARD;
    }

    // endregion

    @Override
    public boolean allowPutStack(IGregTechTileEntity aBaseMetaTileEntity, int aIndex, ForgeDirection side,
        ItemStack aStack) {
        return false;
    }

    @Override
    public boolean allowPullStack(IGregTechTileEntity aBaseMetaTileEntity, int aIndex, ForgeDirection side,
        ItemStack aStack) {
        return false;
    }

    /** Client ticking is disabled for the static hull part. */
    @Override
    public boolean needsClientTick() {
        return false;
    }

    @Override
    public boolean willExplodeInRain() {
        return false;
    }

    // ------------------------------------------------------------------
    // Tooltip
    // ------------------------------------------------------------------

    @Override
    public String[] getDescription() {
        List<String> lines = new ArrayList<>();
        lines.add(
            component.isFrame() ? translateToLocal("tt.voidcraft.component.frame_hint")
                : translateToLocal("tt.voidcraft.component.controller_hint"));

        if (component.getMass() > 0) {
            lines.add(
                translateToLocalFormatted(
                    "tt.voidcraft.item.stat.mass",
                    NumberFormatUtil.formatNumber(component.getMass())));
        }
        if (component.getThrust() > 0) {
            lines.add(
                translateToLocalFormatted(
                    "tt.voidcraft.item.stat.thrust",
                    NumberFormatUtil.formatNumber(component.getThrust())));
        }
        if (component.getCargoSlots() > 0) {
            lines.add(
                translateToLocalFormatted(
                    "tt.voidcraft.item.stat.cargo",
                    NumberFormatUtil.formatNumber(component.getCargoSlots())));
        }
        if (component.getMiningPower() > 0) {
            lines.add(
                translateToLocalFormatted(
                    "tt.voidcraft.item.stat.mining",
                    NumberFormatUtil.formatNumber(component.getMiningPower())));
        }
        if (component.getScanPower() > 0) {
            lines.add(
                translateToLocalFormatted(
                    "tt.voidcraft.item.stat.scan",
                    NumberFormatUtil.formatNumber(component.getScanPower())));
        }
        if (component.getConstructionPower() > 0) {
            lines.add(
                translateToLocalFormatted(
                    "tt.voidcraft.item.stat.construction",
                    NumberFormatUtil.formatNumber(component.getConstructionPower())));
        }
        if (component.getStarlifterPower() > 0) {
            lines.add(
                translateToLocalFormatted(
                    "tt.voidcraft.item.stat.starlifter",
                    NumberFormatUtil.formatNumber(component.getStarlifterPower())));
        }
        if (component.getEnergyBuffer() > 0) {
            lines.add(
                translateToLocalFormatted(
                    "tt.voidcraft.item.stat.buffer",
                    NumberFormatUtil.formatNumber(component.getEnergyBuffer())));
        }
        if (component.getEnergyDraw() > 0) {
            lines.add(
                translateToLocalFormatted(
                    "tt.voidcraft.item.stat.draw",
                    NumberFormatUtil.formatNumber(component.getEnergyDraw())));
        }
        if (component.getIntegrity() > 0) {
            lines.add(
                translateToLocalFormatted(
                    "tt.voidcraft.item.stat.integrity",
                    NumberFormatUtil.formatNumber(component.getIntegrity())));
        }
        lines.add(
            translateToLocalFormatted(
                "tt.voidcraft.item.stat.tier",
                tectech.voidcraft.item.VoidcraftTierText.label(component.getTier())
                    + net.minecraft.util.EnumChatFormatting.GRAY));
        if (component.isFrame()) {
            lines.add(
                translateToLocalFormatted(
                    "tt.voidcraft.component.frame_tier",
                    tectech.voidcraft.item.VoidcraftTierText.label(component.getTier())
                        + net.minecraft.util.EnumChatFormatting.GRAY));
        }

        if (component == VoidcraftComponent.CONTROLLER) {
            lines.add(translateToLocal("tt.voidcraft.component.controller.required"));
        }
        return lines.toArray(new String[0]);
    }
}
