package gregtech.common.tileentities.machines;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static gregtech.api.enums.GTValues.TIER_COLORS;
import static gregtech.api.enums.GTValues.VN;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_ME_INPUT_FLUID_HATCH;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_ME_INPUT_FLUID_HATCH_ACTIVE;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;

import appeng.api.config.Actionable;
import appeng.api.implementations.IPowerChannelState;
import appeng.api.networking.GridFlags;
import appeng.api.networking.IGridNode;
import appeng.api.networking.energy.IEnergyGrid;
import appeng.api.networking.events.MENetworkBootingStatusChange;
import appeng.api.networking.events.MENetworkEventSubscribe;
import appeng.api.networking.events.MENetworkPowerStatusChange;
import appeng.api.networking.security.BaseActionSource;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.MachineSource;
import appeng.api.networking.storage.IStackWatcher;
import appeng.api.networking.storage.IStackWatcherHost;
import appeng.api.storage.IMEMonitor;
import appeng.api.storage.StorageChannel;
import appeng.api.storage.data.IAEFluidStack;
import appeng.api.storage.data.IAEStack;
import appeng.api.storage.data.IItemList;
import appeng.api.util.AECableType;
import appeng.api.util.AEColor;
import appeng.api.util.DimensionalCoord;
import appeng.me.GridAccessException;
import appeng.me.helpers.AENetworkProxy;
import appeng.me.helpers.IGridProxyable;
import appeng.util.Platform;
import appeng.util.item.AEFluidStack;
import gregtech.api.enums.Dyes;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.IDataCopyable;
import gregtech.api.interfaces.IMEConnectable;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.OCMethod;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.DataStickDisplay;
import gregtech.api.util.GTDataUtils;
import gregtech.api.util.GTSplit;
import gregtech.api.util.GTUtility;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.config.MachineStats;
import gregtech.common.gui.modularui.hatch.MTEHatchInputMEGui;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public class MTEHatchInputME extends MTEHatchInput implements IPowerChannelState, IRecipeProcessingAwareHatch,
    ISmartInputHatch, IDataCopyable, IMEConnectable, IGridProxyable, IStackWatcherHost {

    public static final int SLOT_COUNT = 16;
    public static final String COPIED_DATA_IDENTIFIER = "stockingHatch";

    protected final Slot[] slots = new Slot[SLOT_COUNT];

    private boolean additionalConnection = false;

    protected BaseActionSource requestSource = null;

    @Nullable
    protected AENetworkProxy gridProxy = null;

    public final boolean autoPullAvailable;
    protected boolean autoPullFluidList = false;
    protected int minAutoPullAmount = 1;
    private int autoPullRefreshTime = 100;
    protected boolean processingRecipe = false;
    private boolean justHadNewFluids = false;
    /**
     * The cached activity for this hatch. Only valid while processing a recipe. This avoids several
     * operations.
     */
    protected boolean cachedActivity = false;

    protected static final FluidTankInfo[] EMPTY_FLUID_TANK_INFOS = new FluidTankInfo[0];

    public MTEHatchInputME(int aID, boolean autoPullAvailable, String aName, String aNameRegional) {
        super(aID, 1, aName, aNameRegional, autoPullAvailable ? 9 : 8, null);
        this.autoPullAvailable = autoPullAvailable;
    }

    public MTEHatchInputME(String aName, boolean autoPullAvailable, int aTier, String[] aDescription,
        ITexture[][][] aTextures) {
        super(aName, 1, aTier, aDescription, aTextures);
        this.autoPullAvailable = autoPullAvailable;
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEHatchInputME(mName, autoPullAvailable, mTier, mDescriptionArray, mTextures);
    }

    @Override
    public ITexture[] getTexturesActive(ITexture aBaseTexture) {
        return new ITexture[] { aBaseTexture, TextureFactory.of(OVERLAY_ME_INPUT_FLUID_HATCH_ACTIVE) };
    }

    @Override
    public ITexture[] getTexturesInactive(ITexture aBaseTexture) {
        return new ITexture[] { aBaseTexture, TextureFactory.of(OVERLAY_ME_INPUT_FLUID_HATCH) };
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTimer) {
        if (aBaseMetaTileEntity.isServerSide()) {
            if (aTimer % autoPullRefreshTime == 0 && autoPullFluidList) {
                refreshFluidList();
                if (justHadNewFluids) {
                    // Advanced hatch auto pull always have immediate check, to not break automations
                    scheduleRecipeCheck(RecipeCheckReason.IMMEDIATE);
                    justHadNewFluids = false;
                }
            }
            if (aTimer % 20 == 0) {
                aBaseMetaTileEntity.setActive(isActive());
                if (!autoPullAvailable) {
                    aBaseMetaTileEntity.tryDisableTicking();
                }
            }
        }
        super.onPostTick(aBaseMetaTileEntity, aTimer);
    }

    public boolean isAllowedToWork() {
        if (processingRecipe) return cachedActivity;

        IGregTechTileEntity igte = getBaseMetaTileEntity();

        if (igte == null || !igte.isAllowedToWork()) return false;

        this.proxyCheckup();
        return getProxy().isActive();
    }

    @Override
    public void onEnableWorking() {
        super.onEnableWorking();

        justHadNewFluids = true;
    }

    @Override
    public void onDisableWorking() {
        super.onDisableWorking();

        if (autoPullFluidList) {
            clearSlotConfigs();
        } else {
            clearExtractedStacks();
        }
    }

    @Override
    public void onColorChangeServer(byte aColor) {
        updateAE2ProxyColor();
    }

    public void updateAE2ProxyColor() {
        AENetworkProxy proxy = getProxy();
        byte color = this.getColor();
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

    private void refreshFluidList() {
        if (!isAllowedToWork()) return;

        IMEMonitor<IAEFluidStack> sg;
        Iterator<IAEFluidStack> iterator;

        try {
            sg = getProxy().getStorage()
                .getFluidInventory();
            iterator = sg.getStorageList()
                .iterator();
        } catch (final GridAccessException ignored) {
            return;
        }

        boolean changed = false;
        int index = 0;
        while (iterator.hasNext() && index < SLOT_COUNT) {
            IAEFluidStack curr = iterator.next();

            if (curr.getStackSize() < minAutoPullAmount) continue;

            Slot oldSlot = slots[index];
            FluidStack oldStack = oldSlot == null ? null : oldSlot.extracted;
            FluidStack stack = curr.getFluidStack();
            if (stack == null) {
                changed = true;
                slots[index++] = null;
                continue;
            }

            FluidStack newStack = GTUtility.createFluidStack(stack, curr.getStackSize());
            Slot newSlot = new Slot(GTUtility.copyAmount(1, newStack));
            newSlot.extracted = newStack;
            newSlot.extractedAmount = GTUtility.getFluidAmount(newStack);
            slots[index] = newSlot;

            if (!GTUtility.areFluidsEqual(oldStack, newStack)) {
                changed = true;
                justHadNewFluids = true;
            } else {
                long oldAmount = GTUtility.getFluidAmount(oldStack);
                changed |= newSlot.extractedAmount != oldAmount;
                if (newSlot.extractedAmount > oldAmount) justHadNewFluids = true;
            }
            index++;
        }
        for (int i = index; i < slots.length; i++) {
            changed |= slots[i] != null;
            slots[i] = null;
        }

        if (index > 0) {
            if (changed || MachineStats.machines.useStackWatcher) {
                configureWatchers();
            } else if (watcher != null) {
                scheduleRecipeCheck(RecipeCheckReason.UNCHANGED_AUTO_PULL);
            }
        } else if (watcher != null && !watcher.isEmpty()) {
            watcher.clear();
        }
    }

    public FluidStack[] getStoredFluids() {
        if (!isAllowedToWork()) {
            return new FluidStack[0];
        }

        if (processingRecipe) {
            List<FluidStack> fluids = new ObjectArrayList<>(GTDataUtils.countNonNulls(slots));

            for (Slot slot : slots) {
                if (slot == null) continue;

                // Must pass the reference out to the multi
                if (slot.extracted != null) fluids.add(slot.extracted);
            }

            return fluids.toArray(GTValues.emptyFluidStackArray);
        } else {
            List<FluidStack> fluids = new ObjectArrayList<>(GTDataUtils.countNonNulls(slots));

            for (Slot slot : slots) {
                if (slot == null) continue;

                // The caller should only use this to determine the configuration.
                // If it wants to know more, it can query AE itself.
                fluids.add(GTUtility.copyAmount(1, slot.config));
            }

            return fluids.toArray(GTValues.emptyFluidStackArray);
        }
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection side) {
        if (side != ForgeDirection.UNKNOWN || !isAllowedToWork()) {
            return EMPTY_FLUID_TANK_INFOS;
        }

        if (processingRecipe) {
            List<FluidTankInfo> tanks = new ObjectArrayList<>(GTDataUtils.countNonNulls(slots));

            for (Slot slot : slots) {
                if (slot == null) continue;

                if (slot.extracted != null) tanks.add(new FluidTankInfo(slot.extracted, Integer.MAX_VALUE));
            }

            return tanks.toArray(EMPTY_FLUID_TANK_INFOS);
        } else {
            IMEMonitor<IAEFluidStack> sg;

            try {
                sg = getProxy().getStorage()
                    .getFluidInventory();
            } catch (GridAccessException e) {
                return EMPTY_FLUID_TANK_INFOS;
            }

            List<FluidTankInfo> tanks = new ObjectArrayList<>(GTDataUtils.countNonNulls(slots));

            for (Slot slot : slots) {
                if (slot == null) continue;

                IAEFluidStack request = AEFluidStack.create(slot.config);
                request.setStackSize(Integer.MAX_VALUE);

                IAEFluidStack result = sg.extractItems(request, Actionable.SIMULATE, getRequestSource());

                if (result == null) continue;

                tanks.add(new FluidTankInfo(result.getFluidStack(), Integer.MAX_VALUE));
            }

            return tanks.toArray(EMPTY_FLUID_TANK_INFOS);
        }
    }

    @Override
    public void addWatcher(IHatchWatcher watcher) {
        watchers.add(watcher);
    }

    @Override
    public void removeWatcher(IHatchWatcher watcher) {
        watchers.remove(watcher);
    }

    @Override
    public boolean needsPeriodicChecks() {
        return !MachineStats.machines.useStackWatcher;
    }

    @Override
    public FluidStack drain(ForgeDirection side, FluidStack fluid, boolean doDrain) {
        return drain(side, fluid, fluid == null ? 0 : GTUtility.getFluidAmount(fluid), doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection side, FluidStack fluid, int amount, boolean doDrain) {
        return drain(side, fluid, (long) amount, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection side, FluidStack fluid, long amount, boolean doDrain) {
        // this is an ME input hatch. allowing draining via logistics would be very wrong (and against
        // canTankBeEmptied()) but we do need to support draining from controller, which uses the UNKNOWN direction.
        if (side != ForgeDirection.UNKNOWN) return null;

        if (processingRecipe) {
            // When processing a recipe, we just extract from the slot fake stacks
            Slot slot = getMatchingSlot(fluid, true);
            if (slot == null) return null;

            long toDrain = Math.min(GTUtility.getFluidAmount(slot.extracted), amount);

            FluidStack drained = GTUtility.copyAmount(toDrain, slot.extracted);

            if (doDrain) {
                GTUtility.decFluidAmount(slot.extracted, toDrain);
            }

            return drained;
        } else {
            // Outside of processing a recipe, we need to extract everything manually
            Slot slot = getMatchingSlot(fluid, false);
            if (slot == null) return null;
            // AE can't use 0 for exist check, just assume exist
            // Other hatch also don't have existence check
            if (amount == 0) return new FluidStack(fluid, 0);

            IAEFluidStack request = AEFluidStack.create(fluid);
            request.setStackSize(amount);

            IMEMonitor<IAEFluidStack> sg;
            IEnergyGrid energy;

            try {
                AENetworkProxy proxy = getProxy();
                sg = proxy.getStorage()
                    .getFluidInventory();
                energy = proxy.getEnergy();
            } catch (GridAccessException e) {
                return null;
            }

            IAEFluidStack result;
            if (doDrain) {
                result = Platform.poweredExtraction(energy, sg, request, getRequestSource());
                updateAllInformationSlots();
            } else {
                result = sg.extractItems(request, Actionable.SIMULATE, getRequestSource());
            }

            return result == null ? null : GTUtility.createFluidStack(result.getFluidStack(), result.getStackSize());
        }
    }

    @Override
    public void startRecipeProcessing() {
        // Call isAllowedToWork before setting processingRecipe to true
        cachedActivity = isAllowedToWork();
        processingRecipe = true;
        updateAllInformationSlots();
    }

    // Sometimes onFirstTick() going too late
    private void proxyCheckup() {
        final AENetworkProxy proxy = getProxy();
        if (!proxy.isReady()) proxy.onReady();
    }

    @Override
    public CheckRecipeResult endRecipeProcessing(MTEMultiBlockBase controller) {
        CheckRecipeResult checkRecipeResult = CheckRecipeResultRegistry.SUCCESSFUL;

        IMEMonitor<IAEFluidStack> sg;
        IEnergyGrid energy;

        try {
            // on some setup endRecipeProcessing() somehow runs before onFirstTick();
            // test world
            // https://discord.com/channels/181078474394566657/522098956491030558/1441490828760449124
            this.proxyCheckup();
            AENetworkProxy proxy = getProxy();

            sg = proxy.getStorage()
                .getFluidInventory();
            energy = proxy.getEnergy();
        } catch (GridAccessException e) {
            controller.stopMachine(ShutDownReasonRegistry.CRITICAL_NONE);
            return SimpleCheckRecipeResult.ofFailurePersistOnShutdown("stocking_hatch_fail_extraction");
        }

        for (int i = 0; i < SLOT_COUNT; i++) {
            Slot slot = slots[i];

            if (slot == null || slot.extracted == null || slot.extractedAmount == 0) continue;

            long toExtract = slot.extractedAmount - GTUtility.getFluidAmount(slot.extracted);

            if (toExtract <= 0) continue;

            // Reset the extracted amount to prevent double endRecipeProcessing calls from extracting twice, but keep
            // the extracted stack intact so that it looks nice.
            slot.extractedAmount = GTUtility.getFluidAmount(slot.extracted);

            IAEFluidStack request = AEFluidStack.create(slot.extracted);
            request.setStackSize(toExtract);

            IAEFluidStack result = Platform.poweredExtraction(energy, sg, request, getRequestSource());

            if (result == null || result.getStackSize() != toExtract) {
                controller.stopMachine(ShutDownReasonRegistry.CRITICAL_NONE);
                checkRecipeResult = SimpleCheckRecipeResult
                    .ofFailurePersistOnShutdown("stocking_hatch_fail_extraction");
            }
        }

        processingRecipe = false;

        return checkRecipeResult;
    }

    @Override
    public void onFirstTick(IGregTechTileEntity aBaseMetaTileEntity) {
        super.onFirstTick(aBaseMetaTileEntity);
        getProxy().onReady();
    }

    @Override
    public AECableType getCableConnectionType(ForgeDirection forgeDirection) {
        return isOutputFacing(forgeDirection) ? AECableType.SMART : AECableType.NONE;
    }

    private void updateValidGridProxySides() {
        if (additionalConnection) {
            getProxy().setValidSides(EnumSet.complementOf(EnumSet.of(ForgeDirection.UNKNOWN)));
        } else {
            getProxy().setValidSides(EnumSet.of(getBaseMetaTileEntity().getFrontFacing()));
        }
    }

    @Override
    public void onFacingChange() {
        updateValidGridProxySides();
    }

    @Override
    public boolean onWireCutterRightClick(ForgeDirection side, ForgeDirection wrenchingSide, EntityPlayer aPlayer,
        float aX, float aY, float aZ, ItemStack aTool) {
        additionalConnection = !additionalConnection;
        updateValidGridProxySides();
        aPlayer.addChatComponentMessage(
            new ChatComponentTranslation("GT5U.hatch.additionalConnection." + additionalConnection));
        return true;
    }

    @Override
    public boolean connectsToAllSides() {
        return additionalConnection;
    }

    @Override
    public void setConnectsToAllSides(boolean connects) {
        additionalConnection = connects;
        updateValidGridProxySides();
    }

    @Override
    public @NotNull AENetworkProxy getProxy() {
        if (gridProxy == null) {
            var base = getBaseMetaTileEntity();
            if (base instanceof IGridProxyable) {
                gridProxy = new AENetworkProxy(
                    this,
                    "proxy",
                    autoPullAvailable ? ItemList.Hatch_Input_ME_Advanced.get(1) : ItemList.Hatch_Input_ME.get(1),
                    true);
                gridProxy.setFlags(GridFlags.REQUIRE_CHANNEL);
                updateValidGridProxySides();
            }
        }
        return this.gridProxy;
    }

    @MENetworkEventSubscribe
    public void powerChangeME(MENetworkPowerStatusChange c) {
        if (getBaseMetaTileEntity() != null) {
            getBaseMetaTileEntity().setActive(isActive());
        }
    }

    @MENetworkEventSubscribe
    public void bootChangeME(MENetworkBootingStatusChange c) {
        if (getBaseMetaTileEntity() != null) {
            getBaseMetaTileEntity().setActive(isActive());
        }
    }

    @Override
    public boolean isPowered() {
        return getProxy().isPowered();
    }

    @Override
    public boolean isActive() {
        return getProxy().isActive();
    }

    @OCMethod
    public int getMinAutoPullAmount() {
        return minAutoPullAmount;
    }

    @OCMethod
    public void setMinAutoPullAmount(int minAutoPullAmount) {
        this.minAutoPullAmount = minAutoPullAmount;
    }

    @OCMethod
    public int getAutoPullRefreshTime() {
        return autoPullRefreshTime;
    }

    @OCMethod
    public void setAutoPullRefreshTime(int autoPullRefreshTime) {
        this.autoPullRefreshTime = autoPullRefreshTime;
    }

    @OCMethod
    public boolean isAutoPullFluidList() {
        return autoPullFluidList;
    }

    @OCMethod
    public void setAutoPullFluidList(boolean pullFluidList) {
        if (!autoPullAvailable) {
            return;
        }

        // check isServerSide to avoid refreshing twice
        if (autoPullFluidList != pullFluidList && getBaseMetaTileEntity().isServerSide()) {
            autoPullFluidList = pullFluidList;

            clearSlotConfigs();

            if (autoPullFluidList) {
                refreshFluidList();
            }
        }
    }

    protected void updateAllInformationSlots() {
        if (isAllowedToWork()) {
            try {
                for (int index = 0; index < SLOT_COUNT; index++) {
                    updateInformationSlot(index);
                }
            } catch (GridAccessException e) {
                // :P
            }
        } else {
            clearExtractedStacks();
        }
    }

    public void setSlotConfig(int index, FluidStack config) {
        slots[index] = config == null ? null : new Slot(config.copy());
        // Keep the AE stack watcher in sync, or a hatch configured after joining the grid never gets onStackChange for
        // the new fluid and a machine idling on it never wakes when the network restocks.
        configureWatchers();
    }

    @OCMethod
    public FluidStack getSlotConfig(int index) {
        Slot slot = GTDataUtils.getIndexSafe(slots, index);

        return slot == null || slot.config == null ? null : slot.config.copy();
    }

    @OCMethod
    public boolean setSlotConfigAndUpdate(int index, FluidStack config) {
        if (index < 0 || index >= slots.length) return false;

        setSlotConfig(index, config);

        try {
            updateInformationSlot(index);
        } catch (GridAccessException e) {
            // :)
        }

        return true;
    }

    /**
     * Polls the AE network to update the available fluids for the given slot.
     */
    public void updateInformationSlot(int index) throws GridAccessException {
        Slot slot = GTDataUtils.getIndexSafe(slots, index);

        if (slot == null) return;

        if (!isAllowedToWork()) {
            slot.resetExtracted();
            return;
        }

        IMEMonitor<IAEFluidStack> sg = getProxy().getStorage()
            .getFluidInventory();

        IAEFluidStack request = AEFluidStack.create(slot.config);
        request.setStackSize(Long.MAX_VALUE);

        IAEFluidStack result = sg.extractItems(request, Actionable.SIMULATE, getRequestSource());

        slot.extracted = result != null ? GTUtility.createFluidStack(result.getFluid(), result.getStackSize()) : null;
        slot.extractedAmount = slot.extracted == null ? 0 : GTUtility.getFluidAmount(slot.extracted);

    }

    protected void clearSlotConfigs() {
        Arrays.fill(slots, null);
        configureWatchers();
    }

    protected void clearExtractedStacks() {
        for (Slot slot : slots) {
            if (slot == null) continue;

            slot.resetExtracted();
        }
    }

    private BaseActionSource getRequestSource() {
        if (requestSource == null) requestSource = new MachineSource((IActionHost) getBaseMetaTileEntity());
        return requestSource;
    }

    protected Slot getMatchingSlot(FluidStack fluidStack, boolean requireExtracted) {
        if (fluidStack == null) return null;
        if (!isAllowedToWork()) return null;

        for (int i = 0; i < slots.length; i++) {
            Slot slot = slots[i];

            if (slot == null) continue;

            if (requireExtracted && (slot.extracted == null || slot.extractedAmount == 0)) continue;

            if (!GTUtility.areFluidsEqual(slot.config, fluidStack)) continue;

            return slot;
        }

        return null;
    }

    /**
     * Gets the first non-null extracted fluid stack.
     *
     * @return The first extracted fluid stack, or null if this doesn't exist.
     */
    public FluidStack getFirstValidStack() {
        return getFirstValidStack(false);
    }

    /**
     * Gets the first non-null extracted fluid stack.
     *
     * @param slotsMustMatch When true, every fluid in this input hatch must be the same (ignores amounts).
     * @return The first extracted fluid stack, or null if this doesn't exist.
     */
    public FluidStack getFirstValidStack(boolean slotsMustMatch) {
        if (slotsMustMatch) {
            FluidStack firstValid = null;

            for (Slot slot : slots) {
                if (slot == null || slot.extracted == null) continue;

                if (firstValid == null) {
                    firstValid = slot.extracted;
                } else {
                    if (!GTUtility.areFluidsEqual(firstValid, slot.extracted)) {
                        return null;
                    }
                }
            }

            return firstValid;
        } else {
            for (Slot slot : slots) {
                if (slot == null || slot.extracted == null) continue;

                return slot.extracted;
            }

            return null;
        }
    }

    @Override
    public boolean canTankBeEmptied() {
        return false;
    }

    @Override
    public boolean canTankBeFilled() {
        return false;
    }

    @Override
    public boolean doesEmptyContainers() {
        return false;
    }

    @Override
    public boolean isValidSlot(int aIndex) {
        return false;
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);

        aNBT.setInteger("version", 1);
        aNBT.setBoolean("autoPull", autoPullFluidList);
        aNBT.setInteger("minAmount", minAutoPullAmount);
        aNBT.setBoolean("additionalConnection", additionalConnection);
        aNBT.setInteger("refreshTime", autoPullRefreshTime);
        getProxy().writeToNBT(aNBT);

        NBTTagList slotList = new NBTTagList();
        aNBT.setTag("slots", slotList);

        for (int i = 0; i < slots.length; i++) {
            Slot slot = slots[i];

            if (slot == null) continue;

            NBTTagCompound tag = new NBTTagCompound();
            slot.writeToNBT(tag);
            tag.setInteger("index", i);

            slotList.appendTag(tag);
        }
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        minAutoPullAmount = aNBT.getInteger("minAmount");
        autoPullFluidList = aNBT.getBoolean("autoPull");
        additionalConnection = aNBT.getBoolean("additionalConnection");
        if (aNBT.hasKey("refreshTime")) {
            autoPullRefreshTime = aNBT.getInteger("refreshTime");
        }
        if (aNBT.hasKey("proxy")) getProxy().readFromNBT(aNBT);
        updateAE2ProxyColor();

        switch (aNBT.getInteger("version")) {
            case 0 -> {
                if (aNBT.hasKey("storedFluids")) {
                    NBTTagList nbtTagList = aNBT.getTagList("storedFluids", 10);
                    int c = Math.min(nbtTagList.tagCount(), SLOT_COUNT);
                    for (int i = 0; i < c; i++) {
                        NBTTagCompound nbtTagCompound = nbtTagList.getCompoundTagAt(i);
                        FluidStack fluidStack = GTUtility.loadFluid(nbtTagCompound);
                        if (fluidStack == null) continue;

                        Slot slot = new Slot(fluidStack);
                        slots[i] = slot;

                        if (nbtTagCompound.hasKey("informationAmount")) {
                            int informationAmount = nbtTagCompound.getInteger("informationAmount");
                            slot.extracted = GTUtility.copyAmount(informationAmount, fluidStack);
                            slot.extractedAmount = informationAmount;
                        }
                    }
                }
            }
            case 1 -> {
                NBTTagList slotList = aNBT.getTagList("slots", Constants.NBT.TAG_COMPOUND);

                // noinspection unchecked
                for (NBTTagCompound tag : (List<NBTTagCompound>) (List<?>) slotList.tagList) {
                    Slot slot = Slot.readFromNBT(tag);

                    if (slot != null) slots[tag.getInteger("index")] = slot;
                }
            }
        }
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        if (!autoPullAvailable) {
            return;
        }

        setAutoPullFluidList(!autoPullFluidList);
        aPlayer.addChatMessage(
            new ChatComponentTranslation(
                "GT5U.machines.stocking_hatch.auto_pull_toggle." + (autoPullFluidList ? "enabled" : "disabled")));
    }

    @Override
    public String getCopiedDataIdentifier(EntityPlayer player) {
        return COPIED_DATA_IDENTIFIER;
    }

    @Override
    public boolean pasteCopiedData(EntityPlayer player, NBTTagCompound nbt) {
        if (nbt == null || !COPIED_DATA_IDENTIFIER.equals(nbt.getString("type"))) return false;

        if (autoPullAvailable) {
            setAutoPullFluidList(nbt.getBoolean("autoPull"));
            minAutoPullAmount = nbt.getInteger("minAmount");
            autoPullRefreshTime = nbt.getInteger("refreshTime");
        }
        additionalConnection = nbt.getBoolean("additionalConnection");

        if (!autoPullFluidList) {
            NBTTagList stockingFluids = nbt.getTagList("fluidsToStock", 10);

            clearSlotConfigs();
            for (int i = 0; i < stockingFluids.tagCount(); i++) {
                final FluidStack fs = GTUtility.loadFluid(stockingFluids.getCompoundTagAt(i));
                if (fs == null) continue;
                slots[i] = new Slot(fs);
            }
            // The writes above bypass setSlotConfig, so re-sync the AE stack watcher with the pasted config.
            configureWatchers();
        }

        updateValidGridProxySides();
        byte color = nbt.getByte("color");
        this.getBaseMetaTileEntity()
            .setColorization(color);

        updateAllInformationSlots();
        return true;
    }

    @Override
    public NBTTagCompound getCopiedData(EntityPlayer player) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("type", COPIED_DATA_IDENTIFIER);
        tag.setBoolean("autoPull", autoPullFluidList);
        tag.setInteger("minAmount", minAutoPullAmount);
        tag.setBoolean("additionalConnection", additionalConnection);
        tag.setInteger("refreshTime", autoPullRefreshTime);
        tag.setByte("color", this.getColor());

        if (!autoPullFluidList) {
            NBTTagList stockingFluids = new NBTTagList();

            for (Slot slot : slots) {
                if (slot == null) continue;

                stockingFluids.appendTag(slot.config.writeToNBT(new NBTTagCompound()));
            }

            tag.setTag("fluidsToStock", stockingFluids);
        }

        return tag;
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer, ForgeDirection side,
        float aX, float aY, float aZ) {
        if (!(aPlayer instanceof EntityPlayerMP))
            return super.onRightclick(aBaseMetaTileEntity, aPlayer, side, aX, aY, aZ);
        ItemStack dataStick = aPlayer.inventory.getCurrentItem();
        if (!ItemList.Tool_DataStick.isStackEqual(dataStick, false, true))
            return super.onRightclick(aBaseMetaTileEntity, aPlayer, side, aX, aY, aZ);

        if (!pasteCopiedData(aPlayer, dataStick.stackTagCompound)) return false;

        aPlayer.addChatMessage(new ChatComponentTranslation("GT5U.machines.stocking_bus.loaded"));
        return true;
    }

    @Override
    public void onLeftclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        if (!(aPlayer instanceof EntityPlayerMP)) return;
        ItemStack dataStick = aPlayer.inventory.getCurrentItem();
        if (!ItemList.Tool_DataStick.isStackEqual(dataStick, false, true)) return;

        DataStickDisplay.write(dataStick, getCopiedData(aPlayer), "stocking_hatch");
        aPlayer.addChatMessage(new ChatComponentTranslation("GT5U.machines.stocking_bus.saved"));
    }

    @Override
    public void getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        if (!autoPullAvailable) {
            super.getWailaBody(itemStack, currenttip, accessor, config);
            return;
        }

        NBTTagCompound tag = accessor.getNBTData();
        boolean autopull = tag.getBoolean("autoPull");
        int minSize = tag.getInteger("minAmount");
        currenttip.add(
            StatCollector.translateToLocal("GT5U.waila.stocking_bus.auto_pull." + (autopull ? "enabled" : "disabled")));
        if (autopull) {
            currenttip.add(
                StatCollector.translateToLocalFormatted("GT5U.waila.stocking_hatch.min_amount", formatNumber(minSize)));
        }
        super.getWailaBody(itemStack, currenttip, accessor, config);
    }

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        if (!autoPullAvailable) {
            super.getWailaNBTData(player, tile, tag, world, x, y, z);
            return;
        }

        tag.setBoolean("autoPull", autoPullFluidList);
        tag.setInteger("minAmount", minAutoPullAmount);
        super.getWailaNBTData(player, tile, tag, world, x, y, z);
    }

    @Override
    public String[] getDescription() {
        if (autoPullAvailable) return GTSplit
            .splitLocalizedFormatted("gt.blockmachines.input_hatch_me.autopull.desc", TIER_COLORS[9] + VN[9]);
        return GTSplit.splitLocalizedFormatted("gt.blockmachines.input_hatch_me.desc", TIER_COLORS[8] + VN[8]);
    }

    public static class Slot {

        /** The fluid to pull into this slot. */
        public final FluidStack config;

        /** The amount of stuff initially in the ME system when the recipe check started. */
        public long extractedAmount;
        /**
         * The extracted stack (almost certainly equal to config). This is shared as a reference to the multiblock,
         * which decrements the stored amount as it gets consumed. After the recipe check has finished, the amount in
         * this stack is compared to {@link #extractedAmount} and the difference is subtracted from the ME system. If
         * this operation fails, the machine is shut down.
         */
        public FluidStack extracted;

        public Slot(FluidStack config) {
            this.config = config;
        }

        public void resetExtracted() {
            extracted = null;
            extractedAmount = 0;
        }

        public FluidStack getOriginalExtracted() {
            return extracted == null ? null : GTUtility.copyAmount(extractedAmount, extracted);
        }

        @Override
        public final boolean equals(Object o) {
            if (!(o instanceof Slot slot)) return false;

            return extractedAmount == slot.extractedAmount && Objects.equals(config, slot.config)
                && Objects.equals(extracted, slot.extracted);
        }

        public Slot copy() {
            Slot copy = new Slot(this.config.copy());

            copy.extracted = extracted == null ? null : this.extracted.copy();
            copy.extractedAmount = this.extractedAmount;

            return copy;
        }

        public void writeToNBT(NBTTagCompound tag) {
            tag.setTag("config", config.writeToNBT(new NBTTagCompound()));
            if (extracted != null) {
                tag.setTag("extracted", extracted.writeToNBT(new NBTTagCompound()));
                tag.setLong("extractedAmount", extractedAmount);
            }
        }

        public static Slot readFromNBT(NBTTagCompound tag) {
            Slot slot = new Slot(FluidStack.loadFluidStackFromNBT(tag.getCompoundTag("config")));

            if (slot.config == null) return null;

            if (tag.hasKey("extracted")) {
                slot.extracted = GTUtility.loadFluid(tag, "extracted");
                slot.extractedAmount = tag.getLong("extractedAmount");
            }

            return slot;
        }
    }

    @Override
    public ModularPanel buildUI(PosGuiData guiData, PanelSyncManager syncManager, UISettings uiSettings) {
        return new MTEHatchInputMEGui(this, slots).build(guiData, syncManager, uiSettings);
    }

    @Override
    public IGridNode getGridNode(ForgeDirection dir) {
        return getProxy().getNode();
    }

    @Override
    public void securityBreak() {}

    @Override
    public DimensionalCoord getLocation() {
        return new DimensionalCoord(
            getBaseMetaTileEntity().getWorld(),
            getBaseMetaTileEntity().getXCoord(),
            getBaseMetaTileEntity().getYCoord(),
            getBaseMetaTileEntity().getZCoord());
    }

    private IStackWatcher watcher;

    private void configureWatchers() {
        if (this.watcher != null) {
            this.watcher.clear();
            if (MachineStats.machines.useStackWatcher) {
                for (Slot slot : slots) {
                    if (slot != null && slot.config != null) {
                        watcher.add(AEFluidStack.create(slot.config));
                    }
                }
            }
            scheduleRecipeCheck(RecipeCheckReason.THROTTLED);
        }
    }

    @Override
    public void updateWatcher(IStackWatcher newWatcher) {
        watcher = newWatcher;
        configureWatchers();
    }

    @Override
    public void onStackChange(IItemList o, IAEStack fullStack, IAEStack diffStack, BaseActionSource src,
        StorageChannel chan) {
        if (diffStack.getStackSize() > 0) {
            justHadNewFluids = true;
            scheduleRecipeCheck(RecipeCheckReason.THROTTLED);
        }
    }

    private void scheduleRecipeCheck(RecipeCheckReason reason) {
        for (var multi : watchers) {
            multi.scheduleRecipeCheck(reason);
        }
    }
}
