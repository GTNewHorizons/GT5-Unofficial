package gregtech.common.tileentities.storage;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumberCompact;
import static gregtech.api.enums.ItemList.Tool_DataStick;
import static gregtech.api.enums.Textures.BlockIcons.MACHINE_CASINGS;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_PIPE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_SCHEST;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_SCHEST_GLOW;
import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.google.common.io.ByteArrayDataInput;
import com.gtnewhorizon.gtnhlib.capability.item.ItemIO;
import com.gtnewhorizon.gtnhlib.capability.item.ItemSink;
import com.gtnewhorizon.gtnhlib.capability.item.ItemSource;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentItemName;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.gtnhlib.item.AbstractInventoryIterator;
import com.gtnewhorizon.gtnhlib.item.ImmutableItemStack;
import com.gtnewhorizon.gtnhlib.item.InventoryIterator;
import com.gtnewhorizon.gtnhlib.item.ItemStackNBT;
import com.gtnewhorizon.gtnhlib.item.SimpleItemIO;
import com.gtnewhorizon.gtnhlib.util.ItemUtil;
import com.gtnewhorizon.gtnhlib.util.numberformatting.options.CompactOptions;

import appeng.api.config.AccessRestriction;
import appeng.api.config.Actionable;
import appeng.api.networking.security.BaseActionSource;
import appeng.api.storage.IMEMonitor;
import appeng.api.storage.IMEMonitorHandlerReceiver;
import appeng.api.storage.StorageChannel;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IItemList;
import appeng.util.item.AEItemStack;
import appeng.util.item.ItemList;
import cpw.mods.fml.common.Optional;
import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import fox.spiteful.avaritia.items.ItemMatterCluster;
import fox.spiteful.avaritia.items.ItemStackWrapper;
import gregtech.api.enums.Mods;
import gregtech.api.interfaces.IDataCopyable;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IItemLockable;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTETieredMachineBlock;
import gregtech.api.render.ISBRInventoryContext;
import gregtech.api.render.ISBRWorldContext;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.DataStickDisplay;
import gregtech.api.util.GTByteBuffer;
import gregtech.api.util.GTItemTransfer;
import gregtech.api.util.GTUtility;
import gregtech.common.gui.modularui.singleblock.base.MTEDigitalChestBaseGui;
import gregtech.common.render.DigitalStorageRenderer;
import gregtech.common.render.IMTERenderer;
import gregtech.crossmod.ae2.IMEAwareItemInventory;
import gregtech.crossmod.ae2.MEItemInventoryHandler;
import io.netty.buffer.ByteBuf;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

