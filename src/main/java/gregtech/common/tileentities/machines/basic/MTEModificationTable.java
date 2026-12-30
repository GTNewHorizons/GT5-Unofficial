package gregtech.common.tileentities.machines.basic;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.StringJoiner;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.Nullable;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.utils.item.IItemHandler;
import com.cleanroommc.modularui.utils.item.IItemHandlerModifiable;
import com.cleanroommc.modularui.utils.item.LimitingItemStackHandler;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.items.ItemAugment;
import gregtech.api.items.ItemAugmentAbstract;
import gregtech.api.items.ItemAugmentCore;
import gregtech.api.items.ItemAugmentFrame;
import gregtech.api.items.armor.ArmorContext.ArmorContextImpl;
import gregtech.api.items.armor.ArmorState;
import gregtech.api.items.armor.AugmentBuilder.AugmentCategory;
import gregtech.api.items.armor.MechArmorAugmentRegistries.ArmorType;
import gregtech.api.items.armor.MechArmorAugmentRegistries.Augments;
import gregtech.api.items.armor.behaviors.BehaviorName;
import gregtech.api.items.armor.behaviors.IArmorBehavior;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.modularui2.GTGuiTheme;
import gregtech.api.modularui2.GTGuiThemes;
import gregtech.api.render.ISBRWorldContext;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.GTSplit;
import gregtech.api.util.GTUtility;
import gregtech.common.gui.modularui.singleblock.MTEModificationTableGui;
import gregtech.common.items.armor.MechArmorBase;
import gregtech.common.items.armor.MechArmorCosmetics;
import gregtech.common.items.armor.MechArmorStyle;
import gregtech.common.render.IMTERenderer;
import gregtech.common.render.ModificationTableRenderer;
import it.unimi.dsi.fastutil.objects.ObjectIntPair;

@IMetaTileEntity.SkipGenerateDescription
public class MTEModificationTable extends MetaTileEntity implements IMTERenderer {

    public static final int AUGMENT_CATEGORY_COUNT = AugmentCategory.VALUES.length;
    // Update this integer if you add a frame with more slots in a single category than the previous highest
    public static final int LARGEST_FRAME = 5;
    public static final int AUGMENT_SLOTS_COUNT = LARGEST_FRAME * AUGMENT_CATEGORY_COUNT;
    public static final ArmorType[] PIECE_TYPES = ArmorType.values();
    public static final int PIECES = PIECE_TYPES.length;
    public static final int FRAME = 0;
    public static final int CORE = 1;

    private WornArmorHandler armorHandler = new WornArmorHandler(null);
    private final LimitingItemStackHandler partsHandler = new LimitingItemStackHandler(2, 1);
    private final LimitingItemStackHandler augmentsSlotHandler = new LimitingItemStackHandler(AUGMENT_SLOTS_COUNT, 1);

    private final ItemStack[] cachedStacks = new ItemStack[PIECES];
    private final ArmorState[] cachedStates = new ArmorState[PIECES];

    private int selected = ArmorType.Chestplate.ordinal();
    private int installedAugments = 0;
    private @Nullable IntConsumer installListener;
    private EntityPlayer user;

