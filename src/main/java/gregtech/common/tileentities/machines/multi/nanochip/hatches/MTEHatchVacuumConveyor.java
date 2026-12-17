package gregtech.common.tileentities.machines.multi.nanochip.hatches;

import java.util.Collection;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.Nullable;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;

import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.modularui2.GTGuiTheme;
import gregtech.api.modularui2.GTGuiThemes;
import gregtech.common.gui.modularui.hatch.MTEHatchVacuumConveyorGui;
import gregtech.common.tileentities.machines.multi.nanochip.MTENanochipAssemblyComplex;
import gregtech.common.tileentities.machines.multi.nanochip.MTENanochipAssemblyModuleBase;
import gregtech.common.tileentities.machines.multi.nanochip.factory.VacuumFactoryElement;
import gregtech.common.tileentities.machines.multi.nanochip.factory.VacuumFactoryGrid;
import gregtech.common.tileentities.machines.multi.nanochip.factory.VacuumFactoryNetwork;
import gregtech.common.tileentities.machines.multi.nanochip.util.CircuitComponent;
import gregtech.common.tileentities.machines.multi.nanochip.util.CircuitComponentPacket;
import gregtech.common.tileentities.machines.multi.nanochip.util.NanochipTooltipValues;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

public abstract class MTEHatchVacuumConveyor extends MTEHatch implements VacuumFactoryElement, NanochipTooltipValues {

    public static final int VACUUM_MOVE_TICK = 17;
    public VacuumFactoryNetwork network;
    protected MTENanochipAssemblyComplex mainController;
    protected MTENanochipAssemblyModuleBase<?> module;
    public CircuitComponentPacket contents;

    // Identifier used to identify this hatch uniquely inside a multiblock.
    public String identifier = null;

    protected MTEHatchVacuumConveyor(int aID, String aName, String aNameRegional, int aTier, String[] descr) {
        super(aID, aName, aNameRegional, aTier, 1, descr);
    }

    protected MTEHatchVacuumConveyor(String aName, int aTier, String[] aDescription, ITexture[][][] aTextures) {
        super(aName, aTier, 1, aDescription, aTextures);
    }

    @Override
    public void onUnload() {
        super.onUnload();
        VacuumFactoryGrid.INSTANCE.removeElement(this);
    }

    @Override
    public void onColorChangeServer(byte aColor) {
        super.onColorChangeServer(aColor);
        VacuumFactoryGrid.INSTANCE.updateElement(this);
        if (module != null) module.setStructureUpdateTime(1); // update the structure when color is changed
    }

    @Override
    public void onFacingChange() {
        super.onFacingChange();
        VacuumFactoryGrid.INSTANCE.updateElement(this);
    }

    @Override
    public byte getColorization() {
        return this.getBaseMetaTileEntity()
            .getColorization();
    }

    @Override
    public void onRemoval() {
        super.onRemoval();
        VacuumFactoryGrid.INSTANCE.removeElement(this);
    }

    @Override
    public void onFirstTick(IGregTechTileEntity base) {
        super.onFirstTick(base);
        VacuumFactoryGrid.INSTANCE.updateElement(this);
    }

    @Override
    public VacuumFactoryNetwork getNetwork() {
        return network;
    }

    @Override
    public void setNetwork(VacuumFactoryNetwork network) {
        this.network = network;
    }

    public void setMainController(MTENanochipAssemblyComplex main) {
        this.mainController = main;
    }

    public void setModule(MTENanochipAssemblyModuleBase<?> module) {
        this.module = module;
    }

