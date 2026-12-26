package ggfab.mte;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Supplier;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.ForgeDirection;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.utils.item.ItemStackHandler;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.gtnewhorizons.postea.api.CustomDataReplacementManager;

import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.IDataCopyable;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.util.DataStickDisplay;
import gregtech.api.util.GTSplit;
import gregtech.api.util.GTUtility;
import gregtech.common.gui.modularui.hatch.MTELinkedInputBusGui;
import gregtech.common.tileentities.machines.IRecipeProcessingAwareHatch;

@IMetaTileEntity.SkipGenerateDescription
public class MTELinkedInputBus extends MTEHatchInputBus implements IRecipeProcessingAwareHatch, IDataCopyable {

    public static final int SIZE_INVENTORY = 18;
    public static final String COPIED_DATA_IDENTIFIER = "linkedinputbus";
    private SharedInventory mRealInventory;
    private final ItemStackHandlerProxy handler = new ItemStackHandlerProxy(this::getChannel);
    private String mChannel;
    private boolean mPrivate;
    private State mState;
    private WorldSave save;

    public MTELinkedInputBus(int id, String name, String nameRegional, int tier) {
        super(id, name, nameRegional, tier, 1, null);
    }

    public MTELinkedInputBus(String aName, int aTier, String[] aDescription, ITexture[][][] aTextures) {
        super(aName, aTier, 1, aDescription, aTextures);
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTELinkedInputBus(mName, mTier, mDescriptionArray, mTextures);
    }

    @Override
    public ItemStack getMachineCraftingIcon() {
        // Copied on the way out because AE2 renames the stack it gets when the interface carries a custom name, and
        // that stack is the one the other busses of the channel read.
        final ItemStack own = super.getMachineCraftingIcon();
        if (own != null) return own.copy();
        if (mRealInventory == null) return null;
        // A bus outside of a structure has no icon of its own, so it borrows the one of a bus that stands in a
        // multiblock on the same channel. Interfaces then name it after the multiblock the channel feeds.
        MTELinkedInputBus source = null;
        for (MTELinkedInputBus bus : mRealInventory.busses) {
            if (bus == this || !bus.hasValidBase() || bus.getMachineCraftingIconDirectly() == null) continue;
            // Two formed multiblocks on one channel both qualify, so the lowest position wins. Picking whichever
            // comes first would let the name flip between them and resend the terminal entry every time.
            if (source == null || comparePosition(bus, source) < 0) source = bus;
        }
        return source == null ? null
            : source.getMachineCraftingIconDirectly()
                .copy();
    }

    private static int comparePosition(MTELinkedInputBus a, MTELinkedInputBus b) {
        final IGregTechTileEntity baseA = a.getBaseMetaTileEntity();
        final IGregTechTileEntity baseB = b.getBaseMetaTileEntity();
        if (baseA.getXCoord() != baseB.getXCoord()) return Integer.compare(baseA.getXCoord(), baseB.getXCoord());
        if (baseA.getYCoord() != baseB.getYCoord()) return Integer.compare(baseA.getYCoord(), baseB.getYCoord());
        return Integer.compare(baseA.getZCoord(), baseB.getZCoord());
    }

    private ItemStack getMachineCraftingIconDirectly() {
        return super.getMachineCraftingIcon();
    }

    private boolean hasValidBase() {
        final IGregTechTileEntity base = getBaseMetaTileEntity();
        return base != null && !base.isDead();
    }

    private void joinChannel() {
        if (mRealInventory != null) mRealInventory.busses.add(this);
    }

    private void leaveChannel() {
        if (mRealInventory != null) mRealInventory.busses.remove(this);
    }

