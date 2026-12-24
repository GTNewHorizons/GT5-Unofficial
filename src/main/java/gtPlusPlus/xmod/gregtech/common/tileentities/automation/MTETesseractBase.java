package gtPlusPlus.xmod.gregtech.common.tileentities.automation;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;

import gregtech.GTMod;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.tileentity.IDigitalChest;
import gregtech.api.interfaces.tileentity.IGregTechDeviceInformation;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicTank;
import gregtech.api.modularui2.GTGuis;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.GTSplit;
import gregtech.api.util.GTUtility;
import gtPlusPlus.core.lib.GTPPCore;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;

public abstract class MTETesseractBase extends MTEBasicTank {

    protected static final int DISCONNECTED = 0;
    protected static final int CONNECTED = 1;
    protected static final int OCCUPIED = 2;

    private static final ITexture[] FRONT_TEXTURES = { TextureFactory.of(TexturesGtBlock.Casing_Machine_Dimensional),
        TextureFactory.of(TexturesGtBlock.Casing_Machine_Screen_Frequency) };

    private static final ITexture[] SIDE_TEXTURES = { TextureFactory.of(TexturesGtBlock.Casing_Machine_Dimensional),
        TextureFactory.of(Textures.GlobalIcons.VOID) };

    protected int frequency;
    protected UUID ownerUuid;

    protected MTETesseractBase(int id, String name, String regionalName, int tier) {
        super(id, name, regionalName, tier, 3, "");
    }

    protected MTETesseractBase(String name, int tier, String[] description, ITexture[][][] textures) {
        super(name, tier, 3, description, textures);
    }

    @Override
    public final String[] getDescription() {
        return GTSplit
            .splitLocalizedWithSuffix("gt.blockmachines." + getMetaName() + ".tooltip", GTPPCore.GT_Tooltip.get());
    }

    protected final boolean isServerTile() {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        return base != null && base.getWorld() != null && base.isServerSide();
    }

    protected final void resolveOwner() {
        if (ownerUuid != null || !isServerTile()) return;
        IGregTechTileEntity base = getBaseMetaTileEntity();
        UUID owner = base.getOwnerUuid();
        if (owner == null || owner.equals(GTUtility.defaultUuid)) {
            String name = base.getOwnerName();
            owner = name == null || name.isEmpty() ? null
                : GTMod.proxy()
                    .getPlayersUUID(name);
        }
        if (owner != null && !owner.equals(GTUtility.defaultUuid)) {
            ownerUuid = owner;
            base.markDirty();
        }
    }

