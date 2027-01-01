package gregtech.common.tileentities.machines.outputme.base;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumberCompact;
import static gregtech.common.covers.modes.FilterType.BLACKLIST;
import static gregtech.common.covers.modes.FilterType.WHITELIST;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Function;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.gtnhlib.item.ItemStackNBT;

import appeng.api.AEApi;
import appeng.api.config.AccessRestriction;
import appeng.api.config.Actionable;
import appeng.api.config.IncludeExclude;
import appeng.api.networking.GridFlags;
import appeng.api.networking.energy.IEnergySource;
import appeng.api.networking.events.MENetworkCellArrayUpdate;
import appeng.api.networking.security.BaseActionSource;
import appeng.api.networking.storage.IBaseMonitor;
import appeng.api.networking.storage.IStorageGrid;
import appeng.api.storage.ICellInventory;
import appeng.api.storage.ICellWorkbenchItem;
import appeng.api.storage.IMEInventory;
import appeng.api.storage.IMEInventoryHandler;
import appeng.api.storage.IMEMonitorHandlerReceiver;
import appeng.api.storage.ISaveProvider;
import appeng.api.storage.MEMonitorHandler;
import appeng.api.storage.StorageChannel;
import appeng.api.storage.data.IAEStack;
import appeng.api.storage.data.IAEStackType;
import appeng.api.util.AEColor;
import appeng.items.AEBaseCell;
import appeng.items.contents.CellConfig;
import appeng.items.storage.ItemVoidStorageCell;
import appeng.me.GridAccessException;
import appeng.me.helpers.AENetworkProxy;
import appeng.me.helpers.IGridProxyable;
import appeng.me.storage.CellInventory;
import appeng.me.storage.CellInventoryHandler;
import appeng.me.storage.MEInventoryHandler;
import appeng.me.storage.VoidCellInventory;
import appeng.util.IterationCounter;
import appeng.util.Platform;
import appeng.util.prioitylist.OreFilteredList;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Dyes;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.objects.XSTR;
import gregtech.api.util.GTUtility;
import gregtech.common.tileentities.machines.outputme.util.AECacheCounter;
import io.netty.buffer.ByteBuf;
import mcp.mobius.waila.api.IWailaDataAccessor;

public abstract class MTEHatchOutputMEBase<T extends IAEStack<T>> {

    public interface Environment<T extends IAEStack<T>> {

        @Nullable
        IGregTechTileEntity getBaseMetaTileEntity();

        IGridProxyable getIGridProxyable();

        StorageChannel getChannel();

        ItemStack getCellStack();

        ISaveProvider getISaveProvider();

        BaseActionSource getActionSource();

        EntityPlayer getLastClickedPlayer();

        IMEInventory<T> getNetworkInvtory() throws GridAccessException;

        NBTTagCompound saveStackToNBT(T stack);

        T loadStackFromNBT(NBTTagCompound tag);

        byte getColor();

        String getCopiedDataIdentifier(EntityPlayer player);

        ItemStack getVisual();

        void dispatchMarkDirty();

        /**
         * Called when what this output can accept changed - free space grew, or the storage cell was swapped or
         * repartitioned - so a recipe blocked on output-full can be re-checked.
         */
        void notifyOutputSpaceChanged();

        MTEHatchOutputMEBase<T> getProvider();

        String getEnableKey();

        String getDisableKey();

        @NotNull
        String getTypePrefix();

        @NotNull
        String getUnitSuffix();

        /** An amount of this hatch's stack type, with its unit. */
        @NotNull
        IChatComponent getAmountComponent(long amount);

        @Nullable
        String getLocalizedName(NBTTagCompound nbt);

        long getDefaultCapacity();
    }

    private final Environment<T> env;
    protected AENetworkProxy proxy;
    protected final AECacheCounter<T> cache = new AECacheCounter<>();
    protected long baseCapacity;
    protected long cacheCapacity;

    public MTEHatchOutputMEBase(Environment<T> env) {
        this.env = env;
        this.baseCapacity = env.getDefaultCapacity();
        updateState();
    }