    @Override
    public void onUnload() {
        super.onUnload();
        leaveChannel();
    }

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager syncManager, UISettings uiSettings) {
        return new MTELinkedInputBusGui(this).build(data, syncManager, uiSettings);
    }

    @Override
    public int getCircuitSlot() {
        return 0;
    }

    @Override
    public int getCircuitSlotX() {
        return 152;
    }

    @Override
    public int getCircuitSlotY() {
        return 62;
    }

    @Override
    public ItemStack getStackInSlot(int aIndex) {
        if (aIndex == getCircuitSlot()) return super.getStackInSlot(aIndex);
        if (mState != State.Blocked && mChannel != null && mRealInventory != null) {
            if (aIndex > 0 && aIndex <= SIZE_INVENTORY) return mRealInventory.stacks[aIndex - 1];
        }
        return null;
    }

    @Override
    public void setInventorySlotContents(int aIndex, ItemStack aStack) {
        if (aIndex == getCircuitSlot()) {
            mInventory[0] = GTUtility.copyAmount(0, aStack);
            markDirty();
        } else if (mState != State.Blocked && mChannel != null && mRealInventory != null) {
            if (aIndex > 0 && aIndex <= SIZE_INVENTORY) {
                mRealInventory.stacks[aIndex - 1] = aStack;
                getWorldSave().markDirty();
            }
        }
    }

    @Override
    public boolean canInsertItem(int aIndex, ItemStack aStack, int ordinalSide) {
        return isValidSlot(aIndex) && aStack != null
            && mChannel != null
            && mRealInventory != null
            && aIndex > getCircuitSlot()
            && aIndex < SIZE_INVENTORY + 1
            && (mRealInventory.stacks[aIndex - 1] == null
                || GTUtility.areStacksEqual(aStack, mRealInventory.stacks[aIndex - 1]))
            && allowPutStack(getBaseMetaTileEntity(), aIndex, ForgeDirection.getOrientation(ordinalSide), aStack);
    }

    @Override
    public boolean allowPutStack(IGregTechTileEntity aBaseMetaTileEntity, int aIndex, ForgeDirection side,
        ItemStack aStack) {
        return side == getBaseMetaTileEntity().getFrontFacing() && aIndex != getCircuitSlot()
            && (mRecipeMap == null || disableFilter || mRecipeMap.containsInput(aStack))
            && (mRealInventory.disableLimited || limitedAllowPutStack(aIndex, aStack));
    }

    @Override
    protected boolean limitedAllowPutStack(int aIndex, ItemStack aStack) {
        for (int i = 0; i < SIZE_INVENTORY; i++)
            if (GTUtility.areStacksEqual(aStack, mRealInventory.stacks[i])) return i == aIndex - 1;
        return mRealInventory.stacks[aIndex - 1] == null;
    }

    @Override
    public boolean canExtractItem(int aIndex, ItemStack aStack, int aSide) {
        return false;
    }

    @Override
    public int getSizeInventory() {
        if (mState != State.Blocked && mChannel != null && mRealInventory != null) return SIZE_INVENTORY + 1;
        return 1;
    }

    @Override
    public void startRecipeProcessing() {
        if (mRealInventory == null) return;
        if (mRealInventory.used) {
            mState = State.Blocked;
        } else {
            mRealInventory.used = true;
            mState = State.Activated;
        }
    }

    @Override
    public CheckRecipeResult endRecipeProcessing(MTEMultiBlockBase controller) {
        if (mState == State.Activated) {
            assert mRealInventory != null;
            mRealInventory.used = false;
        }
        mState = State.Default;
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    @Override
    public void updateSlots() {
        if (mChannel == null || mRealInventory == null) return;
        for (int i = 0; i < mRealInventory.stacks.length; i++) {
            if (mRealInventory.stacks[i] != null
                && (mRealInventory.stacks[i].getItem() == null || mRealInventory.stacks[i].stackSize <= 0))
                mRealInventory.stacks[i] = null;
        }
        if (!mRealInventory.disableSort) fillStacksIntoFirstSlots();
        markDirty();
        getWorldSave().markDirty();
    }

    @Override
    protected void fillStacksIntoFirstSlots() {
        if (mRealInventory == null) return;
        GTUtility.compactInventory(Arrays.asList(mRealInventory.stacks), 0, SIZE_INVENTORY);
    }

    private void dropItems(ItemStack[] aStacks) {
        for (ItemStack stack : aStacks) {
            if (!GTUtility.isStackValid(stack)) continue;
            EntityItem ei = new EntityItem(
                getBaseMetaTileEntity().getWorld(),
                getBaseMetaTileEntity().getOffsetX(getBaseMetaTileEntity().getFrontFacing(), 1) + 0.5,
                getBaseMetaTileEntity().getOffsetY(getBaseMetaTileEntity().getFrontFacing(), 1) + 0.5,
                getBaseMetaTileEntity().getOffsetZ(getBaseMetaTileEntity().getFrontFacing(), 1) + 0.5,
                stack);
            ei.motionX = ei.motionY = ei.motionZ = 0;
            getBaseMetaTileEntity().getWorld()
                .spawnEntityInWorld(ei);
        }
    }

    @Override
    public boolean shouldDropItemAt(int index) {
        // NOTE by this time onBlockDestroyed has already been called, i.e. so ref has already been decremented.
        // so we really should check for ref <= 0 instead of ref <= 1
        return mRealInventory != null && mRealInventory.ref <= 0;
    }

    @Override
    public void onBlockDestroyed() {
        super.onBlockDestroyed();
        if (mRealInventory != null) {
            leaveChannel();
            if (--mRealInventory.ref <= 0) getWorldSave().remove(mChannel);
        }
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        if (mChannel != null) aNBT.setString("channel", mChannel);
        aNBT.setBoolean("private", mPrivate);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        String channel = aNBT.getString("channel");
        if (channel.isEmpty()) channel = null;
        this.mChannel = channel;
        mPrivate = aNBT.getBoolean("private");
    }

    @Override
    public void onFirstTick(IGregTechTileEntity aBaseMetaTileEntity) {
        super.onFirstTick(aBaseMetaTileEntity);
        if (mChannel != null) {
            mRealInventory = getWorldSave().get(getRealChannel());
            handler.set(mRealInventory.stacks);
            joinChannel();
        }
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        if (!getBaseMetaTileEntity().getCoverAtSide(side)
            .isGUIClickable()) return;
        if (aPlayer.isSneaking()) {
            if (this.mRealInventory == null) {
                aPlayer.addChatMessage(new ChatComponentTranslation("ggfab.info.linked_input_bus.no_channel"));
                return;
            }
            if (mRealInventory.disableSort) {
                mRealInventory.disableSort = false;
            } else {
                if (mRealInventory.disableLimited) {
                    mRealInventory.disableLimited = false;
                } else {
                    mRealInventory.disableSort = true;
                    mRealInventory.disableLimited = true;
                }
            }
            GTUtility.sendChatComp(
                aPlayer,
                new ChatComponentTranslation("GT5U.hatch.disableSort." + mRealInventory.disableSort).appendText("   ")
                    .appendSibling(
                        new ChatComponentTranslation("GT5U.hatch.disableLimited." + mRealInventory.disableLimited)));
        } else {
            this.disableFilter = !this.disableFilter;
            GTUtility.sendChatTrans(aPlayer, "GT5U.hatch.disableFilter." + this.disableFilter);
        }
    }

    @Override
    public int getGUIHeight() {
        return 166;
    }

    @Override
    public int getGUIWidth() {
        return 176;
    }

    @Override
    public NBTTagCompound getCopiedData(EntityPlayer player) {
        if (getChannel().isEmpty()) {
            return null;
        }
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("type", COPIED_DATA_IDENTIFIER);
        tag.setString("channel", getChannel());
        tag.setTag("circuit", GTUtility.saveItem(getStackInSlot(getCircuitSlot())));
        if (isPrivate()) {
            tag.setLong(
                "owner1",
                getBaseMetaTileEntity().getOwnerUuid()
                    .getMostSignificantBits());
            tag.setLong(
                "owner2",
                getBaseMetaTileEntity().getOwnerUuid()
                    .getLeastSignificantBits());
        }
        return tag;
    }

    @Override
    public boolean pasteCopiedData(EntityPlayer player, NBTTagCompound nbt) {
        // backwards compat
        if (nbt == null || (!COPIED_DATA_IDENTIFIER.equals(nbt.getString("ggfab.type"))
            && !COPIED_DATA_IDENTIFIER.equals(nbt.getString("type")))) {
            return false;
        }
        ItemStack circuit = GTUtility.loadItem(nbt, "circuit");
        String channel = nbt.getString("channel");
        if (GTUtility.isStackInvalid(circuit)) circuit = null;
        if (channel.isEmpty()) {
            return false;
        } else if (circuit != null && GTUtility.getAllIntegratedCircuits()
            .stream()
            .noneMatch(circuit::isItemEqual)) {
                return false;
            }
        UUID owner = nbt.hasKey("owner1") ? new UUID(nbt.getLong("owner1"), nbt.getLong("owner2")) : null;
        if (owner != null && !owner.equals(getBaseMetaTileEntity().getOwnerUuid())) {
            return false;
        }
        setPrivate(owner != null);
        setChannel(channel);
        setInventorySlotContents(getCircuitSlot(), circuit);
        return true;
    }

    @Override
    public String getCopiedDataIdentifier(EntityPlayer player) {
        return COPIED_DATA_IDENTIFIER;
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer, ForgeDirection side,
        float aX, float aY, float aZ) {
        if (!(aPlayer instanceof EntityPlayerMP))
            return super.onRightclick(aBaseMetaTileEntity, aPlayer, side, aX, aY, aZ);
        ItemStack stick = aPlayer.inventory.getCurrentItem();
        if (!ItemList.Tool_DataStick.isStackEqual(stick, false, true))
            return super.onRightclick(aBaseMetaTileEntity, aPlayer, side, aX, aY, aZ);
        if (!stick.hasTagCompound() || (!COPIED_DATA_IDENTIFIER.equals(stick.stackTagCompound.getString("ggfab.type"))
            && !COPIED_DATA_IDENTIFIER.equals(stick.stackTagCompound.getString("type")))) {
            aPlayer.addChatMessage(new ChatComponentTranslation("ggfab.info.linked_input_bus.no_data"));
            return true;
        }
        ItemStack circuit = GTUtility.loadItem(stick.stackTagCompound, "circuit");
        String channel = stick.stackTagCompound.getString("channel");
        if (GTUtility.isStackInvalid(circuit)) circuit = null;
        if (channel.isEmpty()) {
            aPlayer.addChatMessage(new ChatComponentTranslation("ggfab.info.linked_input_bus.no_data"));
            return true;
        } else if (circuit != null && GTUtility.getAllIntegratedCircuits()
            .stream()
            .noneMatch(circuit::isItemEqual)) {
                aPlayer.addChatMessage(new ChatComponentTranslation("ggfab.info.linked_input_bus.invalid_circuit"));
                return true;
            }
        UUID owner = stick.stackTagCompound.hasKey("owner1")
            ? new UUID(stick.stackTagCompound.getLong("owner1"), stick.stackTagCompound.getLong("owner2"))
            : null;
        if (owner != null && !owner.equals(getBaseMetaTileEntity().getOwnerUuid())) {
            aPlayer.addChatMessage(new ChatComponentTranslation("ggfab.info.linked_input_bus.not_owned"));
            return true;
        }
        setPrivate(owner != null);
        setChannel(channel);
        setInventorySlotContents(getCircuitSlot(), circuit);
        aPlayer.addChatMessage(new ChatComponentTranslation("ggfab.info.linked_input_bus.data_pasted", channel));
        return true;
    }

    @Override
    public void onLeftclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        if (!(aPlayer instanceof EntityPlayerMP)) return;
        ItemStack stick = aPlayer.inventory.getCurrentItem();
        if (!ItemList.Tool_DataStick.isStackEqual(stick, false, true)) return;
        if (getChannel().isEmpty()) {
            aPlayer.addChatMessage(new ChatComponentTranslation("ggfab.info.linked_input_bus.no_channel"));
            return;
        }
        aPlayer.addChatMessage(new ChatComponentTranslation("ggfab.info.linked_input_bus.data_copied", getChannel()));
        DataStickDisplay.write(stick, getCopiedData(aPlayer), "linked_input_bus");
        // abuse the title mechanism here. I assure you it will be fine (tm).
        GTUtility.ItemNBT.setBookTitle(stick, "Channel: " + getChannel());
        if (getBaseMetaTileEntity().getOwnerName() != null)
            GTUtility.ItemNBT.setBookAuthor(stick, getBaseMetaTileEntity().getOwnerName());
    }

    public boolean isPrivate() {
        return mPrivate;
    }

    public void setPrivate(boolean aPrivate) {
        if (aPrivate == mPrivate) return;
        if (getBaseMetaTileEntity().isClientSide()) {
            mPrivate = aPrivate;
            return;
        }
        if (this.mChannel == null) {
            mPrivate = aPrivate;
            return;
        }
        getWorldSave().markDirty();
        leaveChannel();
        if (--this.mRealInventory.ref <= 0) {
            // last referrer, drop inventory
            dropItems(mRealInventory.stacks);
            getWorldSave().remove(getRealChannel());
        }
        mPrivate = aPrivate;
        mRealInventory = getWorldSave().get(getRealChannel());
        this.handler.set(mRealInventory.stacks);
        mRealInventory.ref++;
        joinChannel();
        getWorldSave().markDirty();
    }

    private String getRealChannel() {
        if (mChannel == null) return null;
        if (mPrivate) return getBaseMetaTileEntity().getOwnerUuid() + mChannel;
        return new UUID(0, 0) + mChannel;
    }

    public String getChannel() {
        return mChannel == null ? "" : mChannel;
    }

    public void setChannel(String aChannel) {
        if (aChannel.isEmpty()) aChannel = null;
        if (getBaseMetaTileEntity().isClientSide()) {
            mChannel = aChannel;
            return;
        }
        if (Objects.equals(this.mChannel, aChannel)) return; // noop
        if (this.mChannel != null) {
            leaveChannel();
            if (--this.mRealInventory.ref <= 0) {
                // last referrer, drop inventory
                dropItems(mRealInventory.stacks);
                getWorldSave().remove(getRealChannel());
            }
        }
        if (aChannel == null) {
            this.mChannel = null;
            this.mRealInventory = null;
            this.handler.setFake();
        } else {
            this.mChannel = aChannel;
            this.mRealInventory = getWorldSave().get(getRealChannel());
            this.handler.set(mRealInventory.stacks);
            mRealInventory.ref++;
            joinChannel();
        }
        getWorldSave().markDirty();
    }

    private WorldSave getWorldSave() {
        if (save == null) {
            WorldSave save = (WorldSave) getBaseMetaTileEntity().getWorld()
                .loadItemData(WorldSave.class, "LinkedInputBusses");
            if (save == null) {
                save = new WorldSave("LinkedInputBusses");
                getBaseMetaTileEntity().getWorld()
                    .setItemData(save.mapName, save);
            }
            this.save = save;
        }
        return save;
    }

    public ItemStackHandlerProxy getHandler() {
        return handler;
    }

    private enum State {
        Activated,
        Blocked,
        Default,
    }

    private static class SharedInventory {

        private final ItemStack[] stacks;
        /**
         * Inventory wrapper for ModularUI
         */
        public boolean disableLimited = true;
        public boolean disableSort;
        private boolean used;
        private int ref;
        /** Loaded busses on this channel, so that one can read the crafting icon of another. Not persisted. */
        private final Set<MTELinkedInputBus> busses = Collections
            .newSetFromMap(new WeakHashMap<MTELinkedInputBus, Boolean>());

        public SharedInventory() {
            this.stacks = new ItemStack[SIZE_INVENTORY];
        }

        public SharedInventory(NBTTagCompound tag) {
            this.stacks = new ItemStack[SIZE_INVENTORY];

            for (int i = 0; i < SIZE_INVENTORY; i++) {
                String key = "" + i;
                if (!tag.hasKey(key, Constants.NBT.TAG_COMPOUND)) continue;
                stacks[i] = ItemStack.loadItemStackFromNBT(tag.getCompoundTag(key));
            }

            ref = tag.getInteger("ref");
            disableLimited = tag.getBoolean("dl");
            disableSort = tag.getBoolean("ds");
        }

        public NBTTagCompound save() {
            NBTTagCompound tag = new NBTTagCompound();
            for (int i = 0; i < SIZE_INVENTORY; i++) {
                ItemStack stack = stacks[i];
                if (stack == null) continue;
                tag.setTag("" + i, stack.writeToNBT(new NBTTagCompound()));
            }
            tag.setInteger("ref", ref);
            tag.setBoolean("ds", disableSort);
            tag.setBoolean("dl", disableLimited);
            return tag;
        }
    }

    /// The world's linked input bus channels, with saved item stacks migrated through Postea under the storage id
    /// `gregtech:linkedInputBusses`. The saved root holds one compound per channel, beside Postea's stamps.
    ///
    /// `MapStorage` swallows load exceptions and keeps the half-read table. A table whose migration failed is never
    /// saved, and every read or change of it rethrows the failure.
    public static class WorldSave extends WorldSavedData {

        private final Map<String, SharedInventory> data = new HashMap<>();
        private RuntimeException loadFailure;
        private NBTTagCompound savedStamps;

        public WorldSave(String p_i2141_1_) {
            super(p_i2141_1_);
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            try {
                migrate(tag);
            } catch (RuntimeException e) {
                loadFailure = e;
                throw e;
            }
            savedStamps = CustomDataReplacementManager.savedStamps(tag);
            @SuppressWarnings("unchecked")
            Set<Map.Entry<String, NBTBase>> set = tag.tagMap.entrySet();
            for (Map.Entry<String, NBTBase> e : set) {
                if (e.getValue()
                    .equals(savedStamps)) continue;
                data.put(e.getKey(), new SharedInventory((NBTTagCompound) e.getValue()));
            }
        }

        /// Migrates the saved item stacks through Postea's transformers.
        ///
        /// @deprecated Migration support -- remove for 2.11
        @Deprecated
        private static void migrate(NBTTagCompound tag) {
            CustomDataReplacementManager.transform("gregtech:linkedInputBusses", tag);
        }

        @Override
        public void writeToNBT(NBTTagCompound tag) {
            for (Map.Entry<String, SharedInventory> e : data.entrySet()) {
                if (e.getValue().ref > 0) tag.setTag(
                    e.getKey(),
                    e.getValue()
                        .save());
            }
            CustomDataReplacementManager.stamp(tag, savedStamps);
        }

        @Override
        public boolean isDirty() {
            return loadFailure == null && super.isDirty();
        }

        public SharedInventory get(Object channel) {
            throwIfLoadFailed();
            return data.computeIfAbsent(channel.toString(), k -> new SharedInventory());
        }

        public void remove(Object channel) {
            throwIfLoadFailed();
            data.remove(channel.toString());
            markDirty();
        }

        private void throwIfLoadFailed() {
            if (loadFailure != null) throw loadFailure;
        }
    }

    public static class ItemStackHandlerProxy extends ItemStackHandler {

        private static final ItemStack[] EMPTY = new ItemStack[SIZE_INVENTORY];
        private boolean fake;
        private final Supplier<String> channel;

        public ItemStackHandlerProxy(Supplier<String> channel) {
            super(EMPTY);
            fake = true;
            this.channel = channel;
        }

        public void setFake() {
            set(EMPTY);
            fake = true;
        }

        public boolean isFake() {
            return fake;
        }

        public void set(ItemStack[] stacks) {
            this.stacks = Arrays.asList(stacks);
            fake = false;
        }

        @Override
        public NBTTagCompound serializeNBT() {
            NBTTagCompound tag = super.serializeNBT();
            tag.setBoolean("fake", fake);
            return tag;
        }

        @Override
        public void deserializeNBT(NBTTagCompound nbt) {
            super.deserializeNBT(nbt);
            fake = nbt.getBoolean("fake");
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            if (channel.get()
                .isEmpty() || fake) return null;
            return super.getStackInSlot(slot);
        }
    }

    @Override
    public String[] getDescription() {
        return GTSplit.splitLocalizedFormatted("gt.blockmachines.input_bus_linked.desc", SIZE_INVENTORY);
    }
}
