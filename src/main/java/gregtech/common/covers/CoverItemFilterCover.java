package gregtech.common.covers;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.common.util.Constants;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.utils.item.ItemStackHandler;
import com.cleanroommc.modularui.utils.item.LimitingItemStackHandler;
import com.google.common.io.ByteArrayDataInput;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentItemName;
import com.gtnewhorizons.modularui.api.screen.ModularWindow;

import cpw.mods.fml.common.network.ByteBufUtils;
import gregtech.api.covers.CoverContext;
import gregtech.api.gui.modularui.CoverUIBuildContext;
import gregtech.api.interfaces.ITexture;
import gregtech.api.util.GTByteBuffer;
import gregtech.api.util.GTUtility;
import gregtech.common.covers.modes.BlockMode;
import gregtech.common.covers.modes.FilterDirectionMode;
import gregtech.common.covers.modes.FilterType;
import gregtech.common.gui.modularui.cover.CoverItemFilterCoverGui;
import gregtech.common.gui.modularui.cover.base.CoverBaseGui;
import gregtech.common.gui.mui1.cover.ItemFilterCoverUIFactory;
import io.netty.buffer.ByteBuf;

public class CoverItemFilterCover extends Cover {

    private int mFilterMode;
    private final ItemStackHandler filter = new LimitingItemStackHandler(1, 1);

    public CoverItemFilterCover(CoverContext context, ITexture coverTexture) {
        super(context, coverTexture);
    }

    public int getFilterMode() {
        return mFilterMode;
    }

    public CoverItemFilterCover setFilterMode(int filterMode) {
        this.mFilterMode = filterMode;
        return this;
    }

    public ItemStackHandler getFilter() {
        return filter;
    }

    public FilterDirectionMode getFilterDirection() {
        return (getFilterMode() >> 2 & 0x1) == 0 ? FilterDirectionMode.INPUT : FilterDirectionMode.OUTPUT;
    }

    public void setFilterDirection(FilterDirectionMode ioMode) {
        FilterDirectionMode oldMode = getFilterDirection();
        if (ioMode == oldMode) return;

        int filterMode = getFilterMode();
        if (ioMode == FilterDirectionMode.INPUT) {
            filterMode &= 0x3;
        } else {
            filterMode |= 0x4;
        }
        setFilterMode(filterMode);
    }

    public FilterType getFilterType() {
        return (getFilterMode() & 0x1) == 0 ? FilterType.WHITELIST : FilterType.BLACKLIST;
    }

    public void setFilterType(FilterType filterType) {
        FilterType oldFilterType = getFilterType();
        if (filterType == oldFilterType) return;

        int filterMode = getFilterMode();
        if (filterType == FilterType.WHITELIST) {
            filterMode &= 0x6;
        } else {
            filterMode |= 0x1;
        }
        setFilterMode(filterMode);
    }

    public BlockMode getBlockMode() {
        return (getFilterMode() >> 1 & 0x1) == 0 ? BlockMode.BLOCK : BlockMode.ALLOW;
    }

    public void setBlockMode(BlockMode blockMode) {
        BlockMode oldBlockMode = getBlockMode();
        if (blockMode == oldBlockMode) return;

        int filterMode = getFilterMode();
        if (blockMode == BlockMode.BLOCK) {
            filterMode &= 0x5;
        } else {
            filterMode |= 0x2;
        }
        setFilterMode(filterMode);
    }

    private boolean matchesFilter(ItemStack stack) {
        ItemStack filterStack = filter.getStackInSlot(0);
        boolean matches = GTUtility.areStacksEqual(filterStack, stack);
        return (getFilterType() == FilterType.WHITELIST) == matches;
    }

    @Override
    public boolean allowsItemInsert(ItemStack stack) {
        if (getFilterDirection() == FilterDirectionMode.INPUT) return matchesFilter(stack);
        return getBlockMode() == BlockMode.ALLOW;
    }

    @Override
    public boolean allowsItemExtract(ItemStack stack) {
        if (getFilterDirection() == FilterDirectionMode.OUTPUT) return matchesFilter(stack);
        return getBlockMode() == BlockMode.ALLOW;
    }

    @Override
    protected void readDataFromNbt(NBTBase nbt) {
        if (!(nbt instanceof NBTTagCompound tag)) return;
        mFilterMode = tag.getInteger("mFilterMode");
        if (tag.hasKey("filter", Constants.NBT.TAG_COMPOUND)) {
            filter.deserializeNBT(tag.getCompoundTag("filter"));
        }
    }

    @Override
    protected void readSettingsDataFromNbt(NBTBase nbt) {
        if (nbt instanceof NBTTagCompound tag) mFilterMode = tag.getInteger("mFilterMode");
    }

    @Override
    public void readDataFromPacket(ByteArrayDataInput byteData) {
        mFilterMode = byteData.readByte();
        filter.deserializeNBT(GTByteBuffer.readCompoundTagFromGreggyByteBuf(byteData));
    }

    @Override
    protected @NotNull NBTBase saveDataToNbt() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("mFilterMode", mFilterMode);
        tag.setTag("filter", filter.serializeNBT());
        return tag;
    }

    @Override
    protected void writeDataToByteBuf(ByteBuf byteBuf) {
        byteBuf.writeByte(mFilterMode);
        ByteBufUtils.writeTag(byteBuf, filter.serializeNBT());
    }

    @Override
    public boolean onCoverRightClick(EntityPlayer aPlayer, float aX, float aY, float aZ) {
        final ItemStack tStack = aPlayer.inventory.getCurrentItem();
        if (tStack != null) {
            filter.setStackInSlot(0, GTUtility.copyAmountUnsafe(1, tStack));
            GTUtility.sendChatTrans(
                aPlayer,
                "GT5U.chat.cover.item_filter",
                new ChatComponentText("[").appendSibling(new ChatComponentItemName(tStack))
                    .appendText("]"));
        } else {
            filter.setStackInSlot(0, null);
            GTUtility.sendChatTrans(aPlayer, "GT5U.chat.cover.item_filter.cleared");
        }
        return true;
    }

    @Override
    public void onCoverScrewdriverClick(EntityPlayer aPlayer, float aX, float aY, float aZ) {
        setFilterType(getFilterType() == FilterType.WHITELIST ? FilterType.BLACKLIST : FilterType.WHITELIST);
        GTUtility.sendChatTrans(
            aPlayer,
            getFilterType() == FilterType.BLACKLIST ? "GT5U.chat.cover.item_filter.mode.black"
                : "GT5U.chat.cover.item_filter.mode.white");
    }

    @Override
    public boolean letsRedstoneGoIn() {
        return true;
    }

    @Override
    public boolean letsRedstoneGoOut() {
        return true;
    }

    @Override
    public boolean letsEnergyIn() {
        return true;
    }

    @Override
    public boolean letsEnergyOut() {
        return true;
    }

    @Override
    public boolean letsItemsIn(int aSlot) {
        return true;
    }

    @Override
    public boolean letsItemsOut(int aSlot) {
        return true;
    }

    @Override
    public boolean alwaysLookConnected() {
        return true;
    }

    @Override
    protected @NotNull CoverBaseGui<?> getCoverGui() {
        return new CoverItemFilterCoverGui(this);
    }

    @Override
    public boolean hasCoverGUI() {
        return true;
    }

    @Override
    public ModularWindow createWindow(CoverUIBuildContext buildContext) {
        return new ItemFilterCoverUIFactory(buildContext).createWindow();
    }

}