    public AENetworkProxy getProxy() {
        if (proxy == null) {
            proxy = new AENetworkProxy(env.getIGridProxyable(), "proxy", env.getVisual(), true);
            proxy.setFlags(GridFlags.REQUIRE_CHANNEL);
            proxy.setValidSides(EnumSet.noneOf(ForgeDirection.class));
            updateValidGridProxySides();
        }
        return proxy;
    }

    private boolean wasActive = false;

    public void updateCell() {
        final boolean currentActive = getProxy().isActive();
        if (this.wasActive != currentActive) {
            this.wasActive = currentActive;
            this.updateCellArray();
        }
    }

    public List<IMEInventoryHandler> getCellArray(final StorageChannel channel) {
        if (cacheMode && this.getProxy()
            .isActive() && channel == env.getChannel()) {
            if (cellRead != null) return Collections.singletonList(cellRead);
        }
        return Collections.emptyList();
    }

    public int getPriority() {
        return myPriority;
    }

    public void setPriority(int newValue) {
        myPriority = newValue;
        isCached = false;
        updateState();
        updateCellArray();
        env.dispatchMarkDirty();
    }

    public int getRefreshTime() {
        return refreshTime;
    }

    public void setRefreshTime(int ticks) {
        refreshTime = Math.max(MIN_REFRESH_TIME, ticks);
        lastOutputTick = rebaseFutureFlushSlot(tickCounter, lastOutputTick, flushPeriod());
    }

    @Nullable
    OutputMonitorHandler<T> cell;
    @Nullable
    OutputMonitorHandler<T> cellRead;
    @Nullable
    CellInventoryHandler<T> handler;
    private ItemStack oldCellStack = null;
    private int myPriority = 0;

    /**
     * Ticks between pushes of the cached contents into the ME network. Players set this in the GUI in seconds, the
     * minimum is the interval these hatches used before the setting existed.
     */
    public static final int MIN_REFRESH_TIME = 40;
    public static final int TICKS_PER_SECOND = 20;
    private int refreshTime = MIN_REFRESH_TIME;