    public MTEModificationTable(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional, 3 + (LARGEST_FRAME * 4));
    }

    public MTEModificationTable(String aName) {
        super(aName, 3 + (LARGEST_FRAME * 4));
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {}

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        if (aNBT.hasKey("armor") && mInventory[0] == null) {
            mInventory[0] = ItemStack.loadItemStackFromNBT(aNBT.getCompoundTag("armor"));
        }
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
    public String[] getDescription() {
        return GTSplit.splitLocalized("gt.blockmachines.modificationtable.desc");
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean active, boolean redstoneLevel) {
        return switch (side) {
            case DOWN -> new ITexture[] { TextureFactory.of(Textures.BlockIcons.MODIFICATION_TABLE_BOTTOM) };
            case UP -> withGlow(
                Textures.BlockIcons.MODIFICATION_TABLE_TOP,
                Textures.BlockIcons.MODIFICATION_TABLE_TOP_GLOW);
            default -> withGlow(
                Textures.BlockIcons.MODIFICATION_TABLE_SIDE,
                Textures.BlockIcons.MODIFICATION_TABLE_SIDE_GLOW);
        };
    }

    private static ITexture[] withGlow(IIconContainer base, IIconContainer glow) {
        return new ITexture[] { TextureFactory.of(base), TextureFactory.builder()
            .addIcon(glow)
            .glow()
            .build() };
    }

    @Override
    public boolean isFacingValid(ForgeDirection facing) {
        return facing.offsetY == 0;
    }

    @Override
    public int getLightOpacity() {
        return 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean renderInWorld(ISBRWorldContext ctx) {
        if (!ctx.canRenderInPass(pass -> pass == 0)) return true;
        ModificationTableRenderer.renderWorld(
            ctx.getBlockAccess(),
            ctx.getX(),
            ctx.getY(),
            ctx.getZ(),
            ctx.getBlock(),
            ctx.getRenderBlocks(),
            getBaseMetaTileEntity().getFrontFacing());
        return true;
    }

    @Override
    public void renderTESR(double x, double y, double z, float timeSinceLastTick) {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        ModificationTableRenderer.render(
            base.getWorld(),
            base.getXCoord(),
            base.getYCoord(),
            base.getZCoord(),
            x,
            y,
            z,
            base.getFrontFacing(),
            timeSinceLastTick);
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox(int x, int y, int z) {
        return AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 2, z + 1);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 2, z + 1);
    }

    @Override
    public boolean canBePlacedAt(World world, int x, int y, int z) {
        return isFree(world, x, y + 1, z)
            && world.checkNoEntityCollision(AxisAlignedBB.getBoundingBox(x, y + 1, z, x + 1, y + 2, z + 1));
    }

    private static boolean isFree(World world, int x, int y, int z) {
        return y < world.getHeight() && world.getBlock(x, y, z)
            .isReplaceable(world, x, y, z);
    }

    @Override
    public void onPostTick(IGregTechTileEntity base, long tick) {
        super.onPostTick(base, tick);
        if (!base.isServerSide() || tick % 20 != 1) return;
        World world = base.getWorld();
        int x = base.getXCoord(), y = base.getYCoord() + 1, z = base.getZCoord();
        if (!isFree(world, x, y, z)) return;
        world.setBlock(x, y, z, GregTechAPI.sBlockModificationTableTop, getTileEntityBaseType(), 3);
    }

    @Override
    public byte getTileEntityBaseType() {
        return 2;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEModificationTable(mName);
    }

    @Override
    protected boolean useMui2() {
        return true;
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        if (aBaseMetaTileEntity.isServerSide() && isInUseByOther(aPlayer)) {
            GTUtility.sendChatTrans(aPlayer, "gt.chat.modificationTable.in_use", user.getDisplayName());
            return true;
        }
        openGui(aPlayer);
        return true;
    }

    @Override
    public void onBlockDestroyed() {
        clearView();
        super.onBlockDestroyed();
    }

    private boolean isInUseByOther(EntityPlayer player) {
        return user != null && user != player
            && !user.isDead
            && user.worldObj == player.worldObj
            && user.openContainer != user.inventoryContainer;
    }

    @Override
    public GTGuiTheme getGuiTheme() {
        return GTGuiThemes.MODIFICATION_TABLE;
    }

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager syncManager, UISettings uiSettings) {
        return new MTEModificationTableGui(this).build(data, syncManager, uiSettings);
    }

    public void openFor(EntityPlayer player, boolean client) {
        armorHandler = new WornArmorHandler(player);
        if (armorHandler.getStackInSlot(selected) == null && firstFilledPiece() >= 0) {
            selected = firstFilledPiece();
        }
        if (client) return;
        user = player;
        displayInstalledAugments();
    }

    public void closeFor(EntityPlayer player) {
        clearView();
        installListener = null;
        if (user == player) user = null;
    }

    public void setInstallListener(@Nullable IntConsumer installListener) {
        this.installListener = installListener;
    }

    public void onArmorChanged(int piece, @Nullable ItemStack newItem, boolean init) {
        if (newItem != null && !init && armorHandler.getStackInSlot(selected) == null) {
            select(piece);
        } else if (newItem == null && !init && piece == selected) {
            int next = firstFilledPiece();
            if (next >= 0) select(next);
            else displayInstalledAugments();
        } else if (piece == selected) {
            displayInstalledAugments();
        }
    }

    public WornArmorHandler getArmorHandler() {
        return armorHandler;
    }

    public IItemHandlerModifiable getPartsHandler() {
        return partsHandler;
    }

    public IItemHandlerModifiable getAugmentsHandler() {
        return augmentsSlotHandler;
    }

    public int getSelected() {
        return selected;
    }

    public int getInstalledAugments() {
        return installedAugments;
    }

    public int getColor(MechArmorCosmetics.Channel channel) {
        ItemStack armor = getArmorStack();
        return armor == null ? MechArmorCosmetics.DEFAULT : MechArmorCosmetics.getColor(armor, channel);
    }

    public void setColor(MechArmorCosmetics.Channel channel, int color, boolean everyPiece) {
        for (int piece : colorTargets(everyPiece)) {
            ItemStack armor = armorHandler.getStackInSlot(piece);
            MechArmorCosmetics.setColor(armor, channel, color);
            setPiece(piece, armor);
        }
    }

    public void resetColors() {
        for (int piece : colorTargets(true)) {
            ItemStack armor = armorHandler.getStackInSlot(piece);
            for (MechArmorCosmetics.Channel channel : MechArmorCosmetics.Channel.VALUES) {
                MechArmorCosmetics.setColor(armor, channel, MechArmorCosmetics.DEFAULT);
            }
            setPiece(piece, armor);
        }
    }

    public boolean hasLights() {
        return PIECE_TYPES[selected] != ArmorType.Helmet || getHelmetStyle() != MechArmorStyle.Helmet.NO_VISOR;
    }

    public boolean areLightsOff() {
        return MechArmorCosmetics.areLightsOff(getArmorStack());
    }

    public void setLightsOff(boolean off, boolean everyPiece) {
        for (int piece : colorTargets(everyPiece)) {
            ItemStack armor = armorHandler.getStackInSlot(piece);
            MechArmorCosmetics.setLightsOff(armor, off);
            setPiece(piece, armor);
        }
    }

    private @Nullable ItemStack getPiece(ArmorType type) {
        return armorHandler.getStackInSlot(type.ordinal());
    }

    public MechArmorStyle.Helmet getHelmetStyle() {
        return MechArmorStyle.getHelmet(getPiece(ArmorType.Helmet));
    }

    public void setHelmetStyle(MechArmorStyle.Helmet style) {
        editPiece(ArmorType.Helmet, armor -> MechArmorStyle.setHelmet(armor, style));
    }

    public MechArmorStyle.Sleeves getSleevesStyle() {
        return MechArmorStyle.getSleeves(getPiece(ArmorType.Chestplate));
    }

    public void setSleevesStyle(MechArmorStyle.Sleeves style) {
        editPiece(ArmorType.Chestplate, armor -> MechArmorStyle.setSleeves(armor, style));
    }

    public boolean hasPart(MechArmorStyle.Part part) {
        return !MechArmorStyle.isPartRemoved(getPiece(part.getArmorType()), part);
    }

    public void togglePart(MechArmorStyle.Part part) {
        editPiece(part.getArmorType(), armor -> MechArmorStyle.setPartRemoved(armor, part, hasPart(part)));
    }

    private void editPiece(ArmorType type, Consumer<ItemStack> edit) {
        ItemStack armor = getPiece(type);
        if (armor == null) return;
        edit.accept(armor);
        setPiece(type.ordinal(), armor);
    }

    private List<Integer> colorTargets(boolean everyPiece) {
        List<Integer> targets = new ArrayList<>();
        for (int piece = 0; piece < PIECES; piece++) {
            if (piece != selected && !everyPiece) continue;
            ArmorState state = cachedState(piece);
            if (state != null && (piece == selected || state.frame != null)) targets.add(piece);
        }
        return targets;
    }

    public boolean hasAugmentSlot(AugmentCategory category, int column) {
        ArmorState state = cachedState(selected);
        if (state == null || state.frame == null || state.core == null) return false;
        return categorySlotCount(state, category) >= column + 1;
    }

    public boolean isHiddenAt(int index) {
        ItemStack stack = augmentsSlotHandler.getStackInSlot(index);
        return stack != null && stack.getItem() instanceof ItemAugment augment
            && MechArmorCosmetics.isHidden(getArmorStack(), augment.augment);
    }

    public void toggleHidden(int index) {
        if (index < 0 || index >= AUGMENT_SLOTS_COUNT) return;
        ItemStack stack = augmentsSlotHandler.getStackInSlot(index);
        ItemStack armor = getArmorStack();
        if (armor == null || stack == null || !(stack.getItem() instanceof ItemAugment item)) return;
        MechArmorCosmetics.setHidden(armor, item.augment, !MechArmorCosmetics.isHidden(armor, item.augment));
        setPiece(selected, armor);
    }

    public void setAllHidden(boolean hidden, boolean everyPiece) {
        for (int piece = 0; piece < PIECES; piece++) {
            if (piece != selected && !everyPiece) continue;
            ArmorState state = cachedState(piece);
            if (state == null || state.augments.isEmpty()) continue;
            ItemStack armor = armorHandler.getStackInSlot(piece);
            for (Augments augment : state.augments.values()) MechArmorCosmetics.setHidden(armor, augment, hidden);
            setPiece(piece, armor);
        }
    }

    public boolean hasFrame() {
        ArmorState state = cachedState(selected);
        return state != null && state.frame != null;
    }

    private int firstFilledPiece() {
        for (int i = 0; i < PIECES; i++) {
            if (armorHandler.getStackInSlot(i) != null) return i;
        }
        return -1;
    }

    public IKey lockedReason(AugmentCategory category) {
        ArmorState state = cachedState(selected);
        if (state == null) return text("error.no_armor");
        if (state.frame == null) return text("error.no_frame");
        if (state.core == null) return text("error.no_core");
        return text("info.locked", MTEModificationTableGui.categoryName(category));
    }

    private static int categorySlotCount(ArmorState state, AugmentCategory category) {
        return switch (category) {
            case Protection -> state.frame.getProtectionSlots();
            case Movement -> state.frame.getMovementSlots();
            case Utility -> state.frame.getUtilitySlots();
            case Prismatic -> state.frame.getPrismaticSlots();
        };
    }

    public @Nullable IKey installProblem(ItemStack stack, AugmentCategory category) {
        if (!(stack.getItem() instanceof ItemAugment augmentItem)) return text("error.not_augment");
        Augments augment = augmentItem.augment;

        if (category != AugmentCategory.Prismatic && augment.getCategory() != category) {
            return text("error.category", MTEModificationTableGui.categoryName(augment.getCategory()));
        }

        ItemStack armorStack = getArmorStack();
        if (armorStack == null || !(armorStack.getItem() instanceof MechArmorBase armorItem)) {
            return text("error.no_armor");
        }

        if (!augment.getAllowedArmorTypes()
            .contains(armorItem.getArmorType())) {
            return IKey.lang("gt.gui.modificationTable.error.armor_type", () -> {
                StringJoiner types = new StringJoiner(", ");
                for (ArmorType type : augment.getAllowedArmorTypes()) {
                    types.add(
                        MTEModificationTableGui.pieceName(type)
                            .get());
                }
                return new Object[] { types.toString() };
            });
        }

        ArmorState state = cachedState(selected);
        if (state == null) return text("error.no_armor");
        if (state.frame == null) return text("error.no_frame");
        if (state.core == null) return text("error.no_core");
        if (state.core.getTier() < augment.getMinimumCore()
            .getTier()) {
            return IKey.lang(
                "gt.gui.modificationTable.error.core_tier",
                () -> new Object[] { augment.getMinimumCore()
                    .getItem(1)
                    .getDisplayName() });
        }

        List<Augments> installed = installedInSlots();
        int count = 0;
        for (Augments other : installed) if (other == augment) count++;
        if (count + 1 > augment.getMaxStack()) return text("error.max", formatNumber(augment.getMaxStack()));

        for (BehaviorName required : augment.getRequiredBehaviors()) {
            if (!state.hasBehavior(required)) return text("error.requires", behaviorName(required));
        }

        Collection<BehaviorName> requiredOr = augment.getRequiredBehaviorsOr();
        if (!requiredOr.isEmpty() && requiredOr.stream()
            .noneMatch(state::hasBehavior)) {
            return IKey.lang("gt.gui.modificationTable.error.requires_any", () -> {
                StringJoiner names = new StringJoiner(", ");
                for (BehaviorName name : requiredOr) {
                    names.add(behaviorName(name).get());
                }
                return new Object[] { names.toString() };
            });
        }

        for (BehaviorName incompatible : augment.getIncompatibleBehaviors()) {
            if (state.hasBehavior(incompatible)) return text("error.incompatible", behaviorName(incompatible));
        }

        for (ItemList incompatible : augment.getIncompatibleAugments()) {
            for (Augments other : installed) {
                if (other.getListItem()
                    .equals(incompatible)) {
                    return IKey.lang(
                        "gt.gui.modificationTable.error.incompatible",
                        () -> new Object[] { incompatible.get(1)
                            .getDisplayName() });
                }
            }
        }

        return null;
    }

    private List<Augments> installedInSlots() {
        List<Augments> installed = new ArrayList<>();
        for (int i = 0; i < AUGMENT_SLOTS_COUNT; i++) {
            ItemStack stack = augmentsSlotHandler.getStackInSlot(i);
            if (stack != null && stack.getItem() instanceof ItemAugment augment) installed.add(augment.augment);
        }
        return installed;
    }

    private static IKey text(String key, Object... args) {
        return IKey.lang("gt.gui.modificationTable." + key, args);
    }

    private static IKey behaviorName(BehaviorName name) {
        return IKey.lang("GT5U.armor.behavior." + name.name());
    }

    public static boolean isPieceFor(ItemStack stack, int piece) {
        return stack != null && stack.getItem() instanceof MechArmorBase armor
            && armor.getArmorType()
                .ordinal() == piece;
    }

    public void select(int piece) {
        if (piece < 0 || piece >= PIECES || piece == selected) return;
        selected = piece;
        if (getBaseMetaTileEntity().isServerSide()) displayInstalledAugments();
    }

    private void setPiece(int piece, @Nullable ItemStack stack) {
        armorHandler.setStackInSlot(piece, stack);
    }

    public void removeEverything(EntityPlayer player) {
        if (getArmorState() == null) return;
        removeAllAugments(player);
        ItemStack core = partsHandler.getStackInSlot(CORE);
        if (core != null) {
            partsHandler.setStackInSlot(CORE, null);
            updateCoreSlot(null);
            GTUtility.addItemToPlayerInventory(player, core);
        }
        ItemStack frame = partsHandler.getStackInSlot(FRAME);
        if (frame != null) {
            partsHandler.setStackInSlot(FRAME, null);
            updateFrameSlot(null);
            GTUtility.addItemToPlayerInventory(player, frame);
        }
        playSound(SoundResource.GTCEU_OP_WRENCH, 1.0F);
    }

    public void removeAllAugments(EntityPlayer player) {
        ArmorState state = getArmorState();
        if (state == null || state.augments.isEmpty()) return;
        for (int i = 0; i < AUGMENT_SLOTS_COUNT; i++) {
            ItemStack augment = augmentsSlotHandler.getStackInSlot(i);
            if (augment == null) continue;
            augmentsSlotHandler.setStackInSlot(i, null);
            GTUtility.addItemToPlayerInventory(player, augment);
        }
        state.augments.values()
            .forEach(this::showAgain);
        state.augments.clear();
        installedAugments = 0;
        setArmorState(state);
        playSound(SoundResource.GTCEU_OP_WRENCH, 1.0F);
    }

    private void playSound(SoundResource sound, float pitch) {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        GTUtility.sendSoundToPlayers(
            base.getWorld(),
            sound,
            0.6F,
            pitch,
            base.getXCoord() + 0.5,
            base.getYCoord() + 0.5,
            base.getZCoord() + 0.5);
    }

    public @Nullable ArmorState cachedState(int piece) {
        ItemStack stack = armorHandler.getStackInSlot(piece);
        if (stack == null) return null;
        if (stack != cachedStacks[piece]) {
            cachedStacks[piece] = stack;
            cachedStates[piece] = ArmorState.load(stack);
        }
        return cachedStates[piece];
    }

    public int augmentCount(int piece) {
        ArmorState state = cachedState(piece);
        return state == null ? 0 : state.augments.size();
    }

    public void updateFrameSlot(ItemStack newItem) {
        ArmorState state = getArmorState();

        if (state == null) return;

        if (newItem != null) {
            if (newItem.getItem() instanceof ItemAugmentFrame itemAugment) {
                state.frame = itemAugment.frame;
            }
        } else {
            state.frame = null;
            ItemStack armor = getArmorStack();
            if (armor != null) MechArmorCosmetics.clear(armor);
        }

        setArmorState(state);
    }

    public void updateCoreSlot(ItemStack newItem) {
        ArmorState state = getArmorState();

        if (state == null) return;

        if (newItem != null) {
            if (newItem.getItem() instanceof ItemAugmentCore itemAugment) {
                state.core = itemAugment.core;

                if (newItem.getTagCompound() != null) {
                    state.charge = newItem.getTagCompound()
                        .getDouble("charge");
                }
            }
        } else {
            state.core = null;
        }

        if (state.core != null) {
            double max = state.core.getChargeMax();

            if (state.charge > max) {
                state.charge = max;
            }
        } else {
            state.charge = 0;
        }

        setArmorState(state);
    }

    public void updateAugmentSlot(ItemStack newItem, AugmentCategory category, int column) {
        ArmorState state = getArmorState();

        if (state == null) return;

        if (newItem != null) {
            if (newItem.getItem() instanceof ItemAugment itemAugment) {
                Augments previous = state.augments.put(ObjectIntPair.of(category, column), itemAugment.augment);
                if (previous != itemAugment.augment) {
                    showAgain(previous);
                    playSound(SoundResource.GTCEU_OP_CLICK, 1.3F);
                    if (installListener != null) installListener.accept(category.ordinal() * LARGEST_FRAME + column);
                }
            }
        } else {
            showAgain(state.augments.remove(ObjectIntPair.of(category, column)));
        }

        installedAugments = state.augments.size();

        setArmorState(state);
    }

    private void showAgain(@Nullable Augments augment) {
        ItemStack armor = getArmorStack();
        if (augment != null && armor != null) MechArmorCosmetics.setHidden(armor, augment, false);
    }

    public @Nullable ItemStack getCoreStack() {
        return partsHandler.getStackInSlot(CORE);
    }

    public @Nullable ItemStack getFrameStack() {
        return partsHandler.getStackInSlot(FRAME);
    }

    public @Nullable ItemStack getArmorStack() {
        return armorHandler.getStackInSlot(selected);
    }

    public ArmorState getArmorState() {
        return getArmorStack() == null ? null : ArmorState.load(getArmorStack());
    }

    private void setArmorState(ArmorState state) {
        ItemStack armorItem = getArmorStack();

        if (armorItem == null) return;

        ArmorContextImpl context = new ArmorContextImpl(armorItem.copy(), state);

        ArmorState.save(context);

        setPiece(selected, context.armorStack);
    }

    private void clearView() {
        for (int i = 0; i < AUGMENT_SLOTS_COUNT; i++) {
            augmentsSlotHandler.setStackInSlot(i, null);
        }
        partsHandler.setStackInSlot(FRAME, null);
        partsHandler.setStackInSlot(CORE, null);
        installedAugments = 0;
    }

    private void displayInstalledAugments() {
        clearView();
        ArmorState state = getArmorState();

        if (state == null) return;

        for (var e : state.augments.entrySet()) {
            int row = e.getKey()
                .left()
                .ordinal();
            int col = e.getKey()
                .rightInt();
            Augments augment = e.getValue();

            augmentsSlotHandler.setStackInSlot(row * LARGEST_FRAME + col, augment.getItem(1));
        }
        installedAugments = state.augments.size();

        if (state.frame != null) {
            partsHandler.setStackInSlot(FRAME, state.frame.getItem(1));
        }

        if (state.core != null) {
            ItemStack core = state.core.getItem(1);

            NBTTagCompound tag = new NBTTagCompound();
            core.setTagCompound(tag);

            tag.setDouble("charge", state.charge);

            partsHandler.setStackInSlot(CORE, core);
        }
    }

    public static class AugmentSlot extends ModularSlot {

        private final MTEModificationTable machine;

        public AugmentSlot(MTEModificationTable machine, int index) {
            super(machine.augmentsSlotHandler, index);
            this.machine = machine;
        }

        @Override
        public boolean canTakeStack(EntityPlayer playerIn) {
            ItemStack myStack = getStack();
            if (myStack == null) return true;
            if (!(myStack.getItem() instanceof ItemAugmentAbstract myAugment)) return true;

            ArmorState state = machine.getArmorState();

            if (state != null) {
                for (Augments augment : state.augments.values()) {
                    for (BehaviorName required : augment.getRequiredBehaviors()) {
                        for (IArmorBehavior provided : myAugment.getPart()
                            .getProvidedBehaviors()) {
                            if (provided.getName() == required) return false;
                        }
                    }
                }
            }

            return true;
        }
    }

    public static class LockingSlot extends ModularSlot {

        public LockingSlot(IItemHandler itemHandler, int index) {
            super(itemHandler, index);
        }

        private BooleanSupplier canTake;

        public LockingSlot setCanTake(BooleanSupplier canTake) {
            this.canTake = canTake;
            return this;
        }

        @Override
        public boolean canTakeStack(EntityPlayer playerIn) {
            return canTake.getAsBoolean();
        }
    }

    public static final class WornArmorHandler implements IItemHandlerModifiable {

        private final @Nullable EntityPlayer player;

        WornArmorHandler(@Nullable EntityPlayer player) {
            this.player = player;
        }

        private int wornSlot(int piece) {
            return PIECES - 1 - piece;
        }

        private @Nullable ItemStack worn(int piece) {
            return player == null ? null : player.inventory.armorInventory[wornSlot(piece)];
        }

        public boolean canHold(int piece) {
            return player != null && (worn(piece) == null || isPieceFor(worn(piece), piece));
        }

        @Override
        public int getSlots() {
            return PIECES;
        }

        @Override
        public @Nullable ItemStack getStackInSlot(int slot) {
            ItemStack stack = worn(slot);
            return isPieceFor(stack, slot) ? stack : null;
        }

        @Override
        public void setStackInSlot(int slot, @Nullable ItemStack stack) {
            if (!canHold(slot) || stack != null && !isPieceFor(stack, slot)) return;
            ItemStack previous = worn(slot);
            player.inventory.armorInventory[wornSlot(slot)] = stack;
            player.inventory.markDirty();
            refreshBehaviors(previous, stack);
        }

        private void refreshBehaviors(@Nullable ItemStack previous, @Nullable ItemStack stack) {
            if (player.worldObj.isRemote || previous == null || stack == null || !previous.isItemEqual(stack)) return;
            if (!(previous.getItem() instanceof MechArmorBase armor)) return;
            ArmorState before = ArmorState.load(previous);
            ArmorState after = ArmorState.load(stack);
            if (before != null && after != null
                && before.behaviors.keySet()
                    .equals(after.behaviors.keySet()))
                return;
            armor.onArmorUnequip(player.worldObj, player, previous);
            armor.onArmorEquip(player.worldObj, player, stack);
        }

        @Override
        public @Nullable ItemStack insertItem(int slot, @Nullable ItemStack stack, boolean simulate) {
            if (stack == null || !isPieceFor(stack, slot) || !canHold(slot) || worn(slot) != null) return stack;
            if (!simulate) {
                ItemStack copy = stack.copy();
                copy.stackSize = 1;
                setStackInSlot(slot, copy);
            }
            if (stack.stackSize <= 1) return null;
            ItemStack rest = stack.copy();
            rest.stackSize--;
            return rest;
        }

        @Override
        public @Nullable ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack stack = getStackInSlot(slot);
            if (stack == null || amount <= 0) return null;
            if (!simulate) setStackInSlot(slot, null);
            return stack;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, @Nullable ItemStack stack) {
            return isPieceFor(stack, slot) && canHold(slot);
        }
    }
}
