package gregtech.common.tileentities.machines.basic;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.StringJoiner;
import java.util.function.BooleanSupplier;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.Nullable;

import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.DynamicDrawable;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.network.NetworkUtils;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.utils.item.IItemHandler;
import com.cleanroommc.modularui.utils.item.LimitingItemStackHandler;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.InteractionSyncHandler;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.SlotGroupWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;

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
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.modularui2.GTGuis;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.GTUtility;
import gregtech.common.items.armor.MechArmorBase;
import it.unimi.dsi.fastutil.objects.ObjectIntPair;

public class MTEModificationTable extends MetaTileEntity {

    public static final int AUGMENT_CATEGORY_COUNT = AugmentCategory.VALUES.length;
    // Update this integer if you add a frame with more slots in a single category than the previous highest
    public static final int LARGEST_FRAME = 5;
    private static final int AUGMENT_SLOTS_COUNT = LARGEST_FRAME * AUGMENT_CATEGORY_COUNT;
    private static final ArmorType[] PIECE_TYPES = ArmorType.values();
    private static final int PIECES = PIECE_TYPES.length;
    private static final int FRAME = 0;
    private static final int CORE = 1;
    private static final IDrawable INVALID_SLOT = new Rectangle().setColor(0x70E03030);
    private static final IDrawable ARROW_DIM = new Rectangle().setColor(0xFF0E5A3E);
    private static final IDrawable ARROW_LIT = new Rectangle().setColor(0xFF02DE8E);
    private static final IDrawable VALID_SLOT = new Rectangle().setColor(0x5002DE8E);
    private static final IDrawable CONNECTOR = new Rectangle().setColor(0xFF02DE8E);
    private static final long FLASH_MILLIS = 350;
    private static final IDrawable[] FLASH = new IDrawable[6];

    static {
        for (int i = 0; i < FLASH.length; i++) {
            int alpha = 0xA0 * (FLASH.length - i) / FLASH.length;
            FLASH[i] = new Rectangle().setColor(alpha << 24 | 0x02DE8E);
        }
    }

    private final LimitingItemStackHandler armorHandler = new LimitingItemStackHandler(PIECES, 1);
    private final LimitingItemStackHandler partsHandler = new LimitingItemStackHandler(2, 1);
    private final LimitingItemStackHandler augmentsSlotHandler = new LimitingItemStackHandler(AUGMENT_SLOTS_COUNT, 1);

    private final ItemStack[] cachedStacks = new ItemStack[PIECES];
    private final ArmorState[] cachedStates = new ArmorState[PIECES];

    private int selected = ArmorType.Chestplate.ordinal();
    private int installedAugments = 0;
    private int flashToken = 0;
    private final long[] flashStart = new long[AUGMENT_SLOTS_COUNT];
    private EntityPlayer user;