    public void unifyPacket(CircuitComponentPacket packet) {
        if (contents == null) contents = packet;
        else contents.unifyWith(packet);
        this.markDirty();
        // Components are fake items kept outside mInventory, so the inventory-dirty flag never fires for them. Push a
        // recipe check directly so a module waiting on these inputs restarts the moment a component arrives.
        if (packet != null && !packet.isEmpty()) {
            notifyWatchers();
        }
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        if (aBaseMetaTileEntity.isServerSide()) {
            if (aTick % 20 == VACUUM_MOVE_TICK) {
                // in case the module its attached to ever gets destroyed or made invalid, set it to null to not leak
                if (this.module != null && !this.module.isValid()) this.module = null;
                if (contents == null) {
                    getBaseMetaTileEntity().setActive(false);
                } else {
                    getBaseMetaTileEntity().setActive(true);
                    this.getNetwork()
                        .addElement(this);
                }
            }
        }
    }

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, tile, tag, world, x, y, z);
        tag.setByte("color", (byte) (getColorization() + 1));
    }

    @Override
    public void getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        super.getWailaBody(itemStack, currenttip, accessor, config);
        final byte color = (byte) (accessor.getNBTData()
            .getByte("color") - 1);
        MTEHatch.addColorChannelInfo(currenttip, color);
    }

    @Override
    public boolean isFacingValid(ForgeDirection facing) {
        return true;
    }

    @Override
    public boolean isLiquidInput(ForgeDirection side) {
        return false;
    }

    @Override
    public boolean isFluidInputAllowed(FluidStack aFluid) {
        return false;
    }

    @Override
    public boolean allowPullStack(IGregTechTileEntity aBaseMetaTileEntity, int aIndex, ForgeDirection side,
        ItemStack aStack) {
        return false;
    }

    @Override
    public boolean allowPutStack(IGregTechTileEntity aBaseMetaTileEntity, int aIndex, ForgeDirection side,
        ItemStack aStack) {
        return false;
    }

    @Override
    public void getNeighbours(Collection<VacuumFactoryElement> neighbours) {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base == null) return;
        if (base.getColorization() == -1) return;
        if (base.getTileEntityAtSide(base.getFrontFacing()) instanceof IGregTechTileEntity igte
            && igte.getColorization() == base.getColorization()
            && igte.getMetaTileEntity() instanceof VacuumFactoryElement element) {
            neighbours.add(element);
        }
    }

    @Override
    public boolean isValidSlot(int aIndex) {
        return false;
    }

    @Override
    public boolean isGivingInformation() {
        return true;
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        if (this.contents != null) {
            aNBT.setTag("vacuumContents", this.contents.writeToNBT());
        }
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        if (aNBT.hasKey("vacuumContents")) {
            this.contents = new CircuitComponentPacket(aNBT.getCompoundTag("vacuumContents"));
        }
        super.loadNBTData(aNBT);
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        openGui(aPlayer);
        return true;
    }

    @Override
    protected boolean useMui2() {
        return true;
    }

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager syncManager, UISettings uiSettings) {
        return new MTEHatchVacuumConveyorGui(this).build(data, syncManager, uiSettings);
    }

    @Override
    public GTGuiTheme getGuiTheme() {
        return GTGuiThemes.NANOCHIP;
    }

    // for the niche case if someone wants to create a future expanded hatch
    public final int getRowCount() {
        return 4;
    }

    public final int getColumnCount() {
        return 4;
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        super.getInfoData(info);
        info.add(new ChatComponentTranslation("GT5U.infodata.vacuum_conveyor.contents"));
        if (identifier != null) {
            info.add(new ChatComponentTranslation("GT5U.infodata.vacuum_conveyor.hatch_id", identifier));
        }
        if (contents != null) {
            var components = contents.getComponents();
            for (var entry : components.entrySet()) {
                CircuitComponent cc = entry.getKey();
                for (var pair : entry.getValue()) {
                    final IChatComponent name = new ChatComponentTranslation(cc.nameKey)
                        .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW));
                    if (pair.getLeft() != null) name.appendSibling(
                        new ChatComponentTranslation("GT5U.infodata.vacuum_conveyor.renamed", pair.getLeft()));
                    info.add(
                        new ChatComponentText("").appendSibling(name.appendText(": "))
                            .appendSibling(
                                new ChatComponentNumber(pair.getRight())
                                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.WHITE))));
                }
            }
        }
    }

    @Override
    public @Nullable List<ItemStack> getItemsForHoloGlasses() {
        if (this.contents == null) return null;

        return contents.getRealItemRepresentations();
    }
}