    boolean cacheMode = false;
    boolean isCached = false;
    boolean checkMode = false;

    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        if (aPlayer.isSneaking()) {
            setCheckMode(!checkMode);
        } else {
            setCacheMode(!cacheMode);
            updateState();
            cellToCacheTransfer();
            this.updateCellArray();
        }
        env.dispatchMarkDirty();
    }

    boolean additionalConnection = false;

    public boolean onWireCutterRightClick(ForgeDirection side, ForgeDirection wrenchingSide, EntityPlayer aPlayer,
        float aX, float aY, float aZ, ItemStack aTool) {
        setAdditionalConnection(!additionalConnection);
        aPlayer.addChatComponentMessage(
            new ChatComponentTranslation("GT5U.hatch.additionalConnection." + additionalConnection));
        return true;
    }

    public void updateValidGridProxySides() {
        if (additionalConnection) {
            getProxy().setValidSides(EnumSet.complementOf(EnumSet.of(ForgeDirection.UNKNOWN)));
        } else {
            getProxy().setValidSides(
                EnumSet.of(
                    env.getBaseMetaTileEntity()
                        .getFrontFacing()));
        }
    }

    public boolean getAdditionalConnection() {
        return additionalConnection;
    }

    public void setAdditionalConnection(boolean connects) {
        additionalConnection = connects;
        updateValidGridProxySides();
    }

    public void updateState() {
        if (this.isCached) {
            return;
        }
        this.isCached = true;
        this.cell = null;
        this.cellRead = null;
        this.handler = null;
        final ItemStack is = env.getCellStack();
        if (is != null) {
            final IMEInventoryHandler<T> cell = AEApi.instance()
                .registries()
                .cell()
                .getCellInventory(is, env.getISaveProvider(), env.getChannel());
            if (cell != null) {
                this.cell = this.wrap(cell, AccessRestriction.READ_WRITE);
                this.cellRead = this.wrap(cell, AccessRestriction.READ);
                if (this.cell != null) this.handler = this.cell.getCellInventoryHandler();
                env.dispatchMarkDirty();
            }
        }
        updateCacheCapacity(is);
    }

    private static class OutputMonitorHandler<T extends IAEStack<T>> extends MEMonitorHandler<T> {

        public OutputMonitorHandler(final IMEInventoryHandler<T> t) {
            super(t);
        }

        public @Nullable CellInventoryHandler<T> getCellInventoryHandler() {
            var inv = getHandler().getInternal();
            if (inv instanceof CellInventoryHandler ci) return (CellInventoryHandler<T>) ci;
            return null;
        }
    }

    private <StackType extends IAEStack<StackType>> OutputMonitorHandler<StackType> wrap(
        final IMEInventoryHandler<StackType> h, final AccessRestriction myAccess) {
        if (h == null) {
            return null;
        }

        final MEInventoryHandler<StackType> ih = new MEInventoryHandler<>(
            h,
            (IAEStackType<StackType>) h.getStackType());
        ih.setPriority(this.myPriority);
        ih.setBaseAccess(myAccess);

        final OutputMonitorHandler<StackType> g = new OutputMonitorHandler<>(ih);
        g.addListener(new OutputNetNotifier(h.getChannel()), g);

        return g;
    }

    private class OutputNetNotifier implements IMEMonitorHandlerReceiver<IAEStack<?>> {

        private final StorageChannel chan;

        public OutputNetNotifier(final StorageChannel chan) {
            this.chan = chan;
        }

        @Override
        public boolean isValid(final Object verificationToken) {
            if (this.chan == env.getChannel()) {
                return verificationToken == cell;
            }
            return false;
        }

        @Override
        public void postChange(final IBaseMonitor<IAEStack<?>> monitor, final Iterable<IAEStack<?>> change,
            final BaseActionSource source) {
            try {
                if (getProxy().isActive()) {
                    getProxy().getStorage()
                        .postAlterationOfStoredItems(this.chan, change, env.getActionSource());
                }
            } catch (final GridAccessException e) {
                // :(
            }
        }

        @Override
        public void onListUpdate() {
            try {
                MTEHatchOutputMEBase.this.updateCellArray();
                final IStorageGrid gs = MTEHatchOutputMEBase.this.getProxy()
                    .getStorage();
                Platform.postChanges(gs, null, env.getCellStack(), env.getActionSource());
            } catch (GridAccessException e) {
                // :(
            }
        }
    }

    public void onContentsChanged(int slot) {
        if (slot != 0) return;

        ItemStack upgradeItemStack = env.getCellStack();
        if (GTUtility.areStacksEqualOrNull(oldCellStack, upgradeItemStack)) {
            return;
        }

        if (upgradeItemStack != null) {
            Item item = upgradeItemStack.getItem();
            boolean isCell = item instanceof AEBaseCell || item instanceof ItemVoidStorageCell;
            if (!isCell) return;
        }

        if (this.isCached) {
            this.isCached = false;
            updateState();
        }
        sendFilterMessage();

        if (cacheMode) {
            try {
                this.updateCellArray();
                final IStorageGrid gs = this.getProxy()
                    .getStorage();
                Platform.postChanges(gs, oldCellStack, upgradeItemStack, env.getActionSource());
            } catch (final GridAccessException ignored) {}
        }

        oldCellStack = upgradeItemStack;
        // A swapped or repartitioned cell changes what this output accepts, which can unblock a recipe.
        env.notifyOutputSpaceChanged();
        env.dispatchMarkDirty();
    }

    private void sendFilterMessage() {
        if (env.getLastClickedPlayer() == null || !GTUtility.isServer()) {
            return;
        }
        ItemStack upgradeItemStack = env.getCellStack();
        if (upgradeItemStack == null || !(upgradeItemStack.getItem() instanceof ICellWorkbenchItem cellWorkbenchItem)
            || !isFiltered()) {
            IChatComponent msg = new ChatComponentTranslation(env.getDisableKey());
            GTUtility.sendChatComp(env.getLastClickedPlayer(), msg);
            return;
        }
        CellConfig cfg = (CellConfig) cellWorkbenchItem.getConfigAEInventory(upgradeItemStack);

        String modeKey = isWhiteList() ? WHITELIST.getKey() : BLACKLIST.getKey();
        IChatComponent msg = new ChatComponentTranslation(
            "GT5U.hatch.outputme.filter.format",
            new ChatComponentTranslation(env.getEnableKey()),
            new ChatComponentTranslation(modeKey));
        if (handler.getPartitionList() instanceof OreFilteredList) {
            ICellInventory<T> ci = handler.getCellInv();
            if (ci != null) {
                msg.appendText(ci.getOreFilter());
            }
        } else {
            for (int i = 0; i < cfg.getSizeInventory(); i++) {
                IAEStack<?> stack = cfg.getAEStackInSlot(i);
                if (stack != null) {
                    msg.appendSibling(stack.getChatComponent());
                }
            }
        }
        GTUtility.sendChatComp(env.getLastClickedPlayer(), msg);
    }

    boolean isVoidCell = false;

    private void updateCacheCapacity(ItemStack stack) {
        isVoidCell = false;
        cacheCapacity = baseCapacity;

        if (stack == null) return;

        var cell = stack.getItem();
        if (cell instanceof ItemVoidStorageCell) {
            isVoidCell = true;
            cacheCapacity = Long.MAX_VALUE;
            return;
        }

        if (handler != null && handler.getCellInv() instanceof CellInventory<?>cellInv) {
            cacheCapacity = cellInv.getRemainingItemCount() + cellInv.getStoredItemCount();
        }
    }

    long lastOutputTick = 0;
    private boolean flushPhaseSeeded = false;
    long lastInputTick = 0;
    long tickCounter = 0;
    private long lastPhysicalSpace = 0;

    public final long getTickCounter() {
        return tickCounter;
    }

    public final long getLastInputTick() {
        return lastInputTick;
    }

    public final void updateLastInputTick() {
        lastInputTick = tickCounter;
    }

    public boolean hasPhysicalSpace() {
        return getCachedAmount() < getCacheCapacity();
    }

    public boolean hasAvailableSpace() {
        return getCachedAmount() < getCacheCapacity();
    }

    public long getPhysicalSpace() {
        return getCacheCapacity() - getCachedAmount();
    }

    public long getCachedAmount() {
        return cache.getTotal();
    }

    public long getCachedAmount(T key) {
        return cache.get(key);
    }

    /**
     * Note: this may return {@link Long#MAX_VALUE} for void cells.
     *
     * @return the cache capacity.
     */
    public long getCacheCapacity() {
        return cacheCapacity;
    }

    /**
     * Ticks from one scheduled flush to the next: a flush fires once tickCounter exceeds lastOutputTick + refreshTime.
     */
    private long flushPeriod() {
        return refreshTime + 1L;
    }

    /**
     * Picks a random lastOutputTick so the first flush lands somewhere in the next period. Hatches loaded in the same
     * tick (forced chunks at server start) would otherwise all push into AE2 in the same tick, every period.
     */
    static long randomFlushPhase(long now, int refreshTime, XSTR random) {
        return now - random.nextInt(refreshTime);
    }

    /**
     * The tick on this hatch's flush schedule nearest to now. Using it instead of now keeps the phase when a flush runs
     * late (grid offline, refresh time lowered) or early (recipe check), so hatches that all catch up in the same tick
     * do not lock into the same phase. Rounding to the nearest slot lets an early flush stand in for a scheduled one
     * that is less than half a period away, instead of retrying the same cache moments later.
     */
    static long alignToFlushSchedule(long now, long lastOutputTick, long period) {
        long sinceSlot = Math.floorMod(now - lastOutputTick, period);
        long slot = now - sinceSlot;
        return sinceSlot * 2 >= period ? slot + period : slot;
    }

    /**
     * A flush aligned forward can leave lastOutputTick in the future, booked on the old interval. After an interval
     * change, move it back to a slot at or before now so the next flush comes within one new period.
     */
    static long rebaseFutureFlushSlot(long now, long lastOutputTick, long period) {
        if (lastOutputTick <= now) return lastOutputTick;
        return now - Math.floorMod(now - lastOutputTick, period);
    }

    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        if (aBaseMetaTileEntity.isServerSide()) {
            tickCounter = aTick;
            if (!flushPhaseSeeded) {
                flushPhaseSeeded = true;
                lastOutputTick = randomFlushPhase(tickCounter, refreshTime, XSTR.XSTR_INSTANCE);
            }
            if (tickCounter > (lastOutputTick + refreshTime)) flushCachedStack();
            if (tickCounter % 20 == 0) {
                updateCell();
                aBaseMetaTileEntity.setActive(wasActive);
            }
            // When free space grows (cache flushed to the network, a fuller cell drained, or capacity increased) a
            // recipe blocked on output-full can run again. Comparing the actual amount works in check mode too, where
            // hasAvailableSpace() stays true even as the remaining space jumps from e.g. 1 to 1000.
            long physicalSpace = getPhysicalSpace();
            if (physicalSpace > lastPhysicalSpace) {
                env.notifyOutputSpaceChanged();
            }
            lastPhysicalSpace = physicalSpace;
        }
    }

    public void setItemNBT(NBTTagCompound aNBT) {
        if (baseCapacity != env.getDefaultCapacity()) aNBT.setLong("baseCapacity", baseCapacity);
    }

    public void flushCachedStack() {
        var proxy = getProxy();
        final boolean empty = cache.isEmpty();
        if (empty) {
            // Nothing is waiting, so restart the interval here. If the clock only advanced on a real flush, idle time
            // would bank up as an overdue flush and the first stack to arrive would go out immediately, so the setting
            // would not actually space the flushes out.
            lastOutputTick = alignToFlushSchedule(tickCounter, lastOutputTick, flushPeriod());
        }
        if (empty || !proxy.isActive()) {
            // A pending cache on an offline grid keeps the clock untouched, so it flushes as soon as the grid is back.
            return;
        }
        try {
            final IEnergySource energy = proxy.getEnergy();
            IMEInventory<T> sg = (cacheMode && cell != null) ? cell : env.getNetworkInvtory();
            BaseActionSource source = env.getActionSource();
            cache.updateAll((stack, amount) -> {
                stack.setStackSize(amount);
                T rest = Platform.poweredInsert(energy, sg, stack, source);
                if (rest == null) return 0L;
                return rest.getStackSize();
            });
        } catch (final GridAccessException ignored) {}
        lastOutputTick = alignToFlushSchedule(tickCounter, lastOutputTick, flushPeriod());
    }

    public void cellToCacheTransfer() {
        if (!cacheMode && cell != null) {
            final Iterable<T> iter = cell.getAvailableItems(
                cell.getStackType()
                    .createPrimitiveList(),
                IterationCounter.fetchNewId());
            iter.forEach(stack -> addToCache(cell.extractItems(stack, Actionable.MODULATE, env.getActionSource())));
        }
    }

    public boolean shouldCheckCell() {
        return checkMode && cacheMode && cell != null;
    }

    public boolean getCheckMode() {
        return checkMode;
    }

    public void setCheckMode(boolean cacheMode) {
        this.checkMode = cacheMode;
        EntityPlayer p = env.getLastClickedPlayer();
        if (p != null && GTUtility.isServer()) {
            GTUtility.sendChatTrans(p, "GT5U.hatch.outputme.checkMode." + this.checkMode);
            if (checkMode) {
                GTUtility.sendChatTrans(p, "GT5U.hatch.outputme.checkMode.desc");
            }
        }
    }

    public void addToCache(@NotNull T stack) {
        if (!isVoidCell) {
            cache.insert(stack, stack.getStackSize());
        }
    }

    /**
     * Attempt to store as many stacks as possible into the storage of this output.
     *
     * @param input    The stack to insert. Will be modified by this method (will contain whatever stacks could not be
     *                 inserted; stackSize will be 0 when everything was inserted).
     * @param simulate When true this output will not be modified.
     * @return True if the stack was fully inserted into the output, false otherwise.
     */
    public boolean storePartial(@NotNull T input, boolean simulate) {
        if (simulate && shouldCheckCell()) {
            input.setStackSize(input.getStackSize() + cache.get(input));
            final T rejected = cell.injectItems(input, Actionable.SIMULATE, env.getActionSource());
            input.setStackSize(Math.min(input.getStackSize(), rejected == null ? 0 : rejected.getStackSize()));
            return input.getStackSize() == 0;
        }
        boolean isAllowed = getCheckMode() ? input.getStackSize() <= getPhysicalSpace()
            : hasAvailableSpace() || (tickCounter == lastInputTick);
        if (!isAllowed) return false;
        if (!canStore(input)) return false;
        if (!simulate) {
            addToCache(input);
            updateLastInputTick();
            env.dispatchMarkDirty();
        }
        input.setStackSize(0);
        return true;
    }

    public boolean isFiltered() {
        if (handler == null) return false;
        return handler.isPreformatted();
    }

    public boolean isWhiteList() {
        if (handler == null) return false;
        return handler.getWhitelist() == IncludeExclude.WHITELIST;
    }

    public boolean isDistribution() {
        if (handler == null) return false;
        return handler.isDistribution();
    }

    public boolean canVoidOverflow() {
        if (handler == null) return false;
        return handler.isOverflow() || handler.getCellInv() instanceof VoidCellInventory<?>;
    }

    public boolean canStore(@NotNull T input) {
        if (handler == null || !handler.isPreformatted()) return true;
        return handler.canAccept(input);
    }

    public long getCellAvailableSpace() {
        if (handler != null && handler.getCellInv() instanceof CellInventory<?>cellInv) {
            return cellInv.getRemainingItemCount();
        }
        return 0;
    }

    public boolean getCacheMode() {
        return cacheMode;
    }

    public void setCacheMode(boolean cacheMode) {
        this.cacheMode = cacheMode;
        updateState();
        updateCellArray();
        EntityPlayer p = env.getLastClickedPlayer();
        if (p != null && GTUtility.isServer()) {
            GTUtility.sendChatTrans(p, "GT5U.hatch.outputme.cacheMode." + this.cacheMode);
            if (cacheMode) {
                GTUtility.sendChatTrans(p, "GT5U.hatch.outputme.cacheMode.desc");
            }
        }
    }

    public void saveNBTData(NBTTagCompound aNBT) {
        NBTTagList cacheTag = new NBTTagList();
        cache.iterateAll((s, amount) -> {
            NBTTagCompound tag = env.saveStackToNBT(s.setStackSize(amount));
            cacheTag.appendTag(tag);
        });

        aNBT.setBoolean("additionalConnection", additionalConnection);
        aNBT.setTag("cache", cacheTag);
        aNBT.setLong("baseCapacity", baseCapacity);
        aNBT.setBoolean("cacheMode", cacheMode);
        aNBT.setBoolean("checkMode", checkMode);
        aNBT.setInteger("myPriority", myPriority);
        aNBT.setInteger("refreshTime", refreshTime);
        getProxy().writeToNBT(aNBT);
    }

    public void loadNBTData(NBTTagCompound aNBT) {
        NBTBase cacheTag = aNBT.getTag("cache");
        if (cacheTag instanceof NBTTagList cacheTagList) {
            for (int i = 0; i < cacheTagList.tagCount(); ++i) {
                NBTTagCompound tag = cacheTagList.getCompoundTagAt(i);
                var input = env.loadStackFromNBT(tag);
                if (input == null) continue;
                cache.insert(input, input.getStackSize());
            }
        }

        additionalConnection = aNBT.getBoolean("additionalConnection");
        baseCapacity = aNBT.getLong("baseCapacity");
        if (baseCapacity == 0) baseCapacity = env.getDefaultCapacity();
        cacheMode = aNBT.getBoolean("cacheMode");
        checkMode = aNBT.getBoolean("checkMode");
        myPriority = aNBT.getInteger("myPriority");
        // Saves without the key, and data sticks written before the setting existed, keep the old fixed interval.
        refreshTime = Math.max(MIN_REFRESH_TIME, aNBT.getInteger("refreshTime"));
        this.isCached = false;
        if (aNBT.hasKey("proxy")) getProxy().readFromNBT(aNBT);
        oldCellStack = env.getCellStack();
        updateState();
        updateAE2ProxyColor();
    }

    public void updateAE2ProxyColor() {
        AENetworkProxy proxy = getProxy();
        byte color = env.getColor();
        if (color == -1) {
            proxy.setColor(AEColor.Transparent);
        } else {
            proxy.setColor(AEColor.values()[Dyes.transformDyeIndex(color)]);
        }
        if (proxy.getNode() != null) {
            proxy.getNode()
                .updateState();
        }
    }

    public void updateCellArray() {
        try {
            this.getProxy()
                .getGrid()
                .postEvent(new MENetworkCellArrayUpdate());
        } catch (Exception ignored) {}
    }

    public NBTTagCompound getCopiedData(EntityPlayer player) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("type", env.getCopiedDataIdentifier(player));
        tag.setBoolean("additionalConnection", additionalConnection);
        tag.setByte("color", env.getColor());
        tag.setBoolean("cacheMode", getCacheMode());
        tag.setBoolean("checkMode", getCheckMode());
        tag.setInteger("myPriority", getPriority());
        tag.setInteger("refreshTime", refreshTime);
        return tag;
    }

    public boolean pasteCopiedData(EntityPlayer player, NBTTagCompound nbt) {
        if (nbt == null || !env.getCopiedDataIdentifier(player)
            .equals(nbt.getString("type"))) return false;
        setAdditionalConnection(nbt.getBoolean("additionalConnection"));
        byte color = nbt.getByte("color");
        env.getBaseMetaTileEntity()
            .setColorization(color);
        setCacheMode(nbt.getBoolean("cacheMode"));
        setCheckMode(nbt.getBoolean("checkMode"));
        setPriority(nbt.getInteger("myPriority"));
        // Sticks created before the setting existed must not reset the interval.
        if (nbt.hasKey("refreshTime")) {
            setRefreshTime(nbt.getInteger("refreshTime"));
        }
        return true;
    }

    public void writeToClientPacket(ByteBuf buffer) {
        buffer.writeLong(baseCapacity);
    }

    public void readFromClientPacket(ByteBuf buffer) {
        baseCapacity = buffer.readLong();
    }

    public List<T> getCacheList() {
        List<T> stackList = new ArrayList<>();

        cache.iterateAll((stack, amount) -> stackList.add(stack.setStackSize(amount)));

        return stackList;
    }

    public void addAdditionalTooltipInformation(ItemStack stack, List<String> tooltip) {
        if (ItemStackNBT.hasKey(stack, "baseCapacity")) {
            tooltip.add(
                StatCollector.translateToLocalFormatted(
                    "GT5U.hatch.outputme.cache_capacity_label",
                    formatNumberCompact(stack.stackTagCompound.getLong("baseCapacity"), GTUtility.COMPACT_AMOUNT)));
        }
    }

    private void processWailaNBTData(NBTTagCompound tag, String listKey, String countKey, List<T> stacks) {
        tag.setInteger(countKey, stacks.size());

        NBTTagList tagList = new NBTTagList();
        tag.setTag(listKey, tagList);

        stacks.sort((a, b) -> Long.compare(b.getStackSize(), a.getStackSize()));
        stacks.stream()
            .limit(10)
            .forEach(stack -> {
                NBTTagCompound stackTag = new NBTTagCompound();
                stack.writeToNBT(stackTag);
                stackTag.setLong("Amount", stack.getStackSize());
                tagList.appendTag(stackTag);
            });
    }

    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        tag.setLong("cacheCapacity", getCacheCapacity());
        tag.setInteger("refreshTime", refreshTime);
        tag.setInteger("ticksToFlush", (int) Math.max(0, lastOutputTick + refreshTime - tickCounter));
        processWailaNBTData(tag, "stacks", "stackCount", getCacheList());

        if (cacheMode && cell != null) {
            List<T> cacheList = new ArrayList<>();
            final Iterable<T> iter = cell.getAvailableItems(
                cell.getStackType()
                    .createPrimitiveList(),
                IterationCounter.fetchNewId());
            iter.forEach(cacheList::add);
            processWailaNBTData(tag, "cacheStacks", "cacheCount", cacheList);
        }
    }

    private void processInfoData(String langBaseKey, Function<T, IChatComponent> nameGetter, List<T> list,
        List<IChatComponent> info) {
        if (list.isEmpty()) {
            info.add(new ChatComponentTranslation(langBaseKey + ".empty"));
        } else {
            info.add(new ChatComponentTranslation(langBaseKey + ".contains", new ChatComponentNumber(list.size())));
            list.stream()
                .limit(100)
                .forEach(
                    s -> info.add(
                        nameGetter.apply(s)
                            .appendText(": ")
                            .appendSibling(
                                env.getAmountComponent(s.getStackSize())
                                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GOLD)))));
        }
    }

    public void getInfoData(List<IChatComponent> info, IChatComponent AEDiagnostics, String langBaseKey,
        Function<T, IChatComponent> nameGetter) {
        info.add(
            (getProxy() != null && getProxy().isActive())
                ? new ChatComponentTranslation("GT5U.infodata.hatch.crafting_input_me.bus.online")
                : new ChatComponentTranslation(
                    "GT5U.infodata.hatch.crafting_input_me.bus.offline",
                    AEDiagnostics.setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.hatch.output_me.cache_capacity",
                env.getAmountComponent(getCacheCapacity())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GOLD))));
        processInfoData(langBaseKey, nameGetter, getCacheList(), info);
        if (cacheMode && cell != null) {
            List<T> cacheList = new ArrayList<>();
            final Iterable<T> iter = cell.getAvailableItems(
                cell.getStackType()
                    .createPrimitiveList(),
                IterationCounter.fetchNewId());
            iter.forEach(cacheList::add);
            info.add(new ChatComponentTranslation("GT5U.waila.hatch.outputme.storage_cache"));
            processInfoData(langBaseKey, nameGetter, cacheList, info);
        }
    }

    @SideOnly(Side.CLIENT)
    private int processWailaCache(List<String> ss, String listKey, String countKey, NBTTagCompound tag,
        boolean showStackCount) {
        NBTTagList stacks = tag.getTagList(listKey, 10);
        int stackCount = tag.getInteger(countKey);
        String prefix = env.getTypePrefix();

        if (stackCount == 0) {
            ss.add(StatCollector.translateToLocal("GT5U.waila.hatch.outputme." + prefix + "_cache_empty"));
            return 0;
        }
        if (showStackCount) {
            String detailKey = "GT5U.waila.hatch.outputme." + prefix + "_cache_detail" + (stackCount > 1 ? "s" : "");
            ss.add(StatCollector.translateToLocalFormatted(detailKey, stackCount));
        }
        for (int i = 0; i < stacks.tagCount(); i++) {
            NBTTagCompound stackTag = stacks.getCompoundTagAt(i);
            // Names must be resolved client-side, otherwise a dedicated server sends its own localization
            String name = env.getLocalizedName(stackTag);
            if (name == null) continue;

            ss.add(
                String.format(
                    "%s: %s%s%s",
                    name,
                    EnumChatFormatting.GOLD,
                    formatNumber(stackTag.getLong("Amount")),
                    env.getUnitSuffix() + EnumChatFormatting.RESET));
        }

        if (stackCount > stacks.tagCount()) {
            ss.add(
                StatCollector.translateToLocalFormatted(
                    "GT5U.waila.hatch.outputme." + prefix + "_cache_detail.more",
                    stackCount - stacks.tagCount()));
        }
        return stackCount;
    }

    /**
     * Whether the shift view has anything to show, so WAILA only offers it while cache mode is on with a cell.
     */
    public static boolean hasWailaAdvancedBody(IWailaDataAccessor accessor) {
        return accessor.getNBTData()
            .hasKey("cacheCount");
    }

    @SideOnly(Side.CLIENT)
    public void getWailaAdvancedBody(List<String> ss, IWailaDataAccessor accessor) {
        NBTTagCompound tag = accessor.getNBTData();
        if (tag.hasKey("cacheCount")) {
            ss.add(StatCollector.translateToLocal("GT5U.waila.hatch.outputme.storage_cache"));
            processWailaCache(ss, "cacheStacks", "cacheCount", tag, true);
        }
    }

    /**
     * Lists the stacks actually sitting in the cache, the way the crafting input hatch lists its contents,
     * followed by how soon they are pushed to the network.
     */
    @SideOnly(Side.CLIENT)
    public void getWailaCacheBody(List<String> ss, IWailaDataAccessor accessor) {
        NBTTagCompound tag = accessor.getNBTData();
        final int stackCount = processWailaCache(ss, "stacks", "stackCount", tag, false);
        final int intervalSeconds = tag.getInteger("refreshTime") / TICKS_PER_SECOND;

        if (stackCount == 0) {
            // Nothing is waiting, so there is no next flush to count down to.
            ss.add(
                StatCollector
                    .translateToLocalFormatted("GT5U.waila.hatch.outputme.flush_interval.idle", intervalSeconds));
            return;
        }

        ss.add(
            StatCollector.translateToLocalFormatted(
                "GT5U.waila.hatch.outputme.flush_interval",
                intervalSeconds,
                tag.getInteger("ticksToFlush") / TICKS_PER_SECOND));
    }
}