    public MTEModificationTable(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional, 3 + (LARGEST_FRAME * 4));
    }

    public MTEModificationTable(String aName) {
        super(aName, 3 + (LARGEST_FRAME * 4));
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        for (int i = 0; i < PIECES; i++) {
            ItemStack armor = armorHandler.getStackInSlot(i);
            if (armor != null) aNBT.setTag("armor" + i, armor.writeToNBT(new NBTTagCompound()));
        }
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        for (int i = 0; i < PIECES; i++) {
            if (aNBT.hasKey("armor" + i)) {
                setPiece(i, ItemStack.loadItemStackFromNBT(aNBT.getCompoundTag("armor" + i)));
            }
        }
        if (aNBT.hasKey("armor")) {
            ItemStack legacy = ItemStack.loadItemStackFromNBT(aNBT.getCompoundTag("armor"));
            if (legacy != null && legacy.getItem() instanceof MechArmorBase armor) {
                setPiece(
                    armor.getArmorType()
                        .ordinal(),
                    legacy);
            }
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
        return new String[] { EnumChatFormatting.AQUA + "Modifies Modular Mechanisms",
            "Can be used to alter Mechanical Armor", "Insert armor, then frame, then energy core, then augments",
            "Remove all augments before removing frame or core" };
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
            aPlayer.addChatComponentMessage(
                new ChatComponentTranslation("GT5U.modification_table.in_use", user.getDisplayName()));
            return true;
        }
        openGui(aPlayer);
        return true;
    }

    @Override
    public void onBlockDestroyed() {
        for (int i = 0; i < PIECES; i++) armorHandler.setStackInSlot(i, null);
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
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager syncManager, UISettings uiSettings) {
        ModularPanel panel = GTGuis.mteTemplatePanelBuilder(this, data, syncManager, uiSettings)
            .setWidth(260)
            .setHeight(206)
            .doesAddTitle(false)
            .doesBindPlayerInventory(false)
            .build()
            .background(GTGuiTextures.MODIFICATION_TABLE_BACKGROUND);
        panel.child(
            new TextWidget<>(IKey.dynamic(this::getLocalName)).color(0xFF02DE8E)
                .shadow(false)
                .pos(8, 6));
        for (int x : new int[] { 44, 214 }) {
            panel.child(
                new Widget<>().pos(x, 120)
                    .size(2, 76)
                    .background(ARROW_DIM));
            panel.child(
                new Widget<>().pos(x, 120)
                    .size(2, 4)
                    .background(ARROW_LIT));
            panel.child(
                new Widget<>().pos(x, 192)
                    .size(2, 4)
                    .background(ARROW_LIT));
        }
        panel.child(
            SlotGroupWidget
                .playerInventory(10, true, (index, slot) -> slot.background(GTGuiTextures.MODIFICATION_TABLE_SLOT)));

        EntityPlayer player = data.getPlayer();
        if (!data.isClient()) user = player;
        syncManager.addCloseListener(closing -> {
            if (NetworkUtils.isClient(closing)) return;
            for (int i = 0; i < PIECES; i++) {
                ItemStack armor = armorHandler.getStackInSlot(i);
                if (armor == null) continue;
                setPiece(i, null);
                giveToPlayer(closing, armor);
            }
            clearView();
            if (closing instanceof EntityPlayerMP playerMP) {
                playerMP.sendContainerToPlayer(playerMP.inventoryContainer);
            }
            if (user == closing) user = null;
        });

        IntSyncValue selectedSync = new IntSyncValue(() -> selected, this::select).allowC2S();
        syncManager.syncValue("selected", selectedSync);
        if (!data.isClient()) flashToken = 0;
        syncManager.syncValue(
            "flash",
            new IntSyncValue(
                () -> flashToken,
                token -> { if (token != 0) flashStart[token & 31] = System.currentTimeMillis(); }));

        syncManager.registerSlotGroup("armor", PIECES, 130);
        syncManager.registerSlotGroup("parts", 2, 135);
        for (AugmentCategory category : AugmentCategory.VALUES) {
            syncManager.registerSlotGroup("augment" + category.name(), LARGEST_FRAME, 140 + category.ordinal());
        }

        panel.child(inset(6, 18, 46, 92));
        panel.child(inset(54, 18, 90, 92));
        panel.child(inset(146, 18, 108, 92));

        for (int piece = 0; piece < PIECES; piece++) {
            addPieceRow(panel, selectedSync, piece);
        }

        addSelectedPieceDetails(panel, player);

        for (AugmentCategory category : AugmentCategory.VALUES) {
            int row = category.ordinal();
            panel.child(
                new Widget<>().pos(150, 23 + row * 21)
                    .size(4, 16)
                    .background(categoryTab(category))
                    .tooltip(tooltip -> tooltip.addLine(tableText("category." + category.name()))));
            for (int column = 0; column < LARGEST_FRAME; column++) {
                int x = 157 + column * 19;
                int y = 22 + row * 21;
                panel.child(
                    new Widget<>().pos(x, y)
                        .size(18, 18)
                        .background(GTGuiTextures.MODIFICATION_TABLE_SLOT_LOCKED)
                        .tooltipAutoUpdate(true)
                        .tooltipDynamic(tooltip -> tooltip.addLine(EnumChatFormatting.GRAY + lockedReason(category))));
                panel.child(buildAugmentSlot(player, category, column).pos(x, y));
            }
        }

        return panel;
    }

    private static Widget<?> inset(int x, int y, int width, int height) {
        return new Widget<>().pos(x, y)
            .size(width, height)
            .background(GTGuiTextures.MODIFICATION_TABLE_INSET);
    }

    private void addPieceRow(ModularPanel panel, IntSyncValue selectedSync, int piece) {
        ArmorType type = PIECE_TYPES[piece];
        int y = 22 + piece * 22;

        panel.child(
            new Widget<>().pos(48, y + 8)
                .size(8, 2)
                .background(CONNECTOR)
                .setEnabledIf(widget -> selected == piece));

        panel.child(
            new Widget<>().pos(8, y - 2)
                .size(22, 22)
                .background(
                    new DynamicDrawable(() -> selected == piece ? GTGuiTextures.MODIFICATION_TABLE_SELECTED : null)));

        panel.child(
            new ItemSlot().slot(
                new ModularSlot(armorHandler, piece).slotGroup("armor")
                    .filter(stack -> isPieceFor(stack, piece))
                    .changeListener((newItem, onlyAmountChanged, client, init) -> {
                        if (client) return;
                        mInventory[piece] = newItem;
                        if (newItem != null && !init && armorHandler.getStackInSlot(selected) == null) {
                            select(piece);
                        } else if (piece == selected) {
                            displayInstalledAugments();
                        }
                    }))
                .pos(10, y)
                .background(
                    GTGuiTextures.MODIFICATION_TABLE_SLOT_ARMOR,
                    whenEmpty(
                        armorHandler,
                        piece,
                        emptyArmorIcon(type).asIcon()
                            .size(16, 16))));

        panel.child(
            new ButtonWidget<>().pos(30, y)
                .size(18, 18)
                .background(
                    new DynamicDrawable(
                        () -> selected == piece ? GTGuiTextures.MODIFICATION_TABLE_BUTTON_SELECTED
                            : GTGuiTextures.MODIFICATION_TABLE_BUTTON))
                .hoverBackground(GTGuiTextures.MODIFICATION_TABLE_BUTTON_HOVER)
                .overlay(
                    IKey.dynamic(() -> Integer.toString(augmentCount(piece)))
                        .color(0xFFA0B4CC))
                .onMousePressed(mouseButton -> {
                    selectedSync.setIntValue(piece, true, true);
                    return true;
                })
                .tooltipAutoUpdate(true)
                .tooltipDynamic(tooltip -> {
                    tooltip.addLine(tableText("piece." + type.name()));
                    if (armorHandler.getStackInSlot(piece) == null) {
                        tooltip.addLine(EnumChatFormatting.GRAY + tableText("empty"));
                        return;
                    }
                    tooltip.addLine(EnumChatFormatting.GRAY + tableText("augments", augmentCount(piece)));
                }));
    }

    private void addSelectedPieceDetails(ModularPanel panel, EntityPlayer player) {
        panel.child(
            new TextWidget<>(IKey.dynamic(() -> tableText("piece." + PIECE_TYPES[selected].name()))).color(0xFF02DE8E)
                .shadow(false)
                .alignment(Alignment.Center)
                .pos(56, 23)
                .size(86, 9));
        panel.child(
            new Widget<>().pos(56, 34)
                .size(86, 1)
                .background(new Rectangle().setColor(0xFF262A33)));

        panel.child(
            new TextWidget<>(
                IKey.dynamic(
                    () -> tableText("insert", tableText("piece." + PIECE_TYPES[selected].name()).toLowerCase())))
                        .color(0xFF56607A)
                        .shadow(false)
                        .alignment(Alignment.Center)
                        .setEnabledIf(widget -> getArmorStack() == null)
                        .pos(56, 44)
                        .size(86, 20));

        int[][] trace = { { 93, 48, 7, 2 }, { 100, 46, 1, 6 }, { 101, 47, 1, 4 }, { 102, 48, 1, 2 } };
        IDrawable arrow = new DynamicDrawable(() -> getFrameStack() != null ? ARROW_LIT : ARROW_DIM);
        for (int[] part : trace) {
            panel.child(
                new Widget<>().pos(part[0], part[1])
                    .size(part[2], part[3])
                    .background(arrow)
                    .setEnabledIf(widget -> getArmorStack() != null));
        }

        panel.child(
            new TextWidget<>(IKey.lang("GT5U.modification_table.frame")).color(0xFF6E7890)
                .shadow(false)
                .alignment(Alignment.Center)
                .setEnabledIf(widget -> getArmorStack() != null)
                .pos(57, 63)
                .size(36, 9));
        panel.child(
            new ItemSlot()
                .slot(
                    new AccessModifiableModularSlot(partsHandler, FRAME)
                        .setCanTake(() -> installedAugments == 0 && getCoreStack() == null)
                        .slotGroup("parts")
                        .filter(stack -> stack.getItem() instanceof ItemAugmentFrame)
                        .changeListener((newItem, onlyAmountChanged, client, init) -> updateFrameSlot(newItem)))
                .pos(66, 40)
                .setEnabledIf(slot -> getArmorStack() != null)
                .background(
                    GTGuiTextures.MODIFICATION_TABLE_SLOT,
                    whenEmpty(
                        partsHandler,
                        FRAME,
                        GTGuiTextures.MODIFICATION_TABLE_ICON_FRAME.asIcon()
                            .size(16, 16))));

        panel.child(
            new TextWidget<>(IKey.lang("GT5U.modification_table.core")).color(0xFF6E7890)
                .shadow(false)
                .alignment(Alignment.Center)
                .setEnabledIf(widget -> getArmorStack() != null)
                .pos(103, 63)
                .size(36, 9));
        panel.child(
            new Widget<>().pos(112, 40)
                .size(18, 18)
                .background(GTGuiTextures.MODIFICATION_TABLE_SLOT_LOCKED)
                .setEnabledIf(widget -> getArmorStack() != null && getFrameStack() == null)
                .tooltip(tooltip -> tooltip.addLine(EnumChatFormatting.GRAY + tableText("err.no_frame"))));
        panel.child(
            new ItemSlot()
                .slot(
                    new AccessModifiableModularSlot(partsHandler, CORE).setCanTake(() -> installedAugments == 0)
                        .slotGroup("parts")
                        .filter(stack -> stack.getItem() instanceof ItemAugmentCore)
                        .changeListener((newItem, onlyAmountChanged, client, init) -> updateCoreSlot(newItem)))
                .pos(112, 40)
                .setEnabledIf(slot -> getArmorStack() != null && getFrameStack() != null)
                .background(
                    GTGuiTextures.MODIFICATION_TABLE_SLOT,
                    whenEmpty(
                        partsHandler,
                        CORE,
                        GTGuiTextures.MODIFICATION_TABLE_ICON_CORE.asIcon()
                            .size(16, 16))));

        panel.child(
            new ButtonWidget<>().pos(74, 84)
                .size(22, 18)
                .background(GTGuiTextures.MODIFICATION_TABLE_BUTTON)
                .hoverBackground(GTGuiTextures.MODIFICATION_TABLE_BUTTON_HOVER)
                .overlay(
                    GTGuiTextures.MODIFICATION_TABLE_ICON_SWAP.asIcon()
                        .size(12, 12))
                .syncHandler(
                    new InteractionSyncHandler()
                        .setOnMousePressed(mouse -> { if (!mouse.isClient()) swapWithWorn(player); }))
                .tooltip(tooltip -> tooltip.addLine(tableText("swap"))));

        panel.child(
            new ButtonWidget<>().pos(102, 84)
                .size(22, 18)
                .background(GTGuiTextures.MODIFICATION_TABLE_BUTTON)
                .hoverBackground(GTGuiTextures.MODIFICATION_TABLE_BUTTON_HOVER)
                .overlay(
                    GTGuiTextures.MODIFICATION_TABLE_ICON_EJECT.asIcon()
                        .size(12, 12))
                .syncHandler(
                    new InteractionSyncHandler()
                        .setOnMousePressed(mouse -> { if (!mouse.isClient()) removeAllAugments(player); }))
                .tooltip(tooltip -> tooltip.addLine(tableText("remove_all"))));
    }

    private static IDrawable whenEmpty(IItemHandler handler, int slot, IDrawable icon) {
        return new DynamicDrawable(() -> handler.getStackInSlot(slot) == null ? icon : null);
    }

    private static IDrawable emptyArmorIcon(ArmorType type) {
        return switch (type) {
            case Helmet -> GTGuiTextures.MODIFICATION_TABLE_EMPTY_HELMET;
            case Chestplate -> GTGuiTextures.MODIFICATION_TABLE_EMPTY_CHESTPLATE;
            case Leggings -> GTGuiTextures.MODIFICATION_TABLE_EMPTY_LEGGINGS;
            case Boots -> GTGuiTextures.MODIFICATION_TABLE_EMPTY_BOOTS;
        };
    }

    private static IDrawable categoryTab(AugmentCategory category) {
        return switch (category) {
            case Protection -> new Rectangle().setColor(0xFFD9A630);
            case Movement -> new Rectangle().setColor(0xFF4FC95A);
            case Utility -> new Rectangle().setColor(0xFFA368E0);
            case Prismatic -> new Rectangle().setColor(0xFFE05050, 0xFF3FA0F0, 0xFFD9D040, 0xFFA368E0);
        };
    }

    private static IDrawable categorySlot(AugmentCategory category) {
        return switch (category) {
            case Protection -> GTGuiTextures.MODIFICATION_TABLE_SLOT_PROTECTION;
            case Movement -> GTGuiTextures.MODIFICATION_TABLE_SLOT_MOVEMENT;
            case Utility -> GTGuiTextures.MODIFICATION_TABLE_SLOT_UTILITY;
            case Prismatic -> GTGuiTextures.MODIFICATION_TABLE_SLOT_PRISMATIC;
        };
    }

    private ItemSlot buildAugmentSlot(EntityPlayer player, AugmentCategory category, int column) {
        int index = column + LARGEST_FRAME * category.ordinal();

        return new ItemSlot().slot(
            new AugmentSlot(augmentsSlotHandler, index).slotGroup("augment" + category.name())
                .filter(stack -> installProblem(stack, category) == null)
                .changeListener(
                    (newItem, onlyAmountChanged, client, init) -> updateAugmentSlot(newItem, category, column)))
            .setEnabledIf(slot -> {
                ArmorState state = cachedState(selected);
                if (state == null || state.frame == null || state.core == null) return false;
                return categorySlotCount(state, category) >= column + 1;
            })
            .background(categorySlot(category))
            .overlay(new DynamicDrawable(() -> {
                long elapsed = System.currentTimeMillis() - flashStart[index];
                if (elapsed >= 0 && elapsed < FLASH_MILLIS) {
                    return FLASH[(int) (elapsed * FLASH.length / FLASH_MILLIS)];
                }
                ItemStack held = heldAugment(player);
                if (held == null || augmentsSlotHandler.getStackInSlot(index) != null) return null;
                return installProblem(held, category) != null ? INVALID_SLOT : VALID_SLOT;
            }))
            .tooltipAutoUpdate(true)
            .tooltipDynamic(tooltip -> {
                ItemStack held = heldAugment(player);
                if (held == null) return;
                String problem = installProblem(held, category);
                if (problem != null) tooltip.addLine(EnumChatFormatting.RED + problem);
            });
    }

    private static @Nullable ItemStack heldAugment(EntityPlayer player) {
        ItemStack held = player.inventory.getItemStack();
        return held != null && held.getItem() instanceof ItemAugment ? held : null;
    }

    private String lockedReason(AugmentCategory category) {
        ArmorState state = cachedState(selected);
        if (state == null) return tableText("err.no_armor");
        if (state.frame == null) return tableText("err.no_frame");
        if (state.core == null) return tableText("err.no_core");
        return tableText("locked", tableText("category." + category.name()));
    }

    private static int categorySlotCount(ArmorState state, AugmentCategory category) {
        return switch (category) {
            case Protection -> state.frame.getProtectionSlots();
            case Movement -> state.frame.getMovementSlots();
            case Utility -> state.frame.getUtilitySlots();
            case Prismatic -> state.frame.getPrismaticSlots();
        };
    }

    private @Nullable String installProblem(ItemStack stack, AugmentCategory category) {
        if (!(stack.getItem() instanceof ItemAugment augmentItem)) return tableText("err.not_augment");
        Augments augment = augmentItem.augment;

        if (category != AugmentCategory.Prismatic && augment.getCategory() != category) {
            return tableText(
                "err.category",
                tableText(
                    "category." + augment.getCategory()
                        .name()));
        }

        ItemStack armorStack = getArmorStack();
        if (armorStack == null || !(armorStack.getItem() instanceof MechArmorBase armorItem)) {
            return tableText("err.no_armor");
        }

        if (!augment.getAllowedArmorTypes()
            .contains(armorItem.getArmorType())) {
            StringJoiner types = new StringJoiner(", ");
            for (ArmorType type : augment.getAllowedArmorTypes()) types.add(tableText("piece." + type.name()));
            return tableText("err.armor_type", types.toString());
        }

        ArmorState state = cachedState(selected);
        if (state == null) return tableText("err.no_armor");
        if (state.frame == null) return tableText("err.no_frame");
        if (state.core == null) return tableText("err.no_core");
        if (state.core.getTier() < augment.getMinimumCore()
            .getTier()) {
            return tableText(
                "err.core_tier",
                augment.getMinimumCore()
                    .getItem(1)
                    .getDisplayName());
        }

        List<Augments> installed = installedInSlots();
        int count = 0;
        for (Augments other : installed) if (other == augment) count++;
        if (count + 1 > augment.getMaxStack()) return tableText("err.max", augment.getMaxStack());

        for (BehaviorName required : augment.getRequiredBehaviors()) {
            if (!state.hasBehavior(required)) return tableText("err.requires", behaviorName(required));
        }

        Collection<BehaviorName> requiredOr = augment.getRequiredBehaviorsOr();
        if (!requiredOr.isEmpty() && requiredOr.stream()
            .noneMatch(state::hasBehavior)) {
            StringJoiner names = new StringJoiner(", ");
            for (BehaviorName name : requiredOr) names.add(behaviorName(name));
            return tableText("err.requires_any", names.toString());
        }

        for (BehaviorName incompatible : augment.getIncompatibleBehaviors()) {
            if (state.hasBehavior(incompatible)) return tableText("err.incompatible", behaviorName(incompatible));
        }

        for (ItemList incompatible : augment.getIncompatibleAugments()) {
            for (Augments other : installed) {
                if (other.getListItem()
                    .equals(incompatible)) {
                    return tableText(
                        "err.incompatible",
                        incompatible.get(1)
                            .getDisplayName());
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

    private static String tableText(String key, Object... args) {
        return StatCollector.translateToLocalFormatted("GT5U.modification_table." + key, args);
    }

    private static String behaviorName(BehaviorName name) {
        return StatCollector.translateToLocal("GT5U.armor.behavior." + name.name());
    }

    private static boolean isPieceFor(ItemStack stack, int piece) {
        return stack != null && stack.getItem() instanceof MechArmorBase armor
            && armor.getArmorType()
                .ordinal() == piece;
    }

    private void select(int piece) {
        if (piece < 0 || piece >= PIECES || piece == selected) return;
        selected = piece;
        if (getBaseMetaTileEntity().isServerSide()) displayInstalledAugments();
    }

    private void setPiece(int piece, @Nullable ItemStack stack) {
        armorHandler.setStackInSlot(piece, stack);
        mInventory[piece] = stack;
    }

    private void swapWithWorn(EntityPlayer player) {
        boolean changed = false;
        for (int piece = 0; piece < PIECES; piece++) {
            int wornSlot = PIECES - 1 - piece;
            ItemStack worn = player.inventory.armorInventory[wornSlot];
            ItemStack stored = armorHandler.getStackInSlot(piece);
            if (worn == null && stored == null) continue;
            if (worn != null && !isPieceFor(worn, piece)) {
                if (stored == null || !player.inventory.addItemStackToInventory(worn)) continue;
                worn = null;
            }
            player.inventory.armorInventory[wornSlot] = stored;
            setPiece(piece, worn);
            changed = true;
        }
        if (!changed) return;
        if (armorHandler.getStackInSlot(selected) == null) {
            for (int piece = 0; piece < PIECES; piece++) {
                if (armorHandler.getStackInSlot(piece) != null) {
                    selected = piece;
                    break;
                }
            }
        }
        displayInstalledAugments();
        player.inventory.markDirty();
        if (player instanceof EntityPlayerMP playerMP) {
            playerMP.sendContainerToPlayer(playerMP.inventoryContainer);
            playerMP.openContainer.detectAndSendChanges();
        }
        playSound(SoundResource.GTCEU_OP_SCREWDRIVER, 1.0F);
    }

    private void removeAllAugments(EntityPlayer player) {
        ArmorState state = getArmorState();
        if (state == null || state.augments.isEmpty()) return;
        for (int i = 0; i < AUGMENT_SLOTS_COUNT; i++) {
            ItemStack augment = augmentsSlotHandler.getStackInSlot(i);
            if (augment == null) continue;
            augmentsSlotHandler.setStackInSlot(i, null);
            giveToPlayer(player, augment);
        }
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

    private static void giveToPlayer(EntityPlayer player, ItemStack stack) {
        if (!player.inventory.addItemStackToInventory(stack)) {
            player.dropPlayerItemWithRandomChoice(stack, false);
        }
    }

    private @Nullable ArmorState cachedState(int piece) {
        ItemStack stack = armorHandler.getStackInSlot(piece);
        if (stack == null) return null;
        if (stack != cachedStacks[piece]) {
            cachedStacks[piece] = stack;
            cachedStates[piece] = ArmorState.load(stack);
        }
        return cachedStates[piece];
    }

    private int augmentCount(int piece) {
        ArmorState state = cachedState(piece);
        return state == null ? 0 : state.augments.size();
    }

    private void updateFrameSlot(ItemStack newItem) {
        ArmorState state = getArmorState();

        if (state == null) return;

        if (newItem != null) {
            if (newItem.getItem() instanceof ItemAugmentFrame itemAugment) {
                state.frame = itemAugment.frame;
            }
        } else {
            state.frame = null;
        }

        setArmorState(state);
    }

    private void updateCoreSlot(ItemStack newItem) {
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

    private void updateAugmentSlot(ItemStack newItem, AugmentCategory category, int column) {
        ArmorState state = getArmorState();

        if (state == null) return;

        if (newItem != null) {
            if (newItem.getItem() instanceof ItemAugment itemAugment) {
                Augments previous = state.augments.put(ObjectIntPair.of(category, column), itemAugment.augment);
                if (previous != itemAugment.augment) {
                    playSound(SoundResource.GTCEU_OP_CLICK, 1.3F);
                    flashToken = ((flashToken >>> 5) + 1) << 5 | (category.ordinal() * LARGEST_FRAME + column);
                }
            }
        } else {
            state.augments.remove(ObjectIntPair.of(category, column));
        }

        installedAugments = state.augments.size();

        setArmorState(state);
    }

    private @Nullable ItemStack getCoreStack() {
        return partsHandler.getStackInSlot(CORE);
    }

    private @Nullable ItemStack getFrameStack() {
        return partsHandler.getStackInSlot(FRAME);
    }

    private @Nullable ItemStack getArmorStack() {
        return armorHandler.getStackInSlot(selected);
    }

    private ArmorState getArmorState() {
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

    private class AugmentSlot extends ModularSlot {

        public AugmentSlot(IItemHandler itemHandler, int index) {
            super(itemHandler, index);
        }

        @Override
        public boolean canTakeStack(EntityPlayer playerIn) {
            ItemStack myStack = getStack();
            if (myStack == null) return true;
            if (!(myStack.getItem() instanceof ItemAugmentAbstract myAugment)) return true;

            ArmorState state = MTEModificationTable.this.getArmorState();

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

    private static class AccessModifiableModularSlot extends ModularSlot {

        public AccessModifiableModularSlot(IItemHandler itemHandler, int index) {
            super(itemHandler, index);
        }

        private BooleanSupplier canTake;

        public AccessModifiableModularSlot setCanTake(BooleanSupplier canTake) {
            this.canTake = canTake;
            return this;
        }

        @Override
        public boolean canTakeStack(EntityPlayer playerIn) {
            return canTake.getAsBoolean();
        }
    }
}