    @Override
    public void saveNBTData(NBTTagCompound nbt) {
        nbt.setInteger("mFrequency", frequency);
        if (ownerUuid != null) nbt.setString("mOwner", ownerUuid.toString());
    }

    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        frequency = nbt.getInteger("mFrequency");
        ownerUuid = readOwner(nbt.getString("mOwner"));
        if (ownerUuid == null) ownerUuid = readOwner(nbt.getString("mOnwer"));
    }

    private static UUID readOwner(String value) {
        if (value.isEmpty()) return null;
        try {
            UUID owner = UUID.fromString(value);
            return owner.equals(GTUtility.defaultUuid) ? null : owner;
        } catch (IllegalArgumentException invalidOwner) {
            // Old or malformed saves can recover ownership from the base tile.
            return null;
        }
    }

    private boolean canConfigure(EntityPlayer player) {
        return player.getUniqueID()
            .equals(ownerUuid);
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity base, EntityPlayer player) {
        if (!base.isServerSide()) return true;
        resolveOwner();
        if (ownerUuid == null && player.getCommandSenderName()
            .equalsIgnoreCase(base.getOwnerName())) {
            ownerUuid = player.getUniqueID();
            base.markDirty();
        }
        if (canConfigure(player)) {
            openGui(player);
        } else {
            GTUtility.sendChatTrans(player, getNotOwnerKey());
        }
        return true;
    }

    protected abstract String getNotOwnerKey();

    protected void onFrequencyChanged() {}

    private void setFrequency(int frequency) {
        if (this.frequency == frequency) return;
        this.frequency = frequency;
        onFrequencyChanged();
        getBaseMetaTileEntity().markDirty();
        getBaseMetaTileEntity().issueBlockUpdate();
    }

    @Override
    protected boolean useMui2() {
        return true;
    }

    @Override
    protected boolean forceUseMui2() {
        return true;
    }

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager syncManager, UISettings uiSettings) {
        IntSyncValue frequencySync = new IntSyncValue(
            () -> frequency,
            value -> { if (isServerTile() && canConfigure(data.getPlayer())) setFrequency(value); }).allowC2S();
        IntSyncValue status = new IntSyncValue(this::getConnectionStatus);
        syncManager.syncValue("tesseract_status", status);
        return GTGuis.mteTemplatePanelBuilder(this, data, syncManager, uiSettings)
            .doesBindPlayerInventory(false)
            .doesAddGregTechLogo(false)
            .setHeight(80)
            .build()
            .child(
                IKey.lang("gt.interact.desc.freq")
                    .asWidget()
                    .pos(8, 20)
                    .size(65, 16))
            .child(
                new TextFieldWidget().setFormatAsInteger(true)
                    .value(frequencySync)
                    .numbersInt(Integer.MIN_VALUE, Integer.MAX_VALUE)
                    .pos(76, 20)
                    .size(92, 16))
            .child(IKey.lang(() -> switch (status.getIntValue()) {
            case CONNECTED -> "GT5U.chat.connected";
            case OCCUPIED -> "GT5U.chat.tesseract.occupied";
            default -> "GT5U.chat.disconnected";
            })
                .asWidget()
                .pos(8, 44)
                .size(160, 16));
    }

    protected abstract int getConnectionStatus();

    protected abstract MTETesseractGenerator getSource();

    private IGregTechTileEntity getSourceBase() {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (!isServerTile() || !base.isAllowedToWork()) return null;
        MTETesseractGenerator source = getSource();
        if (source == null) return null;
        IGregTechTileEntity sourceBase = source.getBaseMetaTileEntity();
        return source.isValidTesseractGenerator(null, true) ? sourceBase : null;
    }

    private IGregTechTileEntity getTargetBase() {
        IGregTechTileEntity sourceBase = getSourceBase();
        if (sourceBase == null) return null;
        TileEntity target = sourceBase.getTileEntityAtSide(sourceBase.getBackFacing());
        if (!(target instanceof IGregTechTileEntity gt) || !(gt.getMetaTileEntity() instanceof MTETesseractBase next)) {
            return sourceBase;
        }
        // Directly chained Tesseracts must not recurse into themselves or a cycle.
        Set<MTETesseractBase> visited = new HashSet<>();
        visited.add(this);
        while (visited.add(next)) {
            IGregTechTileEntity nextBase = next.getSourceBase();
            if (nextBase == null) return null;
            target = nextBase.getTileEntityAtSide(nextBase.getBackFacing());
            if (!(target instanceof IGregTechTileEntity nextGt)
                || !(nextGt.getMetaTileEntity() instanceof MTETesseractBase nextTesseract)) return sourceBase;
            next = nextTesseract;
        }
        return null;
    }

    private TileEntity getTargetTile() {
        IGregTechTileEntity base = getTargetBase();
        return base == null ? null : base.getTileEntityAtSide(base.getBackFacing());
    }

    private IInventory getTargetInventory() {
        IGregTechTileEntity base = getTargetBase();
        return base == null ? null : base.getIInventoryAtSide(base.getBackFacing());
    }

    private IFluidHandler getTargetFluidHandler() {
        IGregTechTileEntity base = getTargetBase();
        return base == null ? null : base.getITankContainerAtSide(base.getBackFacing());
    }

    private IDigitalChest getTargetDigitalChest() {
        return getTargetTile() instanceof IDigitalChest chest ? chest : null;
    }

    private IGregTechDeviceInformation getTargetInformation() {
        return getTargetTile() instanceof IGregTechDeviceInformation info && info.isGivingInformation() ? info : null;
    }

    public boolean isSendingInformation() {
        return getTargetInformation() != null;
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        IGregTechDeviceInformation target = getTargetInformation();
        if (target != null) {
            target.getInfoData(info);
            return;
        }
        info.add(new ChatComponentTranslation(getLocalNameKey()));
        info.add(new ChatComponentTranslation("gtpp.infodata.tesseract_generator.frequency", frequency));
        info.add(new ChatComponentTranslation(switch (getConnectionStatus()) {
            case CONNECTED -> "gtpp.infodata.tesseract_generator.status.active";
            case OCCUPIED -> "GT5U.chat.tesseract.occupied";
            default -> "gtpp.infodata.tesseract_generator.status.inactive";
        }));
    }

    @Override
    public boolean isGivingInformation() {
        return true;
    }

    @Override
    public boolean isDigitalChest() {
        IDigitalChest chest = getTargetDigitalChest();
        return chest != null && chest.isDigitalChest();
    }

    @Override
    public ItemStack[] getStoredItemData() {
        IDigitalChest chest = getTargetDigitalChest();
        return chest == null ? GTValues.emptyItemStackArray : chest.getStoredItemData();
    }

    @Override
    public void setItemCount(int count) {
        IDigitalChest chest = getTargetDigitalChest();
        if (chest != null) chest.setItemCount(count);
    }

    @Override
    public int getMaxItemCount() {
        IDigitalChest chest = getTargetDigitalChest();
        return chest == null ? 0 : chest.getMaxItemCount();
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        IInventory inventory = getTargetInventory();
        if (inventory == null) return GTValues.emptyIntArray;
        if (inventory instanceof ISidedInventory sided) return sided.getAccessibleSlotsFromSide(side);
        int[] slots = new int[inventory.getSizeInventory()];
        for (int i = 0; i < slots.length; i++) slots[i] = i;
        return slots;
    }

    @Override
    public boolean canInsertItem(int index, ItemStack stack, int side) {
        IInventory inventory = getTargetInventory();
        return inventory != null
            && (!(inventory instanceof ISidedInventory sided) || sided.canInsertItem(index, stack, side));
    }

    @Override
    public boolean canExtractItem(int index, ItemStack stack, int side) {
        IInventory inventory = getTargetInventory();
        return inventory != null
            && (!(inventory instanceof ISidedInventory sided) || sided.canExtractItem(index, stack, side));
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack) {
        IInventory inventory = getTargetInventory();
        return inventory != null && inventory.isItemValidForSlot(index, stack);
    }

    @Override
    public int getSizeInventory() {
        IInventory inventory = getTargetInventory();
        return inventory == null ? 0 : inventory.getSizeInventory();
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        IInventory inventory = getTargetInventory();
        return inventory == null ? null : inventory.getStackInSlot(index);
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        IInventory inventory = getTargetInventory();
        if (inventory != null) inventory.setInventorySlotContents(index, stack);
    }

    @Override
    public ItemStack decrStackSize(int index, int amount) {
        IInventory inventory = getTargetInventory();
        return inventory == null ? null : inventory.decrStackSize(index, amount);
    }

    @Override
    public String getInventoryName() {
        IInventory inventory = getTargetInventory();
        return inventory == null ? "" : inventory.getInventoryName();
    }

    @Override
    public int getInventoryStackLimit() {
        IInventory inventory = getTargetInventory();
        return inventory == null ? 0 : inventory.getInventoryStackLimit();
    }

    @Override
    public boolean canFill(ForgeDirection side, Fluid fluid) {
        IFluidHandler handler = getTargetFluidHandler();
        return handler != null && handler.canFill(side, fluid);
    }

    @Override
    public boolean canDrain(ForgeDirection side, Fluid fluid) {
        IFluidHandler handler = getTargetFluidHandler();
        return handler != null && handler.canDrain(side, fluid);
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection side) {
        IFluidHandler handler = getTargetFluidHandler();
        return handler == null ? GTValues.emptyFluidTankInfo : handler.getTankInfo(side);
    }

    @Override
    public int fill(ForgeDirection side, FluidStack fluid, boolean doFill) {
        IFluidHandler handler = getTargetFluidHandler();
        return handler == null ? 0 : handler.fill(side, fluid, doFill);
    }

    @Override
    public FluidStack drain(ForgeDirection side, int amount, boolean doDrain) {
        IFluidHandler handler = getTargetFluidHandler();
        return handler == null ? null : handler.drain(side, amount, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection side, FluidStack fluid, boolean doDrain) {
        IFluidHandler handler = getTargetFluidHandler();
        return handler == null ? null : handler.drain(side, fluid, doDrain);
    }

    @Override
    public boolean isFacingValid(ForgeDirection facing) {
        return true;
    }

    @Override
    public boolean isOutputFacing(ForgeDirection side) {
        return side == getBaseMetaTileEntity().getBackFacing();
    }

    @Override
    public boolean isValidSlot(int index) {
        return false;
    }

    @Override
    public boolean ownerControl() {
        return true;
    }

    @Override
    public int getProgresstime() {
        return getConnectionStatus() == CONNECTED ? 999 : 0;
    }

    @Override
    public int maxProgresstime() {
        return 1000;
    }

    @Override
    public boolean allowPullStack(IGregTechTileEntity base, int index, ForgeDirection side, ItemStack stack) {
        return false;
    }

    @Override
    public boolean allowPutStack(IGregTechTileEntity base, int index, ForgeDirection side, ItemStack stack) {
        return false;
    }

    @Override
    public ITexture[][][] getTextureSet(ITexture[] textures) {
        return new ITexture[0][0][0];
    }

    @Override
    public boolean doesFillContainers() {
        return false;
    }

    @Override
    public boolean doesEmptyContainers() {
        return false;
    }

    @Override
    public boolean canTankBeFilled() {
        return false;
    }

    @Override
    public boolean canTankBeEmptied() {
        return false;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity base, ForgeDirection side, ForgeDirection facing, int colorIndex,
        boolean active, boolean redstone) {
        return side == facing ? FRONT_TEXTURES : SIDE_TEXTURES;
    }
}