public abstract class MTEDigitalChestBase extends MTETieredMachineBlock
    implements IMEMonitor<IAEItemStack>, IMEAwareItemInventory, IDataCopyable, IItemLockable, IMTERenderer {

    private static final long RENDER_UPDATE_INTERVAL = 20;
    public static final CompactOptions DISPLAY_COUNT_FORMAT = new CompactOptions().setDecimalPlaces(1);

    private ItemStack lastRenderItem;
    private int lastRenderCount;
    private long lastRenderPacketTick = Long.MIN_VALUE;

    private ItemStack displayItem;
    private String displayItemCountText;
    private EntityItem displayEntity;
    private ItemStack displayEntityStack;

    protected boolean mVoidOverflow = false;
    private boolean mVoidFull;
    private boolean passThroughOtherItems;
    private boolean inputFilterDisabled;
    private boolean autoOutputItems;
    private boolean mAllowInputFromOutputSide = true;
    private boolean mOutputToSlot = true;
    private ItemStack lockedItem;
    private boolean lockNextItem;
    private boolean blockExternalAccess;
    private final MEItemInventoryHandler<?> meInventoryHandler = new MEItemInventoryHandler<>(this) {

        @Override
        protected IItemList<IAEItemStack> gatherItems(IItemList<IAEItemStack> out) {
            super.gatherItems(out);
            if (mInventory[0] != null) out.add(AEItemStack.create(mInventory[0]));
            return out;
        }
    };

    private int lastStoredCount;
    private ItemStack lastStoredItem;
    private ItemStack lastExtraItem;
    private ItemStack lastInputItem;
    private boolean deferInventoryChanges;

    private final InsertionState liveInsertionState = new InsertionState(false);

    private final class InsertionState {

        private final boolean simulated;
        private final boolean borrowInputTag;
        private ItemStack item;
        private int count;
        private ItemStack output;
        private boolean outputDetached;
        private ItemStack input;
        private boolean inputDetached;

        private InsertionState(boolean simulated) {
            this(simulated, false);
        }

        private InsertionState(boolean simulated, boolean borrowInputTag) {
            this.simulated = simulated;
            this.borrowInputTag = borrowInputTag;
            if (simulated) {
                item = getItemStack();
                count = getItemCount();
                output = mInventory[1];
                input = mInventory[0];
            }
        }

        private ItemStack getStoredItem() {
            return simulated ? item : getItemStack();
        }

        private void setStoredItem(ItemStack stack) {
            if (simulated) item = stack;
            else setItemStack(stack);
        }

        private int getStoredCount() {
            return simulated ? count : getItemCount();
        }

        private void setStoredCount(int amount) {
            if (simulated) count = amount;
            else setItemCount(amount);
        }

        private ItemStack getOutput() {
            if (simulated && !outputDetached) {
                output = GTUtility.copy(output);
                outputDetached = true;
            }
            return simulated ? output : mInventory[1];
        }

        private void setOutput(ItemStack stack) {
            if (simulated) {
                output = stack;
                outputDetached = true;
            } else mInventory[1] = stack;
        }

        private ItemStack getInput() {
            if (simulated && !inputDetached) {
                input = GTUtility.copy(input);
                inputDetached = true;
            }
            return simulated ? input : mInventory[0];
        }

        private void setInput(ItemStack stack) {
            if (simulated) {
                input = stack;
                inputDetached = true;
            } else mInventory[0] = stack;
        }

        private @Nullable ItemStack getTargetItemType() {
            if (lockedItem != null) return lockedItem;
            if (getStoredCount() > 0) return getStoredItem();
            ItemStack currentOutput = getOutput();
            return currentOutput != null && !isMatterCluster(currentOutput) ? currentOutput : null;
        }

        private boolean canReclaimOutput(@Nullable ItemStack storedItem, long storageLimit) {
            if (storedItem == null) return false;
            ItemStack currentOutput = getOutput();
            return currentOutput == null || (sameItemType(currentOutput, storedItem)
                && (long) getStoredCount() + currentOutput.stackSize <= storageLimit);
        }

        private void reclaimOutput() {
            ItemStack currentOutput = getOutput();
            if (currentOutput == null) return;
            storeItems(currentOutput, currentOutput.stackSize);
            setOutput(null);
        }

        private void storeItems(ItemStack storedItem, long itemCount) {
            if (getStoredCount() <= 0) {
                setStoredItem(simulated && borrowInputTag ? storedItem : GTUtility.copyAmount(1, storedItem));
                if (!simulated && lockNextItem) {
                    lockedItem = GTUtility.copyAmount(1, storedItem);
                    lockNextItem = false;
                }
            }
            setStoredCount((int) (getStoredCount() + itemCount));
        }
    }

    private static final class MatterClusterEntry {

        private final ItemStack item;
        private final int itemCount;
        private final int totalItemCount;
        private final int entryCount;

        private MatterClusterEntry(ItemStack item, int itemCount, int totalItemCount, int entryCount) {
            this.item = item;
            this.itemCount = itemCount;
            this.totalItemCount = totalItemCount;
            this.entryCount = entryCount;
        }
    }

    public MTEDigitalChestBase(int aID, String aName, String aNameRegional, int aTier) {
        super(
            aID,
            aName,
            aNameRegional,
            aTier,
            3,
            GTUtility.breakLines(
                translateToLocalFormatted("GT5U.machines.digitalchest.tooltip", formatNumber(commonSizeCompute(aTier))),
                translateToLocalFormatted(
                    "GT5U.machines.digitalchest.autooutput.rate",
                    formatNumber(autoOutputLimit(aTier))),
                translateToLocal("GT5U.machines.digitalchest.tooltip1"),
                translateToLocal("GT5U.machines.digitaltank.tooltip1")));
    }

    protected static int commonSizeCompute(int tier) {
        return switch (tier) {
            case 1 -> 4000000;
            case 2 -> 8000000;
            case 3 -> 16000000;
            case 4 -> 32000000;
            case 5 -> 64000000;
            case 6 -> 128000000;
            case 7 -> 256000000;
            case 8 -> 512000000;
            case 9 -> 1024000000;
            case 10 -> 2147483640;
            default -> 0;
        };
    }

    public MTEDigitalChestBase(String aName, int aTier, String[] aDescription, ITexture[][][] aTextures) {
        super(aName, aTier, 3, aDescription, aTextures);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean renderInWorld(ISBRWorldContext ctx) {
        return DigitalStorageRenderer.renderChestInWorld(this, ctx);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean renderInInventory(ISBRInventoryContext ctx) {
        return DigitalStorageRenderer.renderChestInInventory(this, ctx);
    }

    @Override
    public void renderTESR(double x, double y, double z, float timeSinceLastTick) {
        DigitalStorageRenderer.renderChestStack(this, x, y, z, timeSinceLastTick);
    }

    public ForgeDirection getDisplayFacing() {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base == null) return ForgeDirection.WEST;
        return base.getFrontFacing()
            .getOpposite();
    }

    @Override
    public void writeToStream(ByteBuf buffer) {
        super.writeToStream(buffer);
        ItemStack stack = getRenderItem();
        buffer.writeInt(getRenderItemCount(stack));
        ByteBufUtils.writeItemStack(buffer, stack);
    }

    @Override
    public void readFromStream(ByteBuf buffer) {
        super.readFromStream(buffer);
        int count = buffer.readInt();
        ItemStack stack = ByteBufUtils.readItemStack(buffer);
        updateClientDisplay(stack, stack == null ? 0 : count);
    }

    @Override
    public void encodeRenderData(ByteBuf buffer) {
        ItemStack stack = getRenderItem();
        buffer.writeInt(getRenderItemCount(stack));
        buffer.writeBoolean(stack != null);
        if (stack != null) {
            ByteBufUtils.writeTag(buffer, stack.writeToNBT(new NBTTagCompound()));
        }
    }

    @Override
    public void decodeRenderData(ByteArrayDataInput buffer) {
        int count = buffer.readInt();
        if (buffer.readBoolean()) {
            updateClientDisplay(
                ItemStack.loadItemStackFromNBT(GTByteBuffer.readCompoundTagFromGreggyByteBuf(buffer)),
                count);
        } else {
            updateClientDisplay(null, 0);
        }
    }

    private ItemStack getRenderItem() {
        ItemStack stack = getItemStack();
        if (stack == null) stack = mInventory[0];
        if (stack == null) stack = mInventory[1];
        return stack;
    }

    private int getRenderItemCount(ItemStack stack) {
        long count = getItemCount();
        if (stack != null) {
            if (GTUtility.areStacksEqual(mInventory[0], stack)) count += mInventory[0].stackSize;
            if (GTUtility.areStacksEqual(mInventory[1], stack)) count += mInventory[1].stackSize;
        }
        return Math.clamp(count, 0, Integer.MAX_VALUE);
    }

    public ItemStack getClientDisplayItem() {
        return displayItem;
    }

    public String getClientDisplayItemCountText() {
        return displayItemCountText;
    }

    private void updateClientDisplay(ItemStack stack, int count) {
        displayItem = stack;
        displayItemCountText = formatNumberCompact(count, DISPLAY_COUNT_FORMAT);
        if (stack == null) {
            displayEntity = null;
            displayEntityStack = null;
        }
    }

    public EntityItem getClientDisplayEntity() {
        if (displayItem == null) return null;
        if (displayEntity == null || !GTUtility.areStacksEqual(displayEntityStack, displayItem)) {
            IGregTechTileEntity base = getBaseMetaTileEntity();
            if (base == null || base.getWorld() == null) return null;
            displayEntityStack = displayItem.copy();
            displayEntityStack.stackSize = 1;
            displayEntity = new EntityItem(
                base.getWorld(),
                base.getXCoord() + 0.5,
                base.getYCoord() + 0.25,
                base.getZCoord() + 0.5,
                displayEntityStack);
            displayEntity.hoverStart = 0;
        }
        return displayEntity;
    }

    @Override
    public void addAdditionalTooltipInformation(ItemStack stack, List<String> tooltip) {
        if (ItemStackNBT.hasKey(stack, "mItemStack")) {
            final ItemStack tContents = ItemStack
                .loadItemStackFromNBT(stack.stackTagCompound.getCompoundTag("mItemStack"));
            final int tSize = stack.stackTagCompound.getInteger("mItemCount");
            if (tContents != null && tSize > 0) {
                tooltip.add(
                    StatCollector.translateToLocalFormatted("gt.tileentity.chest_info", tContents.getDisplayName()));
                tooltip.add(StatCollector.translateToLocalFormatted("gt.tileentity.chest_amount", formatNumber(tSize)));
            }
        }
        if (ItemStackNBT.hasKey(stack, "lockedItem")) {
            ItemStack locked = ItemStack.loadItemStackFromNBT(stack.stackTagCompound.getCompoundTag("lockedItem"));
            if (locked != null) {
                tooltip.add(translateToLocalFormatted("GT5U.item.tank.locked_to", locked.getDisplayName()));
            }
        }
    }

    @Override
    public void addListener(IMEMonitorHandlerReceiver imeMonitorHandlerReceiver, Object o) {
        // A new listener reads the current inventory, including changes earlier listeners are still owed
        if (meInventoryHandler.hasListeners()) captureInventoryChanges(true);
        else updateInventorySnapshot();
        meInventoryHandler.addListener(imeMonitorHandlerReceiver, o);
    }

    @Override
    public void removeListener(IMEMonitorHandlerReceiver imeMonitorHandlerReceiver) {
        meInventoryHandler.removeListener(imeMonitorHandlerReceiver);
    }

    @Override
    public AccessRestriction getAccess() {
        return meInventoryHandler.getAccess();
    }

    @Override
    public boolean isPrioritized(IAEItemStack iaeItemStack) {
        ItemStack stack = iaeItemStack == null ? null : iaeItemStack.getItemStack();
        if (isMatterCluster(stack)) {
            ItemStack targetItem = getMatterClusterTargetItem();
            return targetItem != null && getMatterClusterEntry(stack, targetItem) != null;
        }
        return iaeItemStack != null && matchesAERequest(iaeItemStack, getTargetItemType());
    }

    @Override
    public boolean canAccept(IAEItemStack iaeItemStack) {
        if (iaeItemStack == null || iaeItemStack.getStackSize() <= 0) return false;
        IAEItemStack remainder = injectItems(iaeItemStack, Actionable.SIMULATE, null);
        return remainder == null || remainder.getStackSize() < iaeItemStack.getStackSize();
    }

    @Override
    public int getPriority() {
        return meInventoryHandler.getPriority();
    }

    @Override
    public int getSlot() {
        return meInventoryHandler.getSlot();
    }

    @Override
    public boolean validForPass(int i) {
        return meInventoryHandler.validForPass(i);
    }

    @Override
    public IItemList<IAEItemStack> getAvailableItems(final IItemList<IAEItemStack> out, int iteration) {
        return meInventoryHandler.getAvailableItems(out, iteration);
    }

    @Override
    public IItemList<IAEItemStack> getStorageList() {
        return meInventoryHandler.getStorageList();
    }

    @Override
    public int getMaxItemCount() {
        return commonSizeCompute(mTier);
    }

    @Override
    public int getItemCapacity() {
        return getMaxItemCount();
    }

    public long getTrueItemCount() {
        long count = getItemCount();
        if (sameItemType(getStoredItemType(), mInventory[1])) {
            count += mInventory[1].stackSize;
        }
        return count;
    }

    @Override
    public ItemStack getExtraItemStack() {
        return mInventory[1];
    }

    @Override
    public void setExtraItemStack(ItemStack stack) {
        mInventory[1] = stack;
    }

    @Override
    public ITexture[][][] getTextureSet(ITexture[] aTextures) {
        return new ITexture[0][0][0];
    }

    @Override
    public IAEItemStack injectItems(final IAEItemStack input, final Actionable mode, final BaseActionSource src) {
        if (input == null || input.getStackSize() <= 0 || getBaseMetaTileEntity() == null) return input;
        if (mode == Actionable.MODULATE) collectInventoryChanges(true);
        ItemStack item = input.getItemStack();
        InsertionState state = mode == Actionable.SIMULATE ? new InsertionState(true) : liveInsertionState;
        long remaining;
        if (isMatterCluster(item)) {
            if (!mVoidFull && !inputFilterDisabled) {
                ItemStack target = state.getTargetItemType();
                if (getMatterClusterEntry(item, target) == null
                    && (!passThroughOtherItems || !state.canReclaimOutput(target, getItemCapacity()))) return input;
            }
            // AE accepts the original item identity, then normal ticking unpacks the cluster
            remaining = bufferInputItems(item, input.getStackSize(), state);
        } else {
            ItemStack target = state.getTargetItemType();
            if (passThroughOtherItems && !matchesAERequest(input, target)) target = state.getOutput();
            ItemStack routed = itemForAEDestination(input, item, target);
            remaining = insertOrdinaryItems(routed, input.getStackSize(), state, false);
            if (remaining > 0 && inputFilterDisabled) {
                ItemStack buffered = itemForAEDestination(input, routed, state.getInput());
                remaining = bufferInputItems(buffered, remaining, state);
            }
        }
        if (mode == Actionable.MODULATE) notifyInventoryChanges();
        return mVoidFull || remaining == 0 ? null
            : input.copy()
                .setStackSize(remaining);
    }

    // AE merges absent and empty tags. Keep the physical tag of each stack being topped up
    private static ItemStack itemForAEDestination(IAEItemStack request, ItemStack offered, ItemStack destination) {
        return request.getTagCompound() == null && matchesAERequest(request, destination) ? destination : offered;
    }

    private static boolean isMatterCluster(ItemStack stack) {
        return Mods.Avaritia.isModLoaded() && isMatterClusterLoaded(stack);
    }

    @Optional.Method(modid = Mods.ModIDs.AVARITIA)
    private static boolean isMatterClusterLoaded(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemMatterCluster;
    }

    private long insertMatterClusters(ItemStack cluster, long clusterCount, InsertionState state, boolean forced) {
        if (clusterCount <= 0) return 0;
        ItemStack currentItem = state.getTargetItemType();
        MatterClusterEntry entry = getMatterClusterEntry(cluster, currentItem);
        long storageLimit = forced ? Integer.MAX_VALUE : getItemCapacity();
        if (entry == null) return forced || passThroughOtherItems
            ? passMatterClusterThrough(cluster, clusterCount, currentItem, storageLimit, state)
            : clusterCount;
        long storedCount = state.getStoredCount();
        ItemStack output = state.getOutput();
        if (sameItemType(output, entry.item)) storedCount += output.stackSize;
        long availableSpace = Math.max(0, storageLimit - storedCount);
        long wholeClusters = getWholeClustersToConsume(entry, clusterCount, availableSpace);
        if (wholeClusters > 0) {
            long itemsToStore = Math.min(availableSpace, saturatedMultiply(wholeClusters, entry.itemCount));
            if (itemsToStore > 0) state.storeItems(entry.item, itemsToStore);
            if (!state.simulated) markDirty();
            clusterCount -= wholeClusters;
            availableSpace -= itemsToStore;
            if (clusterCount <= 0 || mVoidOverflow) return clusterCount;
        }
        return insertPartialMatterCluster(cluster, clusterCount, entry, availableSpace, storageLimit, state);
    }

    private long passMatterClusterThrough(ItemStack cluster, long clusterCount, @Nullable ItemStack currentItem,
        long storageLimit, InsertionState state) {
        if (!state.canReclaimOutput(currentItem, storageLimit)) return clusterCount;
        state.reclaimOutput();
        ItemStack output = cluster.copy();
        output.stackSize = 1;
        state.setOutput(output);
        if (!state.simulated) {
            markDirty();
        }
        return clusterCount - 1;
    }

    private long getWholeClustersToConsume(MatterClusterEntry entry, long clusterCount, long availableSpace) {
        if (entry.entryCount != 1) return 0;
        if (mVoidOverflow) return clusterCount;
        return Math.min(clusterCount, availableSpace / entry.itemCount);
    }

    private long insertPartialMatterCluster(ItemStack cluster, long clusterCount, MatterClusterEntry entry,
        long availableSpace, long storageLimit, InsertionState state) {
        int itemsToConsume = mVoidOverflow ? entry.itemCount : (int) Math.min(entry.itemCount, availableSpace);
        if (itemsToConsume <= 0) return clusterCount;
        int remainderCount = entry.totalItemCount - itemsToConsume;
        boolean needsOutput = remainderCount > 0;
        if (needsOutput && !state.canReclaimOutput(entry.item, storageLimit)) return clusterCount;
        int itemsToStore = (int) Math.min(availableSpace, itemsToConsume);
        if (itemsToStore > 0) state.storeItems(entry.item, itemsToStore);
        if (needsOutput) {
            state.reclaimOutput();
            ItemStack remainder = cluster.copy();
            remainder.stackSize = 1;
            removeMatterClusterItems(remainder, entry.item, itemsToConsume, remainderCount);
            state.setOutput(remainder);
        }
        if (!state.simulated) {
            markDirty();
        }
        return clusterCount - 1;
    }

    private @Nullable ItemStack getMatterClusterTargetItem() {
        return liveInsertionState.getTargetItemType();
    }

    @Optional.Method(modid = Mods.ModIDs.AVARITIA)
    private static @Nullable MatterClusterEntry getMatterClusterEntry(ItemStack cluster,
        @Nullable ItemStack targetItem) {
        Map<ItemStackWrapper, Integer> contents = ItemMatterCluster.getClusterData(cluster);
        if (contents.isEmpty()) return null;

        Map.Entry<ItemStackWrapper, Integer> selected = null;
        long totalItemCount = 0;
        for (Map.Entry<ItemStackWrapper, Integer> content : contents.entrySet()) {
            ItemStack item = content.getKey().stack;
            int itemCount = content.getValue();
            if (item == null || item.getItem() == null || itemCount <= 0) return null;

            totalItemCount += itemCount;
            if (totalItemCount > Integer.MAX_VALUE) return null;

            if (shouldSelectMatterClusterEntry(content, selected, targetItem)) selected = content;
        }

        if (selected == null || ItemMatterCluster.getClusterSize(cluster) != totalItemCount) return null;
        return new MatterClusterEntry(
            selected.getKey().stack,
            selected.getValue(),
            (int) totalItemCount,
            contents.size());
    }

    private static boolean shouldSelectMatterClusterEntry(Map.Entry<ItemStackWrapper, Integer> candidate,
        @Nullable Map.Entry<ItemStackWrapper, Integer> selected, @Nullable ItemStack targetItem) {
        if (targetItem != null) return sameItemType(targetItem, candidate.getKey().stack);
        return selected == null || candidate.getValue() > selected.getValue();
    }

    @Optional.Method(modid = Mods.ModIDs.AVARITIA)
    private static void removeMatterClusterItems(ItemStack cluster, ItemStack item, int amount, int remainderCount) {
        Map<ItemStackWrapper, Integer> contents = ItemMatterCluster.getClusterData(cluster);
        for (Iterator<Map.Entry<ItemStackWrapper, Integer>> iterator = contents.entrySet()
            .iterator(); iterator.hasNext();) {
            Map.Entry<ItemStackWrapper, Integer> content = iterator.next();
            if (!sameItemType(content.getKey().stack, item)) continue;

            int remaining = content.getValue() - amount;
            if (remaining > 0) content.setValue(remaining);
            else iterator.remove();
            break;
        }
        ItemMatterCluster.setClusterData(cluster, contents, remainderCount);
    }

    private void notifyInventoryChanges() {
        collectInventoryChanges(false);
    }

    // AE suppresses nested notifications during a transfer. Keep earlier slot changes for the next tick
    private void collectInventoryChanges(boolean deferUntilTick) {
        if (deferInventoryChanges || !meInventoryHandler.hasListeners()) return;
        captureInventoryChanges(deferUntilTick);
    }

    private void captureInventoryChanges(boolean deferUntilTick) {
        ItemStack previousStored = lastStoredItem;
        int previousCount = lastStoredCount;
        ItemStack previousExtra = lastExtraItem;
        ItemStack previousInput = lastInputItem;
        updateInventorySnapshot();
        if (previousStored == lastStoredItem && previousCount == lastStoredCount
            && previousExtra == lastExtraItem
            && previousInput == lastInputItem) return;

        ItemList changes = new ItemList();
        if (previousStored == lastStoredItem) {
            addDelta(changes, lastStoredItem, (long) lastStoredCount - previousCount);
        } else {
            addDelta(changes, previousStored, -(long) previousCount);
            addDelta(changes, lastStoredItem, lastStoredCount);
        }
        addSlotChange(changes, previousExtra, lastExtraItem);
        addSlotChange(changes, previousInput, lastInputItem);
        if (deferUntilTick) meInventoryHandler.queueChanges(changes);
        else meInventoryHandler.notifyListeners(changes);
    }

    private void updateInventorySnapshot() {
        lastStoredCount = getItemCount();
        ItemStack stored = lastStoredCount > 0 ? getItemStack() : null;
        if (stored == null) lastStoredItem = null;
        else if (!sameItemType(stored, lastStoredItem)) lastStoredItem = GTUtility.copyAmount(1, stored);
        lastExtraItem = snapshotSlot(lastExtraItem, mInventory[1]);
        lastInputItem = snapshotSlot(lastInputItem, mInventory[0]);
    }

    private static ItemStack snapshotSlot(ItemStack previous, ItemStack current) {
        if (current == null) return null;
        return sameItemType(previous, current) && previous.stackSize == current.stackSize ? previous : current.copy();
    }

    private static void addSlotChange(ItemList changes, ItemStack previous, ItemStack current) {
        if (previous == current) return;
        if (previous != null) addDelta(changes, previous, -(long) previous.stackSize);
        if (current != null) addDelta(changes, current, current.stackSize);
    }

    private static void addDelta(ItemList changes, ItemStack item, long amount) {
        if (item != null && amount != 0) changes.add(
            AEItemStack.create(item)
                .setStackSize(amount));
    }

    // Storage compares metadata exactly, including the recipe wildcard value
    private static boolean sameItemType(@Nullable ItemStack left, @Nullable ItemStack right) {
        return left != null && right != null
            && left.getItem() == right.getItem()
            && ItemUtil.getStackMeta(left) == ItemUtil.getStackMeta(right)
            && Objects.equals(left.getTagCompound(), right.getTagCompound());
    }

    private static boolean matchesAERequest(IAEItemStack request, @Nullable ItemStack stored) {
        if (stored == null || request.getItem() != stored.getItem()
            || request.getItemDamage() != ItemUtil.getStackMeta(stored)) return false;
        NBTTagCompound tag = stored.getTagCompound();
        // AE represents an empty compound as no tag
        return request.getTagCompound() == null ? tag == null || tag.hasNoTags()
            : request.getTagCompound()
                .equals(tag);
    }

    private static long saturatedMultiply(long left, int right) {
        return left > Long.MAX_VALUE / right ? Long.MAX_VALUE : left * right;
    }

    @Override
    public IAEItemStack extractItems(final IAEItemStack request, final Actionable mode, final BaseActionSource src) {
        if (request == null || request.getStackSize() <= 0 || getBaseMetaTileEntity() == null) return null;
        int stored = matchesAERequest(request, getItemStack()) ? getItemCount() : 0;
        int output = matchesAERequest(request, mInventory[1]) ? mInventory[1].stackSize : 0;
        int input = matchesAERequest(request, mInventory[0]) ? mInventory[0].stackSize : 0;
        long extracted = Math.min(request.getStackSize(), (long) stored + output + input);
        if (extracted <= 0) return null;
        if (mode == Actionable.MODULATE) {
            collectInventoryChanges(true);
            int fromStorage = (int) Math.min(stored, extracted);
            setItemCount(getItemCount() - fromStorage);
            int fromOutput = (int) Math.min(output, extracted - fromStorage);
            if (fromOutput > 0) {
                mInventory[1].stackSize -= fromOutput;
                if (mInventory[1].stackSize <= 0) mInventory[1] = null;
            }
            int fromInput = (int) (extracted - fromStorage - fromOutput);
            if (fromInput > 0) {
                mInventory[0].stackSize -= fromInput;
                if (mInventory[0].stackSize <= 0) mInventory[0] = null;
            }
            if (getItemCount() <= 0) setItemStack(null);
            markDirty();
            notifyInventoryChanges();
        }
        return request.copy()
            .setStackSize(extracted);
    }

    @Override
    public StorageChannel getChannel() {
        return meInventoryHandler.getChannel();
    }

    @Override
    public final void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        setVoidOverflow(!mVoidOverflow);
        GTUtility.sendChatTrans(
            aPlayer,
            mVoidOverflow ? "GT5U.machines.digitalchest.voidoverflow.enabled"
                : "GT5U.machines.digitalchest.voidoverflow.disabled");
    }

    @Override
    public boolean onSolderingToolRightClick(ForgeDirection side, ForgeDirection wrenchingSide, EntityPlayer aPlayer,
        float aX, float aY, float aZ, ItemStack aTool) {
        setInputFilterDisabled(!isInputFilterDisabled());
        GTUtility.sendChatTrans(
            aPlayer,
            inputFilterDisabled ? "GT5U.machines.digitalchest.inputfilter.disabled"
                : "GT5U.machines.digitalchest.inputfilter.enabled");
        return true;
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTimer) {
        if (!aBaseMetaTileEntity.isServerSide()) return;
        meInventoryHandler.flushPendingChanges();
        if (mVoidFull) {
            if (getItemCount() != 0 || getItemStack() != null
                || mInventory[0] != null
                || mInventory[1] != null
                || mInventory[2] != null) {
                setItemCount(0);
                setItemStack(null);
                Arrays.fill(mInventory, null);
                markDirty();
            }
            // A slot may already have been emptied since the last ME update
            if (lastStoredCount != 0 || lastExtraItem != null || lastInputItem != null) notifyInventoryChanges();
            updateRenderData(aTimer);
            return;
        }
        if (getItemCount() <= 0) {
            setItemStack(null);
            setItemCount(0);
        }
        // Publish routing changes only after both source and destination have been updated
        deferInventoryChanges = true;
        try {
            insertInputItems();
            ItemStack stored = getItemStack();
            if (mOutputToSlot && getItemCount() > 0
                && stored != null
                && (mInventory[1] == null || sameItemType(stored, mInventory[1]))) {
                int outputCount = mInventory[1] == null ? 0 : mInventory[1].stackSize;
                int toOutput = Math.min(
                    getItemCount(),
                    Math.max(0, Math.min(stored.getMaxStackSize(), getInventoryStackLimit()) - outputCount));
                if (toOutput > 0 && !isOutputReserved()) {
                    if (mInventory[1] == null) mInventory[1] = GTUtility.copyAmount(toOutput, stored);
                    else mInventory[1].stackSize += toOutput;
                    setItemCount(getItemCount() - toOutput);
                    markDirty();
                }
            }
            mInventory[2] = null;
            pushOutputItems(aBaseMetaTileEntity, aTimer);
        } finally {
            deferInventoryChanges = false;
            if (meInventoryHandler.hasPendingChanges()) {
                collectInventoryChanges(true);
                meInventoryHandler.flushPendingChanges();
            } else notifyInventoryChanges();
        }
        updateRenderData(aTimer);
    }

    private void pushOutputItems(IGregTechTileEntity baseMetaTileEntity, long timer) {
        if (!autoOutputItems || timer % 20 != 0 || isExternalAccessBlocked()) return;
        boolean hasOutput = mInventory[1] != null;
        if (!hasOutput && (getItemCount() <= 0 || isOutputReserved())) return;

        int remaining = autoOutputLimit(mTier);
        GTItemTransfer transfer = new GTItemTransfer();
        transfer.outOfMachine(this, baseMetaTileEntity.getFrontFacing());
        transfer.setStacksToTransfer(1);
        if (hasOutput) {
            transfer.setSourceSlots(1);
            transfer.setMaxItemsPerTransfer(remaining);
            transfer.setMaxTotalTransferred(remaining);
            remaining -= transfer.transfer();
            if (remaining <= 0 || getItemCount() <= 0) return;
            if (mInventory[1] == null ? isOutputReserved() : sameItemType(mInventory[1], getItemStack())) return;
        }
        transfer.setSourceSlots(0);
        transfer.setMaxItemsPerTransfer(remaining);
        transfer.setMaxTotalTransferred(remaining);
        transfer.transfer();
    }

    private static int autoOutputLimit(int tier) {
        return 64 << Math.max(0, tier - 1);
    }

    private boolean isOutputReserved() {
        ItemStack pending = mInventory[0];
        if (pending == null) return false;
        if (!isMatterCluster(pending)) return passThroughOtherItems && !sameItemType(pending, getTargetItemType());
        ItemStack target = getMatterClusterTargetItem();
        if (getMatterClusterEntry(pending, target) == null) return passThroughOtherItems && target != null;
        return mVoidOverflow || getTrueItemCount() < getItemCapacity();
    }

    private void updateRenderData(long aTimer) {
        ItemStack stack = getRenderItem();
        int count = getRenderItemCount(stack);
        boolean itemChanged = !GTUtility.areStacksEqualOrNull(stack, lastRenderItem);
        boolean countChanged = count != lastRenderCount;
        if (!itemChanged && !countChanged) return;
        if (!itemChanged && lastRenderPacketTick != Long.MIN_VALUE
            && aTimer - lastRenderPacketTick < RENDER_UPDATE_INTERVAL) return;

        lastRenderItem = stack == null ? null : stack.copy();
        lastRenderCount = count;
        lastRenderPacketTick = aTimer;
        sendRenderDataToClient(this);
    }

    private void insertInputItems() {
        if (mInventory[0] == null) return;

        if (isMatterCluster(mInventory[0])) {
            mInventory[0].stackSize = (int) insertMatterClusters(
                mInventory[0],
                mInventory[0].stackSize,
                liveInsertionState,
                false);
            if (mInventory[0].stackSize <= 0) mInventory[0] = null;
            return;
        }

        int previous = mInventory[0].stackSize;
        mInventory[0].stackSize = (int) insertOrdinaryItems(mInventory[0], previous, liveInsertionState, false);
        if (previous != mInventory[0].stackSize) markDirty();
        if (mInventory[0].stackSize <= 0) mInventory[0] = null;
    }

    private long insertExternalItems(ItemStack item, long amount, InsertionState state, boolean forced) {
        if (item == null || item.getItem() == null || amount <= 0) return amount;
        long remaining = isMatterCluster(item) ? insertMatterClusters(item, amount, state, forced)
            : insertOrdinaryItems(item, amount, state, forced);
        if (remaining > 0 && !forced && inputFilterDisabled) {
            remaining = bufferInputItems(item, remaining, state);
        }
        if (!state.simulated) notifyInventoryChanges();
        return remaining;
    }

    private long bufferInputItems(ItemStack item, long amount, InsertionState state) {
        ItemStack input = state.getInput();
        if (input != null && !sameItemType(input, item)) return amount;
        int existing = input == null ? 0 : input.stackSize;
        int accepted = (int) Math
            .min(amount, Math.max(0, Math.min(item.getMaxStackSize(), getInventoryStackLimit()) - existing));
        if (accepted > 0) {
            if (input == null) state.setInput(GTUtility.copyAmount(accepted, item));
            else input.stackSize += accepted;
            if (!state.simulated) {
                markDirty();
            }
        }
        return amount - accepted;
    }

    private long insertOrdinaryItems(ItemStack item, long amount, InsertionState state, boolean forced) {
        if (item == null || item.getItem() == null || amount <= 0) return amount;
        ItemStack target = forced ? (state.getStoredCount() > 0 ? state.getStoredItem() : null)
            : state.getTargetItemType();
        if ((target != null && !sameItemType(target, item))
            || (state.getStoredCount() > 0 && !sameItemType(state.getStoredItem(), item))) {
            return !forced && passThroughOtherItems ? passOrdinaryItemsThrough(item, amount, state) : amount;
        }
        long space = Math.max(0L, (forced ? Integer.MAX_VALUE : getItemCapacity()) - (long) state.getStoredCount());
        int stored = (int) Math.min(space, amount);
        if (stored > 0) {
            state.storeItems(item, stored);
            if (!state.simulated) {
                markDirty();
            }
        }
        return !forced && mVoidOverflow ? 0 : amount - stored;
    }

    private long passOrdinaryItemsThrough(ItemStack item, long amount, InsertionState state) {
        ItemStack output = state.getOutput();
        ItemStack target = state.getTargetItemType();
        boolean reclaim = output != null && sameItemType(output, target);
        if (reclaim) {
            if (!state.canReclaimOutput(target, getItemCapacity())) return amount;
        } else if (output != null && !sameItemType(output, item)) return amount;
        int existing = output == null || reclaim ? 0 : output.stackSize;
        int accepted = (int) Math
            .min(amount, Math.max(0, Math.min(item.getMaxStackSize(), getInventoryStackLimit()) - existing));
        if (accepted > 0) {
            if (reclaim) state.reclaimOutput();
            if (state.getOutput() == null) state.setOutput(GTUtility.copyAmount(accepted, item));
            else state.getOutput().stackSize += accepted;
            if (!state.simulated) {
                markDirty();
            }
        }
        return amount - accepted;
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        ItemStack dataStick = aPlayer.inventory.getCurrentItem();
        if (Tool_DataStick.isStackEqual(dataStick, false, true)) {
            if (aBaseMetaTileEntity.isServerSide()) {
                boolean pasted = pasteCopiedData(aPlayer, dataStick.stackTagCompound);
                aPlayer.addChatMessage(
                    new ChatComponentTranslation(
                        pasted ? "GT5U.gui.text.data_stick.loaded" : "GT5U.gui.text.data_stick.invalid"));
            }
            return true;
        }
        openGui(aPlayer);
        return true;
    }

    @Override
    public void onLeftclick(IGregTechTileEntity baseMetaTileEntity, EntityPlayer player) {
        if (!baseMetaTileEntity.isServerSide()) return;
        ItemStack dataStick = player.inventory.getCurrentItem();
        if (!Tool_DataStick.isStackEqual(dataStick, false, true)) {
            super.onLeftclick(baseMetaTileEntity, player);
            return;
        }
        DataStickDisplay.write(dataStick, getCopiedData(player), "digital_chest");
        player.addChatMessage(new ChatComponentTranslation("GT5U.gui.text.data_stick.saved"));
    }

    @Override
    public NBTTagCompound getCopiedData(EntityPlayer player) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("type", getCopiedDataIdentifier(player));
        data.setBoolean("blockExternalAccess", blockExternalAccess);
        return data;
    }

    @Override
    public boolean pasteCopiedData(EntityPlayer player, @Nullable NBTTagCompound nbt) {
        if (nbt == null || !getCopiedDataIdentifier(player).equals(nbt.getString("type"))
            || !nbt.hasKey("blockExternalAccess", Constants.NBT.TAG_BYTE)) return false;
        setBlockExternalAccess(nbt.getBoolean("blockExternalAccess"));
        return true;
    }

    @Override
    public String getCopiedDataIdentifier(EntityPlayer player) {
        return "digitalChestAccess";
    }

    public void setBlockExternalAccess(boolean value) {
        blockExternalAccess = value;
        markDirty();
    }

    public boolean isBlockExternalAccess() {
        return blockExternalAccess;
    }

    public boolean isPassThroughEnabled() {
        return passThroughOtherItems;
    }

    public void setPassThroughEnabled(boolean enabled) {
        passThroughOtherItems = enabled;
        markDirty();
    }

    public boolean isInputFilterDisabled() {
        return inputFilterDisabled;
    }

    public void setInputFilterDisabled(boolean disabled) {
        inputFilterDisabled = disabled;
        markDirty();
    }

    public boolean isAllowInputFromOutputSide() {
        return mAllowInputFromOutputSide;
    }

    public void setAllowInputFromOutputSide(boolean allowInputFromOutputSide) {
        mAllowInputFromOutputSide = allowInputFromOutputSide;
        markDirty();
    }

    public boolean isOutputToSlot() {
        return mOutputToSlot;
    }

    public void setOutputToSlot(boolean outputToSlot) {
        mOutputToSlot = outputToSlot;
        markDirty();
    }

    private boolean isItemInputSide(ForgeDirection side) {
        return mAllowInputFromOutputSide || side != getBaseMetaTileEntity().getFrontFacing();
    }

    public boolean isAutoOutputEnabled() {
        return autoOutputItems;
    }

    public void setAutoOutputEnabled(boolean enabled) {
        autoOutputItems = enabled;
        markDirty();
    }

    public boolean isVoidOverflow() {
        return mVoidOverflow;
    }

    public void setVoidOverflow(boolean enabled) {
        mVoidOverflow = enabled;
        if (enabled) mVoidFull = false;
        markDirty();
    }

    public boolean isVoidFull() {
        return mVoidFull;
    }

    public void setVoidFull(boolean enabled) {
        mVoidFull = enabled;
        if (enabled) {
            mVoidOverflow = false;
            lockedItem = null;
            lockNextItem = false;
        }
        markDirty();
    }

    @Override
    public @Nullable ItemStack getLockedItem() {
        return lockedItem;
    }

    @Override
    public void setLockedItem(@Nullable ItemStack item) {
        if (mVoidFull && !ItemUtil.isStackEmpty(item)) return;
        ItemStack storedType = getStoredItemType();
        if (!ItemUtil.isStackEmpty(item)
            && (isMatterCluster(item) || (storedType != null && !sameItemType(storedType, item)))) return;
        lockedItem = ItemUtil.isStackEmpty(item) ? null : GTUtility.copyAmount(1, item);
        lockNextItem = false;
        markDirty();
    }

    public @Nullable ItemStack getStoredItemType() {
        if (getItemCount() > 0) return getItemStack();
        ItemStack output = mInventory[1];
        if (output != null && !isMatterCluster(output) && (lockedItem == null || sameItemType(lockedItem, output)))
            return output;
        return null;
    }

    private @Nullable ItemStack getTargetItemType() {
        return lockedItem != null ? lockedItem : getStoredItemType();
    }

    @Override
    public void clearLock() {
        setLockedItem(null);
    }

    @Override
    public boolean isLocked() {
        return lockNextItem || lockedItem != null;
    }

    public void setItemLockEnabled(boolean enabled) {
        if (enabled == isLocked() || (enabled && mVoidFull)) return;
        if (!enabled) {
            clearLock();
            return;
        }
        ItemStack stored = getStoredItemType();
        if (stored != null) {
            setLockedItem(stored);
        } else {
            lockNextItem = true;
            markDirty();
        }
    }

    private boolean isExternalAccessBlocked() {
        return blockExternalAccess && meInventoryHandler.hasActiveMEConnection();
    }

    @Override
    public boolean isFacingValid(ForgeDirection facing) {
        return true;
    }

    @Override
    public boolean isValidSlot(int aIndex) {
        return aIndex != 2;
    }

    @Override
    public int getProgresstime() {
        return getItemCount() + (mInventory[0] == null ? 0 : mInventory[0].stackSize)
            + (mInventory[1] == null ? 0 : mInventory[1].stackSize);
    }

    @Override
    public int maxProgresstime() {
        return getMaxItemCount();
    }

    @Override
    public boolean isGivingInformation() {
        return true;
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {

        info.add(
            new ChatComponentTranslation(chestNameKey())
                .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.BLUE)));
        info.add(new ChatComponentTranslation("GT5U.infodata.digital_chest.stored_items"));
        final ItemStack stored = getStoredItemType();
        info.add(
            stored == null ? new ChatComponentTranslation("GT5U.infodata.digital_chest.stored_items.empty")
                : new ChatComponentItemName(stored).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GOLD)));
        info.add(
            new ChatComponentNumber(getTrueItemCount()).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))
                .appendText(" ")
                .appendSibling(
                    new ChatComponentNumber(getMaxItemCount())
                        .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
    }

    @Override
    public ItemStack[] getStoredItemData() {
        ItemStack[] contents = mInventory.clone();
        ItemStack stored = getItemStack();
        int count = getItemCount();
        contents[2] = null;
        if (stored != null && count > 0) {
            contents[2] = stored.copy();
            contents[2].stackSize = Math.min(stored.getMaxStackSize(), count);
        }
        return contents;
    }

    protected abstract String chestNameKey();

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        aNBT.setInteger("mItemCount", getItemCount());
        if (getItemStack() != null) aNBT.setTag("mItemStack", getItemStack().writeToNBT(new NBTTagCompound()));
        aNBT.setBoolean("mVoidOverflow", mVoidOverflow);
        aNBT.setBoolean("mVoidFull", mVoidFull);
        aNBT.setBoolean("mDisableFilter", inputFilterDisabled);
        aNBT.setBoolean("passThroughOtherItems", passThroughOtherItems);
        aNBT.setBoolean("mOutputToSlot", mOutputToSlot);
        aNBT.setBoolean("mAllowInputFromOutputSide", mAllowInputFromOutputSide);
        aNBT.setBoolean("autoOutputItems", autoOutputItems);
        aNBT.setBoolean("blockExternalAccess", blockExternalAccess);
        if (lockedItem != null) aNBT.setTag("lockedItem", lockedItem.writeToNBT(new NBTTagCompound()));
        if (lockNextItem) aNBT.setBoolean("lockNextItem", true);
    }

    @Override
    public void setItemNBT(NBTTagCompound aNBT) {
        super.setItemNBT(aNBT);
        if (mVoidFull) aNBT.setBoolean("mVoidFull", true);
        if (inputFilterDisabled) aNBT.setBoolean("mDisableFilter", true);
        if (passThroughOtherItems) aNBT.setBoolean("passThroughOtherItems", true);
        if (!mOutputToSlot) aNBT.setBoolean("mOutputToSlot", false);
        if (!mAllowInputFromOutputSide) aNBT.setBoolean("mAllowInputFromOutputSide", false);
        if (autoOutputItems) aNBT.setBoolean("autoOutputItems", true);
        if (blockExternalAccess) aNBT.setBoolean("blockExternalAccess", true);
        if (lockedItem != null) aNBT.setTag("lockedItem", lockedItem.writeToNBT(new NBTTagCompound()));
        if (lockNextItem) aNBT.setBoolean("lockNextItem", true);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        if (aNBT.hasKey("mItemCount")) setItemCount(aNBT.getInteger("mItemCount"));
        if (aNBT.hasKey("mItemStack"))
            setItemStack(ItemStack.loadItemStackFromNBT((NBTTagCompound) aNBT.getTag("mItemStack")));
        mVoidOverflow = aNBT.getBoolean("mVoidOverflow");
        mVoidFull = aNBT.getBoolean("mVoidFull");
        inputFilterDisabled = aNBT.getBoolean("mDisableFilter");
        passThroughOtherItems = aNBT.getBoolean("passThroughOtherItems");
        mOutputToSlot = !aNBT.hasKey("mOutputToSlot") || aNBT.getBoolean("mOutputToSlot");
        mAllowInputFromOutputSide = !aNBT.hasKey("mAllowInputFromOutputSide")
            || aNBT.getBoolean("mAllowInputFromOutputSide");
        autoOutputItems = aNBT.getBoolean("autoOutputItems");
        blockExternalAccess = aNBT.getBoolean("blockExternalAccess");
        lockedItem = aNBT.hasKey("lockedItem", Constants.NBT.TAG_COMPOUND)
            ? GTUtility.copyAmount(1, ItemStack.loadItemStackFromNBT(aNBT.getCompoundTag("lockedItem")))
            : null;
        lockNextItem = !mVoidFull && lockedItem == null && aNBT.getBoolean("lockNextItem");
        if (mVoidFull) {
            mVoidOverflow = false;
            lockedItem = null;
        }
        deferInventoryChanges = false;
        meInventoryHandler.clearPendingChanges();
        if (meInventoryHandler.hasListeners()) updateInventorySnapshot();
    }

    @Override
    public boolean allowPullStack(IGregTechTileEntity aBaseMetaTileEntity, int aIndex, ForgeDirection side,
        ItemStack aStack) {
        if (isExternalAccessBlocked()) return false;
        return aIndex == 1;
    }

    @Override
    public boolean allowPutStack(IGregTechTileEntity aBaseMetaTileEntity, int aIndex, ForgeDirection side,
        ItemStack aStack) {
        if (isExternalAccessBlocked()) return false;
        if (aIndex != 0 || !isItemInputSide(side)) return false;
        if (isMatterCluster(aStack)) return mInventory[0] == null && (mVoidFull || inputFilterDisabled
            || passThroughOtherItems
            || getMatterClusterEntry(aStack, getMatterClusterTargetItem()) != null);
        if ((mInventory[0] != null && !sameItemType(mInventory[0], aStack))) return false;
        ItemStack target = getTargetItemType();
        return mVoidFull || inputFilterDisabled
            || passThroughOtherItems
            || target == null
            || sameItemType(target, aStack);
    }

    @Override
    protected ItemSink getItemSink(ForgeDirection side) {
        return new ItemIOImpl(side);
    }

    @Override
    protected ItemSource getItemSource(ForgeDirection side) {
        return new ItemIOImpl(side);
    }

    @Override
    protected ItemIO getItemIO(ForgeDirection side) {
        return new ItemIOImpl(side);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        if (side == aFacing)
            return new ITexture[] { MACHINE_CASINGS[mTier][colorIndex + 1], TextureFactory.of(OVERLAY_PIPE) };
        ForgeDirection displaySide = aFacing == ForgeDirection.UP ? ForgeDirection.NORTH : ForgeDirection.UP;
        if (side != displaySide) return new ITexture[] { MACHINE_CASINGS[mTier][colorIndex + 1] };
        return new ITexture[] { MACHINE_CASINGS[mTier][colorIndex + 1], TextureFactory.of(OVERLAY_SCHEST),
            TextureFactory.builder()
                .addIcon(OVERLAY_SCHEST_GLOW)
                .glow()
                .build() };
    }

    @Override
    public void getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        super.getWailaBody(itemStack, currenttip, accessor, config);
        final NBTTagCompound tag = accessor.getNBTData();
        if (tag.hasKey("itemType", Constants.NBT.TAG_COMPOUND)) {
            currenttip.add(
                StatCollector.translateToLocalFormatted(
                    "GT5U.waila.digital_chest.count",
                    formatNumber(tag.getLong("itemCount"))));
            currenttip.add(
                StatCollector.translateToLocalFormatted(
                    "GT5U.waila.digital_chest.type",
                    ItemStack.loadItemStackFromNBT(tag.getCompoundTag("itemType"))
                        .getDisplayName()));
        } else {
            currenttip.add(StatCollector.translateToLocal("GT5U.waila.digital_chest.empty"));
        }
    }

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, tile, tag, world, x, y, z);
        ItemStack is = getStoredItemType();
        if (GTUtility.isStackInvalid(is)) return;
        tag.setLong("itemCount", getTrueItemCount());
        tag.setTag("itemType", is.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager syncManager, UISettings uiSettings) {
        return new MTEDigitalChestBaseGui(this).build(data, syncManager, uiSettings);
    }

    class ItemIOImpl extends SimpleItemIO {

        private static final int[] SLOTS = { 0, 1 };
        private final ForgeDirection side;

        ItemIOImpl(ForgeDirection side) {
            this.side = side;
        }

        @Override
        protected @NotNull InventoryIterator iterator(int[] allowedSlots) {
            return new MTEDigitalChestBaseInventoryIterator(ItemIOImpl.SLOTS, allowedSlots, false);
        }

        @Override
        public @NotNull InventoryIterator simulatedSinkIterator() {
            return new MTEDigitalChestBaseInventoryIterator(ItemIOImpl.SLOTS, allowedSinkSlots, true);
        }

        @Override
        public OptionalInt simulateStore(ImmutableItemStack stack) {
            if (stack == null || stack.isEmpty()) return ZERO;
            // Borrowed input tags stay within this synchronous call
            return OptionalInt.of(
                store(stack, new MTEDigitalChestBaseInventoryIterator(ItemIOImpl.SLOTS, allowedSinkSlots, true, true)));
        }

        private class MTEDigitalChestBaseInventoryIterator extends AbstractInventoryIterator {

            private final boolean simulated;
            private final InsertionState insertionState;

            public MTEDigitalChestBaseInventoryIterator(int[] slots, int[] allowedSlots, boolean simulated) {
                this(slots, allowedSlots, simulated, false);
            }

            private MTEDigitalChestBaseInventoryIterator(int[] slots, int[] allowedSlots, boolean simulated,
                boolean borrowInputTag) {
                super(slots, allowedSlots);
                this.simulated = simulated;
                insertionState = simulated ? new InsertionState(true, borrowInputTag) : liveInsertionState;
            }

            @Override
            protected ItemStack getStackInSlot(int slot) {
                switch (slot) {
                    case 0 -> {
                        return GTUtility
                            .copyAmountUnsafe(insertionState.getStoredCount(), insertionState.getStoredItem());
                    }
                    case 1 -> {
                        return GTUtility.copy(insertionState.getOutput());
                    }
                    default -> {
                        return null;
                    }
                }
            }

            @Override
            public ItemStack extract(int amount, boolean forced) {
                if (!forced && isExternalAccessBlocked()) return null;
                if (amount <= 0) return null;
                switch (getCurrentSlot()) {
                    case 0 -> {
                        int toExtract = Math.min(amount, getItemCount());

                        if (toExtract <= 0) return null;

                        ItemStack extracted = GTUtility.copyAmountUnsafe(toExtract, getItemStack());

                        if (!simulated) {
                            setItemCount(getItemCount() - toExtract);

                            if (getItemCount() <= 0) {
                                setItemStack(null);
                            }

                            notifyInventoryChanges();
                            MTEDigitalChestBase.this.markDirty();
                        }

                        return extracted;
                    }
                    case 1 -> {
                        ItemStack inSlot = mInventory[1];

                        if (inSlot == null) return null;

                        int toExtract = Math.min(amount, inSlot.stackSize);

                        ItemStack extracted;
                        if (!simulated) {
                            extracted = decrStackSize(1, toExtract);
                            notifyInventoryChanges();
                            MTEDigitalChestBase.this.markDirty();
                        } else {
                            extracted = GTUtility.copyOrNull(getStackInSlot(1));

                            if (extracted != null && extracted.stackSize > toExtract) {
                                extracted.stackSize = toExtract;
                            }
                        }

                        return extracted;
                    }
                    default -> {
                        return null;
                    }
                }
            }

            @Override
            public int insert(ImmutableItemStack stack, boolean forced) {
                if (!forced && (!isItemInputSide(side) || isExternalAccessBlocked())) return stack.getStackSize();
                if (stack.getStackSize() <= 0) return stack.getStackSize();
                ItemStack item = stack.toStackFast();
                if (ItemUtil.getStackMeta(item) != stack.getItemMeta()) {
                    item = GTUtility.copyMetaData(stack.getItemMeta(), item);
                }
                if (getCurrentSlot() == 0) {
                    int remaining = (int) insertExternalItems(item, stack.getStackSize(), insertionState, forced);
                    return mVoidFull && !forced ? 0 : remaining;
                }
                if (getCurrentSlot() != 1) return stack.getStackSize();
                ItemStack target = insertionState.getTargetItemType();
                if (!forced && target != null && !sameItemType(item, target)) return stack.getStackSize();
                ItemStack output = insertionState.getOutput();
                if (output != null && !sameItemType(item, output)) return stack.getStackSize();
                int existing = output == null ? 0 : output.stackSize;
                int inserted = Math.min(stack.getStackSize(), Math.max(0, getStackSizeLimit(1, item) - existing));
                if (inserted > 0) {
                    if (output == null) insertionState.setOutput(GTUtility.copyAmount(inserted, item));
                    else output.stackSize += inserted;
                    if (!simulated) {
                        if (!forced && lockNextItem) setLockedItem(item);
                        MTEDigitalChestBase.this.markDirty();
                        notifyInventoryChanges();
                    }
                }
                return stack.getStackSize() - inserted;
            }

        }
    }

    @Override
    protected boolean useMui2() {
        return true;
    }
}
