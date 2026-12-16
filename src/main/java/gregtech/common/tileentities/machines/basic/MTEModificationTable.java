package gregtech.common.tileentities.machines.basic;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.cleanroommc.modularui.api.GuiAxis;
import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.drawable.DynamicDrawable;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.drawable.HueBar;
import com.cleanroommc.modularui.drawable.Icon;
import com.cleanroommc.modularui.drawable.ItemDrawable;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.network.NetworkUtils;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.utils.Color;
import com.cleanroommc.modularui.utils.item.IItemHandler;
import com.cleanroommc.modularui.utils.item.IItemHandlerModifiable;
import com.cleanroommc.modularui.utils.item.LimitingItemStackHandler;
import com.cleanroommc.modularui.value.BoolValue;
import com.cleanroommc.modularui.value.DoubleValue;
import com.cleanroommc.modularui.value.StringValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.InteractionSyncHandler;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.SliderWidget;
import com.cleanroommc.modularui.widgets.SlotGroupWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.cleanroommc.modularui.widgets.ToggleButton;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import com.gtnewhorizon.gtnhlib.color.ColorResource;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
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
import gregtech.api.modularui2.GTGuiTheme;
import gregtech.api.modularui2.GTGuiThemes;
import gregtech.api.modularui2.GTGuis;
import gregtech.api.modularui2.GTWidgetThemes;
import gregtech.api.render.ISBRWorldContext;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.ColorUtils;
import gregtech.api.util.GTUtility;
import gregtech.common.items.armor.MechArmorBase;
import gregtech.common.items.armor.MechArmorCosmetics;
import gregtech.common.items.armor.MechArmorStyle;
import gregtech.common.render.IMTERenderer;
import gregtech.common.render.ModificationTableRenderer;
import it.unimi.dsi.fastutil.objects.ObjectIntPair;

public class MTEModificationTable extends MetaTileEntity implements IMTERenderer {

    public static final int AUGMENT_CATEGORY_COUNT = AugmentCategory.VALUES.length;
    // Update this integer if you add a frame with more slots in a single category than the previous highest
    public static final int LARGEST_FRAME = 5;
    private static final int AUGMENT_SLOTS_COUNT = LARGEST_FRAME * AUGMENT_CATEGORY_COUNT;
    private static final ArmorType[] PIECE_TYPES = ArmorType.values();
    private static final int PIECES = PIECE_TYPES.length;
    private static final int FRAME = 0;
    private static final int CORE = 1;
    private static final long FLASH_MILLIS = 350;
    private static final int PAGE_AUGMENTS = 0;
    private static final int PAGE_COSMETICS = 1;
    private static final int VIEW_COLORS = 0;
    private static final int VIEW_AUGMENTS = 1;
    private static final int VIEW_TOP = 26;
    private static final int PICKER_TOP = 46;
    private static final int PICKER_SIZE = 58;
    private static final int STYLE_TOP = 108;
    private static final int GAP = 2;
    private static final IDrawable HIDDEN_ICON = GTGuiTextures.MODIFICATION_TABLE_ICON_HIDDEN.asIcon()
        .size(10, 10)
        .alignment(Alignment.BottomRight)
        .margin(1);
    private static final int GUI_WIDTH = 214;
    private static final int GUI_HEIGHT = 216;
    private static final int ROW_TOP = 24;
    private static final int ROW_STEP = 20;
    private static final int CONTENT_X = 45;
    private static final int RIGHT_X = 151;
    private static final int BUTTON_ROW = 106;
    private static final Icon PALETTE_ICON = GTGuiTextures.MODIFICATION_TABLE_ICON_PALETTE.asIcon()
        .size(10, 10);
    private static final Icon WRENCH_ICON = GTGuiTextures.MODIFICATION_TABLE_ICON_WRENCH.asIcon()
        .size(10, 10);
    private static final int FLASH_STEPS = 6;

    private WornArmorHandler armorHandler = new WornArmorHandler(null);
    private final LimitingItemStackHandler partsHandler = new LimitingItemStackHandler(2, 1);
    private final LimitingItemStackHandler augmentsSlotHandler = new LimitingItemStackHandler(AUGMENT_SLOTS_COUNT, 1);

    private final ItemStack[] cachedStacks = new ItemStack[PIECES];
    private final ArmorState[] cachedStates = new ArmorState[PIECES];

    private int selected = ArmorType.Chestplate.ordinal();
    private int cosmeticsView = VIEW_COLORS;
    private boolean applyAll;
    private int page = PAGE_AUGMENTS;
    private int editingChannel = 0;
    private final IntSyncValue[] colorSyncs = new IntSyncValue[MechArmorCosmetics.Channel.VALUES.length];
    private double editHue;
    private double editSaturation;
    private double editValue;
    private int editorKey = -1;
    private int pendingColor = -1;
    private long pendingSince;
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
                new ChatComponentTranslation("gt.chat.modificationTable.in_use", user.getDisplayName()));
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
        ModularPanel panel = GTGuis.mteTemplatePanelBuilder(this, data, syncManager, uiSettings)
            .setWidth(GUI_WIDTH)
            .setHeight(GUI_HEIGHT)
            .doesAddTitle(false)
            .doesAddGregTechLogo(false)
            .doesBindPlayerInventory(false)
            .build();
        if (data.isClient()) {
            page = PAGE_AUGMENTS;
            cosmeticsView = VIEW_COLORS;
        }
        applyAll = false;
        panel.child(
            new Widget<>().pos(0, -16)
                .size(101, 19)
                .background(GTGuiTextures.MODIFICATION_TABLE_TITLE));
        panel.child(
            new TextWidget<>(IKey.dynamic(this::getLocalName)).widgetTheme(GTWidgetThemes.TEXT_TITLE)
                .pos(8, -10));
        addPageTab(panel, PAGE_AUGMENTS, WRENCH_ICON, "button.page_augments.tooltip");
        addPageTab(panel, PAGE_COSMETICS, PALETTE_ICON, "button.page_cosmetics.tooltip");
        panel.child(SlotGroupWidget.playerInventory(10, true));

        EntityPlayer player = data.getPlayer();
        if (!data.isClient()) user = player;
        armorHandler = new WornArmorHandler(player);
        if (armorHandler.getStackInSlot(selected) == null && firstFilledPiece() >= 0) {
            selected = firstFilledPiece();
        }
        if (!data.isClient()) displayInstalledAugments();
        syncManager.addCloseListener(closing -> {
            if (NetworkUtils.isClient(closing)) return;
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

        for (int piece = 0; piece < PIECES; piece++) {
            addPieceRow(panel, selectedSync, piece);
        }
        addGroove(panel, 39);

        ParentWidget<?> augmentPage = new ParentWidget<>().pos(0, 0)
            .size(GUI_WIDTH, BUTTON_ROW + 18)
            .setEnabledIf(widget -> page == PAGE_AUGMENTS);
        ParentWidget<?> cosmeticsPage = new ParentWidget<>().pos(0, 0)
            .size(GUI_WIDTH, BUTTON_ROW + 18)
            .setEnabledIf(widget -> page == PAGE_COSMETICS);
        panel.child(augmentPage);
        panel.child(cosmeticsPage);

        addAugmentPage(augmentPage, player);
        addColors(cosmeticsPage, syncManager, player);
        return panel;
    }

    private void addPageTab(ModularPanel panel, int target, IDrawable icon, String key) {
        IDrawable tab = new DynamicDrawable(
            () -> page == target ? GTGuiTextures.MODIFICATION_TABLE_TAB_ACTIVE : GTGuiTextures.MODIFICATION_TABLE_TAB);
        panel.child(
            new ButtonWidget<>().pos(GUI_WIDTH - 3, 8 + target * 24)
                .size(26, 22)
                .background(tab)
                .hoverBackground(tab)
                .overlay(icon)
                .onMousePressed(mouseButton -> {
                    page = target;
                    return true;
                })
                .tooltip(tooltip -> tooltip.addLine(tableText(key))));
    }

    private int firstFilledPiece() {
        for (int i = 0; i < PIECES; i++) {
            if (armorHandler.getStackInSlot(i) != null) return i;
        }
        return -1;
    }

    private void addLabel(ParentWidget<?> container, String key, int slotX, int y) {
        container.child(
            new TextWidget<>(IKey.dynamic(() -> tableText(key))).widgetTheme(GTWidgetThemes.DISPLAY_TEXT_GRAY)
                .alignment(Alignment.Center)
                .pos(slotX - 19, y)
                .size(56, 9)
                .setEnabledIf(widget -> getArmorStack() != null));
    }

    private static void addGroove(ParentWidget<?> parent, int x) {
        parent.child(
            new Widget<>().pos(x, ROW_TOP)
                .size(1, 78)
                .background(new Rectangle().setColor(ColorUtils.modificationTableGrooveDark.getColor())));
        parent.child(
            new Widget<>().pos(x + 1, ROW_TOP)
                .size(1, 78)
                .background(new Rectangle().setColor(ColorUtils.modificationTableGrooveLight.getColor())));
    }

    private void addPieceRow(ModularPanel panel, IntSyncValue selectedSync, int piece) {
        ArmorType type = PIECE_TYPES[piece];
        int y = ROW_TOP + piece * ROW_STEP;

        panel.child(
            new ItemSlot().slot(
                new ModularSlot(armorHandler, piece).slotGroup("armor")
                    .filter(stack -> isPieceFor(stack, piece) && armorHandler.canHold(piece))
                    .changeListener((newItem, onlyAmountChanged, client, init) -> {
                        if (client) return;
                        if (newItem != null && !init && armorHandler.getStackInSlot(selected) == null) {
                            select(piece);
                        } else if (newItem == null && !init && piece == selected) {
                            int next = firstFilledPiece();
                            if (next >= 0) select(next);
                            else displayInstalledAugments();
                        } else if (piece == selected) {
                            displayInstalledAugments();
                        }
                    }))
                .pos(8, y)
                .background(
                    GTGuiTextures.MODIFICATION_TABLE_SLOT_ARMOR,
                    whenEmpty(
                        () -> armorHandler,
                        piece,
                        emptyArmorIcon(type).asIcon()
                            .size(16, 16))));

        IDrawable select = new DynamicDrawable(
            () -> selected == piece && armorHandler.getStackInSlot(piece) != null
                ? GTGuiTextures.MODIFICATION_TABLE_SELECT_ACTIVE
                : GTGuiTextures.MODIFICATION_TABLE_SELECT);
        panel.child(
            new ButtonWidget<>().pos(28, y)
                .size(8, 18)
                .background(select)
                .hoverBackground(select)
                .onMousePressed(mouseButton -> {
                    selectedSync.setIntValue(piece, true, true);
                    return true;
                })
                .tooltipAutoUpdate(true)
                .tooltipDynamic(tooltip -> {
                    tooltip.addLine(pieceName(type));
                    if (armorHandler.getStackInSlot(piece) == null) {
                        tooltip.addLine(EnumChatFormatting.GRAY + tableText("info.empty"));
                        return;
                    }
                    tooltip.addLine(
                        EnumChatFormatting.GRAY + tableText("info.augments", formatNumber(augmentCount(piece))));
                }));
    }

    private void addAugmentPage(ParentWidget<?> container, EntityPlayer player) {
        container.child(
            new TextWidget<>(IKey.dynamic(() -> pieceName(PIECE_TYPES[selected])))
                .widgetTheme(GTWidgetThemes.TEXT_TITLE)
                .pos(CONTENT_X, 10));

        for (AugmentCategory category : AugmentCategory.VALUES) {
            int y = ROW_TOP + category.ordinal() * ROW_STEP;
            container.child(
                new Widget<>().pos(CONTENT_X, y + 1)
                    .size(3, 16)
                    .background(categoryTab(category))
                    .tooltip(tooltip -> tooltip.addLine(categoryName(category))));
            for (int column = 0; column < LARGEST_FRAME; column++) {
                int x = CONTENT_X + 6 + column * 18;
                container.child(
                    new Widget<>().pos(x, y)
                        .size(18, 18)
                        .background(GTGuiTextures.MODIFICATION_TABLE_SLOT_LOCKED)
                        .tooltipAutoUpdate(true)
                        .tooltipDynamic(tooltip -> tooltip.addLine(EnumChatFormatting.GRAY + lockedReason(category))));
                container.child(buildAugmentSlot(player, category, column).pos(x, y));
            }
        }

        addGroove(container, RIGHT_X - 4);
        int slotX = RIGHT_X + 18;
        addLabel(container, "label.frame", slotX, 10);
        addLabel(container, "label.core", slotX, ROW_TOP + 46);
        container.child(
            new ItemSlot()
                .slot(
                    new AccessModifiableModularSlot(partsHandler, FRAME)
                        .setCanTake(() -> installedAugments == 0 && getCoreStack() == null)
                        .slotGroup("parts")
                        .filter(stack -> stack.getItem() instanceof ItemAugmentFrame)
                        .changeListener((newItem, onlyAmountChanged, client, init) -> updateFrameSlot(newItem)))
                .pos(slotX, ROW_TOP)
                .setEnabledIf(slot -> getArmorStack() != null)
                .background(
                    GTGuiTextures.MODIFICATION_TABLE_SLOT,
                    whenEmpty(
                        partsHandler,
                        FRAME,
                        GTGuiTextures.MODIFICATION_TABLE_ICON_FRAME.asIcon()
                            .size(16, 16)))
                .tooltip(tooltip -> tooltip.addLine(tableText("label.frame"))));

        container.child(
            new Widget<>().pos(slotX + 4, ROW_TOP + 22)
                .size(10, 19)
                .background(
                    new DynamicDrawable(
                        () -> getFrameStack() != null ? GTGuiTextures.MODIFICATION_TABLE_CHEVRONS_LIT
                            : GTGuiTextures.MODIFICATION_TABLE_CHEVRONS))
                .setEnabledIf(widget -> getArmorStack() != null));

        int coreY = ROW_TOP + 3 * ROW_STEP;
        container.child(
            new Widget<>().pos(slotX, coreY)
                .size(18, 18)
                .background(GTGuiTextures.MODIFICATION_TABLE_SLOT_LOCKED)
                .setEnabledIf(widget -> getArmorStack() != null && getFrameStack() == null)
                .tooltip(tooltip -> tooltip.addLine(EnumChatFormatting.GRAY + tableText("error.no_frame"))));
        container.child(
            new ItemSlot()
                .slot(
                    new AccessModifiableModularSlot(partsHandler, CORE).setCanTake(() -> installedAugments == 0)
                        .slotGroup("parts")
                        .filter(stack -> stack.getItem() instanceof ItemAugmentCore)
                        .changeListener((newItem, onlyAmountChanged, client, init) -> updateCoreSlot(newItem)))
                .pos(slotX, coreY)
                .setEnabledIf(slot -> getArmorStack() != null && getFrameStack() != null)
                .background(
                    GTGuiTextures.MODIFICATION_TABLE_SLOT,
                    whenEmpty(
                        partsHandler,
                        CORE,
                        GTGuiTextures.MODIFICATION_TABLE_ICON_CORE.asIcon()
                            .size(16, 16)))
                .tooltip(tooltip -> tooltip.addLine(tableText("label.core"))));

        int buttonWidth = (LARGEST_FRAME * 18 - GAP) / 2;
        container.child(
            new ButtonWidget<>().pos(CONTENT_X + 6, BUTTON_ROW)
                .size(buttonWidth, 18)
                .overlay(
                    GTGuiTextures.MODIFICATION_TABLE_ICON_EJECT.asIcon()
                        .size(12, 12))
                .syncHandler(
                    new InteractionSyncHandler()
                        .setOnMousePressed(mouse -> { if (!mouse.isClient()) removeAllAugments(player); }))
                .tooltip(tooltip -> tooltip.addLine(tableText("button.remove_all.tooltip"))));
        container.child(
            new ButtonWidget<>().pos(CONTENT_X + 6 + buttonWidth + GAP, BUTTON_ROW)
                .size(buttonWidth, 18)
                .overlay(
                    GTGuiTextures.MODIFICATION_TABLE_ICON_STRIP.asIcon()
                        .size(12, 12))
                .syncHandler(
                    new InteractionSyncHandler()
                        .setOnMousePressed(mouse -> { if (!mouse.isClient()) removeEverything(player); }))
                .tooltip(tooltip -> tooltip.addLine(tableText("button.remove_everything.tooltip"))));
    }

    private void addColors(ParentWidget<?> container, PanelSyncManager syncManager, EntityPlayer player) {
        for (MechArmorCosmetics.Channel channel : MechArmorCosmetics.Channel.VALUES) {
            IntSyncValue sync = new IntSyncValue(() -> {
                ItemStack armor = getArmorStack();
                return armor == null ? MechArmorCosmetics.DEFAULT : MechArmorCosmetics.getColor(armor, channel);
            }, color -> {
                if (getBaseMetaTileEntity().isClientSide()) return;
                for (int piece : colorTargets()) {
                    ItemStack armor = armorHandler.getStackInSlot(piece);
                    MechArmorCosmetics.setColor(armor, channel, color);
                    setPiece(piece, armor);
                }
            }).allowC2S();
            syncManager.syncValue("color_" + channel.getKey(), sync);
            colorSyncs[channel.ordinal()] = sync;
        }
        IntSyncValue applyAllSync = new IntSyncValue(() -> applyAll ? 1 : 0, value -> applyAll = value != 0).allowC2S();
        syncManager.syncValue("apply_all", applyAllSync);

        container.child(
            new TextWidget<>(
                IKey.dynamic(() -> tableText(getArmorStack() == null ? "error.no_armor" : "info.needs_frame")))
                .alignment(Alignment.Center)
                .pos(CONTENT_X, ROW_TOP + 28)
                .size(160, 23)
                .setEnabledIf(widget -> !hasFrame()));

        int halfWidth = (160 - GAP) / 2;
        addViewButton(container, VIEW_COLORS, CONTENT_X, halfWidth, "button.colors");
        addViewButton(
            container,
            VIEW_AUGMENTS,
            CONTENT_X + halfWidth + GAP,
            halfWidth,
            "button.augments");

        ParentWidget<?> colorsView = new ParentWidget<>().pos(0, 0)
            .size(GUI_WIDTH, BUTTON_ROW + 18)
            .setEnabledIf(widget -> hasFrame() && cosmeticsView == VIEW_COLORS);
        ParentWidget<?> augmentsView = new ParentWidget<>().pos(0, 0)
            .size(GUI_WIDTH, BUTTON_ROW + 18)
            .setEnabledIf(widget -> hasFrame() && cosmeticsView == VIEW_AUGMENTS);
        container.child(colorsView);
        container.child(augmentsView);
        addColorTools(colorsView, applyAllSync);
        addStyleRow(colorsView, syncManager);
        addAugmentVisibility(augmentsView, player);
    }

    private void addViewButton(ParentWidget<?> container, int view, int x, int width, String key) {
        container.child(
            new ToggleButton().pos(x, 8)
                .size(width, 14)
                .value(new BoolValue.Dynamic(() -> cosmeticsView == view, selected -> cosmeticsView = view))
                .overlay(IKey.dynamic(() -> tableText(key)))
                .setEnabledIf(widget -> hasFrame()));
    }

    private void addColorTools(ParentWidget<?> container, IntSyncValue applyAllSync) {
        int chipWidth = (160 - 2 * GAP) / 3;
        for (MechArmorCosmetics.Channel channel : MechArmorCosmetics.Channel.VALUES) {
            int index = channel.ordinal();
            int x = CONTENT_X + index * (chipWidth + GAP);
            container.child(
                new ToggleButton().pos(x, VIEW_TOP)
                    .size(chipWidth, 16)
                    .value(new BoolValue.Dynamic(() -> editingChannel == index, selected -> editingChannel = index)));
            Rectangle swatch = new Rectangle();
            container.child(
                new Widget<>().pos(x + 4, VIEW_TOP + 4)
                    .size(8, 8)
                    .background(
                        new Rectangle().setColor(ColorUtils.modificationTableSwatchBorder.getColor()),
                        new DynamicDrawable(() -> swatch.setColor(0xFF000000 | displayColor(channel))).asIcon()
                            .margin(1)));
            container.child(
                new TextWidget<>(IKey.lang(channel.getTranslationKey())).pos(x + 15, VIEW_TOP + 4));
        }

        container.child(
            new ColorSquare().pos(CONTENT_X, PICKER_TOP)
                .size(PICKER_SIZE, PICKER_SIZE));
        int hueX = CONTENT_X + PICKER_SIZE + 5;
        container.child(
            new SliderWidget().setAxis(GuiAxis.Y)
                .pos(hueX, PICKER_TOP)
                .size(8, PICKER_SIZE)
                .bounds(0, 360)
                .background(new HueBar(GuiAxis.Y))
                .sliderTexture(new Rectangle().setColor(ColorUtils.modificationTableSliderHandle.getColor()))
                .sliderSize(8, 2)
                .value(new DoubleValue.Dynamic(() -> {
                    syncEditor();
                    return editHue;
                }, hue -> {
                    editHue = hue;
                    pushEdit();
                })));

        int sideX = hueX + 8 + 5;
        int sideWidth = CONTENT_X + 160 - sideX;
        Rectangle preview = new Rectangle();
        container.child(
            new Widget<>().pos(sideX, PICKER_TOP)
                .size(sideWidth, 22)
                .background(
                    new Rectangle().setColor(ColorUtils.modificationTableSwatchBorder.getColor()),
                    new DynamicDrawable(() -> preview.setColor(0xFF000000 | displayColor(editingChannel()))).asIcon()
                        .margin(1)));
        container.child(
            new TextFieldWidget().pos(sideX, PICKER_TOP + 25)
                .size(sideWidth, 14)
                .setMaxLength(7)
                .setValidator(raw -> raw.startsWith("#") ? raw : "#" + raw)
                .value(new StringValue.Dynamic(() -> String.format("#%06X", displayColor(editingChannel())), raw -> {
                    try {
                        int color = Integer.parseInt(raw.substring(1), 16) & 0xFFFFFF;
                        colorSyncs[editingChannel].setIntValue(color, true, true);
                        loadEditor(color);
                    } catch (NumberFormatException | StringIndexOutOfBoundsException ignored) {}
                })));
        int halfWidth = (sideWidth - GAP) / 2;
        int buttonY = PICKER_TOP + PICKER_SIZE - 16;
        container.child(
            new ButtonWidget<>().pos(sideX, buttonY)
                .size(halfWidth, 16)
                .overlay(IKey.dynamic(() -> tableText("button.reset")))
                .onMousePressed(mouseButton -> {
                    colorSyncs[editingChannel].setIntValue(MechArmorCosmetics.DEFAULT, true, true);
                    editorKey = -1;
                    return true;
                })
                .tooltip(tooltip -> tooltip.addLine(EnumChatFormatting.GRAY + tableText("button.reset.tooltip"))));
        container.child(
            new ToggleButton().pos(sideX + halfWidth + GAP, buttonY)
                .size(sideWidth - halfWidth - GAP, 16)
                .value(
                    new BoolValue.Dynamic(
                        () -> applyAllSync.getIntValue() != 0,
                        selected -> applyAllSync.setIntValue(selected ? 1 : 0, true, true)))
                .overlay(IKey.dynamic(() -> tableText("button.all")))
                .tooltip(tooltip -> tooltip.addLine(EnumChatFormatting.GRAY + tableText("button.all.tooltip"))));
    }

    private List<Integer> colorTargets() {
        List<Integer> targets = new ArrayList<>();
        for (int piece = 0; piece < PIECES; piece++) {
            if (piece != selected && !applyAll) continue;
            ArmorState state = cachedState(piece);
            if (state != null && (piece == selected || state.frame != null)) targets.add(piece);
        }
        return targets;
    }

    private void addAugmentVisibility(ParentWidget<?> container, EntityPlayer player) {
        IDrawable hiddenDim = new Rectangle().setColor(ColorUtils.modificationTableHiddenDim.getColor());
        for (AugmentCategory category : AugmentCategory.VALUES) {
            int y = VIEW_TOP + category.ordinal() * ROW_STEP;
            container.child(
                new Widget<>().pos(CONTENT_X, y + 1)
                    .size(3, 16)
                    .background(categoryTab(category))
                    .tooltip(tooltip -> tooltip.addLine(categoryName(category))));
            for (int column = 0; column < LARGEST_FRAME; column++) {
                int x = CONTENT_X + 6 + column * 18;
                int index = column + LARGEST_FRAME * category.ordinal();
                int slot = column;
                container.child(
                    new Widget<>().pos(x, y)
                        .size(18, 18)
                        .background(GTGuiTextures.MODIFICATION_TABLE_SLOT_LOCKED)
                        .setEnabledIf(widget -> !hasAugmentSlot(category, slot)));
                ItemDrawable item = new ItemDrawable();
                IDrawable itemIcon = item.asIcon()
                    .size(16, 16);
                container.child(
                    new ButtonWidget<>().pos(x, y)
                        .size(18, 18)
                        .background(categorySlot(category))
                        .hoverBackground(categorySlot(category))
                        .overlay(new DynamicDrawable(() -> {
                            ItemStack stack = augmentsSlotHandler.getStackInSlot(index);
                            if (stack == null) return null;
                            item.setItem(stack);
                            return itemIcon;
                        }),
                            new DynamicDrawable(() -> isHiddenAt(index) ? hiddenDim : null),
                            new DynamicDrawable(() -> isHiddenAt(index) ? HIDDEN_ICON : null))
                        .setEnabledIf(widget -> hasAugmentSlot(category, slot))
                        .syncHandler(
                            new InteractionSyncHandler()
                                .setOnMousePressed(mouse -> { if (!mouse.isClient()) toggleHidden(category, slot); }))
                        .tooltipAutoUpdate(true)
                        .tooltipDynamic(tooltip -> {
                            ItemStack stack = augmentsSlotHandler.getStackInSlot(index);
                            if (stack == null) return;
                            tooltip.addLine(stack.getDisplayName());
                            tooltip.addLine(
                                EnumChatFormatting.GRAY
                                    + tableText(isHiddenAt(index) ? "info.augment_hidden" : "info.augment_shown"));
                        }));
            }
        }

        addGroove(container, RIGHT_X - 4);
        String[] keys = { "button.show_all", "button.hide_all" };
        for (int i = 0; i < keys.length; i++) {
            boolean hide = i == 1;
            String key = keys[i];
            container.child(
                new ButtonWidget<>().pos(RIGHT_X, VIEW_TOP + i * (16 + GAP))
                    .size(CONTENT_X + 160 - RIGHT_X, 16)
                    .overlay(IKey.dynamic(() -> tableText(key)))
                    .syncHandler(
                        new InteractionSyncHandler()
                            .setOnMousePressed(mouse -> { if (!mouse.isClient()) setAllHidden(hide); })));
        }
    }

    private boolean hasAugmentSlot(AugmentCategory category, int column) {
        ArmorState state = cachedState(selected);
        if (state == null || state.frame == null || state.core == null) return false;
        return categorySlotCount(state, category) >= column + 1;
    }

    private boolean isHiddenAt(int index) {
        ItemStack stack = augmentsSlotHandler.getStackInSlot(index);
        return stack != null && stack.getItem() instanceof ItemAugment augment
            && MechArmorCosmetics.isHidden(getArmorStack(), augment.augment);
    }

    private void toggleHidden(AugmentCategory category, int column) {
        ItemStack armor = getArmorStack();
        ArmorState state = getArmorState();
        if (armor == null || state == null) return;
        Augments augment = state.augments.get(ObjectIntPair.of(category, column));
        if (augment == null) return;
        MechArmorCosmetics.setHidden(armor, augment, !MechArmorCosmetics.isHidden(armor, augment));
        setPiece(selected, armor);
    }

    private void setAllHidden(boolean hidden) {
        ItemStack armor = getArmorStack();
        ArmorState state = getArmorState();
        if (armor == null || state == null) return;
        for (Augments augment : state.augments.values()) MechArmorCosmetics.setHidden(armor, augment, hidden);
        setPiece(selected, armor);
    }

    private MechArmorCosmetics.Channel editingChannel() {
        return MechArmorCosmetics.Channel.VALUES[editingChannel];
    }

    private void addStyleRow(ParentWidget<?> container, PanelSyncManager syncManager) {
        IntSyncValue styleSync = new IntSyncValue(() -> {
            ItemStack armor = getArmorStack();
            if (armor == null) return 0;
            return switch (PIECE_TYPES[selected]) {
                case Helmet -> MechArmorStyle.getHelmet(armor)
                    .ordinal();
                case Chestplate -> MechArmorStyle.getSleeves(armor)
                    .ordinal();
                default -> 0;
            };
        }, style -> {
            ItemStack armor = getArmorStack();
            if (armor == null || getBaseMetaTileEntity().isClientSide()) return;
            switch (PIECE_TYPES[selected]) {
                case Helmet -> MechArmorStyle.setHelmet(armor, MechArmorStyle.Helmet.VALUES[style]);
                case Chestplate -> MechArmorStyle.setSleeves(armor, MechArmorStyle.Sleeves.VALUES[style]);
                default -> {
                    return;
                }
            }
            setPiece(selected, armor);
        }).allowC2S();
        syncManager.syncValue("style", styleSync);

        int chipWidth = (160 - 2 * GAP) / 3;
        for (int i = 0; i < 3; i++) {
            int index = i;
            container.child(
                new ToggleButton().pos(CONTENT_X + index * (chipWidth + GAP), STYLE_TOP)
                    .size(chipWidth, 16)
                    .value(
                        new BoolValue.Dynamic(
                            () -> styleSync.getIntValue() == index,
                            selected -> styleSync.setIntValue(index, true, true)))
                    .overlay(IKey.dynamic(() -> styleName(index)))
                    .setEnabledIf(widget -> hasStyles()));
        }
    }

    private boolean hasStyles() {
        ArmorType type = PIECE_TYPES[selected];
        return type == ArmorType.Helmet || type == ArmorType.Chestplate;
    }

    private String styleName(int index) {
        return PIECE_TYPES[selected] == ArmorType.Helmet ? MechArmorStyle.Helmet.VALUES[index].getLocalizedName()
            : MechArmorStyle.Sleeves.VALUES[index].getLocalizedName();
    }

    private void syncEditor() {
        int key = selected * 8 + editingChannel;
        int shown = displayColor(editingChannel());
        boolean waiting = pendingColor >= 0 && shown != pendingColor
            && System.currentTimeMillis() - pendingSince < 1000;
        if (key != editorKey || (!waiting && shown != editedColor())) {
            editorKey = key;
            loadEditor(shown);
        }
    }

    private void loadEditor(int color) {
        editHue = Color.getHue(color);
        editSaturation = Color.getHSVSaturation(color);
        editValue = Color.getValue(color);
        pendingColor = -1;
    }

    private int editedColor() {
        return Color.ofHSV((float) editHue, (float) editSaturation, (float) editValue) & 0xFFFFFF;
    }

    private void pushEdit() {
        int color = editedColor();
        pendingColor = color;
        pendingSince = System.currentTimeMillis();
        colorSyncs[editingChannel].setIntValue(color, true, true);
    }

    private final class ColorSquare extends Widget<ColorSquare> implements Interactable {

        @Override
        public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
            syncEditor();
            int width = getArea().width;
            int height = getArea().height;
            int hue = Color.ofHSV((float) editHue, 1F, 1F);
            GuiDraw.drawRect(0, 0, width, height, 0xFFFFFFFF, hue, 0xFFFFFFFF, hue);
            GuiDraw.drawRect(0, 0, width, height, 0x00000000, 0x00000000, 0xFF000000, 0xFF000000);
            int x = (int) Math.round(editSaturation * (width - 1));
            int y = (int) Math.round((1 - editValue) * (height - 1));
            GuiDraw.drawOutline(x - 3, y - 3, x + 4, y + 4, ColorUtils.modificationTableCursorOuter.getColor());
            GuiDraw.drawOutline(x - 2, y - 2, x + 3, y + 3, ColorUtils.modificationTableCursorInner.getColor());
        }

        @Override
        public @NotNull Result onMousePressed(int mouseButton) {
            pick();
            return Result.SUCCESS;
        }

        @Override
        public void onMouseDrag(int mouseButton, long timeSinceClick) {
            pick();
        }

        private void pick() {
            int width = Math.max(1, getArea().width - 1);
            int height = Math.max(1, getArea().height - 1);
            double x = getContext().getMouse(GuiAxis.X) / (double) width;
            double y = getContext().getMouse(GuiAxis.Y) / (double) height;
            editSaturation = Math.max(0, Math.min(1, x));
            editValue = 1 - Math.max(0, Math.min(1, y));
            pushEdit();
        }
    }

    private boolean hasFrame() {
        ArmorState state = cachedState(selected);
        return state != null && state.frame != null;
    }

    private int displayColor(MechArmorCosmetics.Channel channel) {
        ItemStack armor = getArmorStack();
        int color = armor == null ? MechArmorCosmetics.DEFAULT : MechArmorCosmetics.getColor(armor, channel);
        if (color != MechArmorCosmetics.DEFAULT) return color;
        if (channel == MechArmorCosmetics.Channel.MESH) return rgb(ColorUtils.modificationTableMeshDefault);
        ArmorState state = cachedState(selected);
        if (state == null || state.frame == null) return rgb(ColorUtils.modificationTableNoFrame);
        short[] frame = state.frame.getColor();
        return frame[0] << 16 | frame[1] << 8 | frame[2];
    }

    private static IDrawable whenEmpty(IItemHandler handler, int slot, IDrawable icon) {
        return whenEmpty(() -> handler, slot, icon);
    }

    private static IDrawable whenEmpty(Supplier<IItemHandler> handler, int slot, IDrawable icon) {
        return new DynamicDrawable(
            () -> handler.get()
                .getStackInSlot(slot) == null ? icon : null);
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
            case Protection -> GTGuiTextures.MODIFICATION_TABLE_CATEGORY_PROTECTION;
            case Movement -> GTGuiTextures.MODIFICATION_TABLE_CATEGORY_MOVEMENT;
            case Utility -> GTGuiTextures.MODIFICATION_TABLE_CATEGORY_UTILITY;
            case Prismatic -> GTGuiTextures.MODIFICATION_TABLE_CATEGORY_PRISMATIC;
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
        Rectangle flash = new Rectangle();
        IDrawable valid = new Rectangle().setColor(ColorUtils.modificationTableSlotValid.getColor());
        IDrawable invalid = new Rectangle().setColor(ColorUtils.modificationTableSlotInvalid.getColor());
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
                    int step = (int) (elapsed * FLASH_STEPS / FLASH_MILLIS);
                    int alpha = 0xA0 * (FLASH_STEPS - step) / FLASH_STEPS;
                    return flash.setColor(alpha << 24 | rgb(ColorUtils.modificationTableFlash));
                }
                ItemStack held = heldAugment(player);
                if (held == null || augmentsSlotHandler.getStackInSlot(index) != null) return null;
                return installProblem(held, category) != null ? invalid : valid;
            }))
            .tooltipAutoUpdate(true)
            .tooltipDynamic(tooltip -> {
                ItemStack held = heldAugment(player);
                if (held == null) return;
                Supplier<String> problem = installProblem(held, category);
                if (problem != null) tooltip.addLine(EnumChatFormatting.RED + problem.get());
            });
    }

    private static @Nullable ItemStack heldAugment(EntityPlayer player) {
        ItemStack held = player.inventory.getItemStack();
        return held != null && held.getItem() instanceof ItemAugment ? held : null;
    }

    private String lockedReason(AugmentCategory category) {
        ArmorState state = cachedState(selected);
        if (state == null) return tableText("error.no_armor");
        if (state.frame == null) return tableText("error.no_frame");
        if (state.core == null) return tableText("error.no_core");
        return tableText("info.locked", categoryName(category));
    }

    private static int categorySlotCount(ArmorState state, AugmentCategory category) {
        return switch (category) {
            case Protection -> state.frame.getProtectionSlots();
            case Movement -> state.frame.getMovementSlots();
            case Utility -> state.frame.getUtilitySlots();
            case Prismatic -> state.frame.getPrismaticSlots();
        };
    }

    private @Nullable Supplier<String> installProblem(ItemStack stack, AugmentCategory category) {
        if (!(stack.getItem() instanceof ItemAugment augmentItem)) return () -> tableText("error.not_augment");
        Augments augment = augmentItem.augment;

        if (category != AugmentCategory.Prismatic && augment.getCategory() != category) {
            return () -> tableText(
                "err.category",
                categoryName(augment.getCategory()));
        }

        ItemStack armorStack = getArmorStack();
        if (armorStack == null || !(armorStack.getItem() instanceof MechArmorBase armorItem)) {
            return () -> tableText("error.no_armor");
        }

        if (!augment.getAllowedArmorTypes()
            .contains(armorItem.getArmorType())) {
            return () -> {
                StringJoiner types = new StringJoiner(", ");
                for (ArmorType type : augment.getAllowedArmorTypes()) types.add(pieceName(type));
                return tableText("error.armor_type", types.toString());
            };
        }

        ArmorState state = cachedState(selected);
        if (state == null) return () -> tableText("error.no_armor");
        if (state.frame == null) return () -> tableText("error.no_frame");
        if (state.core == null) return () -> tableText("error.no_core");
        if (state.core.getTier() < augment.getMinimumCore()
            .getTier()) {
            return () -> tableText(
                "err.core_tier",
                augment.getMinimumCore()
                    .getItem(1)
                    .getDisplayName());
        }

        List<Augments> installed = installedInSlots();
        int count = 0;
        for (Augments other : installed) if (other == augment) count++;
        if (count + 1 > augment.getMaxStack()) return () -> tableText("error.max", formatNumber(augment.getMaxStack()));

        for (BehaviorName required : augment.getRequiredBehaviors()) {
            if (!state.hasBehavior(required)) return () -> tableText("error.requires", behaviorName(required));
        }

        Collection<BehaviorName> requiredOr = augment.getRequiredBehaviorsOr();
        if (!requiredOr.isEmpty() && requiredOr.stream()
            .noneMatch(state::hasBehavior)) {
            return () -> {
                StringJoiner names = new StringJoiner(", ");
                for (BehaviorName name : requiredOr) names.add(behaviorName(name));
                return tableText("error.requires_any", names.toString());
            };
        }

        for (BehaviorName incompatible : augment.getIncompatibleBehaviors()) {
            if (state.hasBehavior(incompatible)) {
                return () -> tableText("error.incompatible", behaviorName(incompatible));
            }
        }

        for (ItemList incompatible : augment.getIncompatibleAugments()) {
            for (Augments other : installed) {
                if (other.getListItem()
                    .equals(incompatible)) {
                    return () -> tableText(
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
        return StatCollector.translateToLocalFormatted("gt.gui.modificationTable." + key, args);
    }

    private static int rgb(ColorResource color) {
        return color.getColor() & 0xFFFFFF;
    }

    private static String pieceName(ArmorType type) {
        return tableText(
            "label." + type.name()
                .toLowerCase(Locale.ROOT));
    }

    private static String categoryName(AugmentCategory category) {
        return tableText(
            "label." + category.name()
                .toLowerCase(Locale.ROOT));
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
    }

    private void removeEverything(EntityPlayer player) {
        if (getArmorState() == null) return;
        removeAllAugments(player);
        ItemStack core = partsHandler.getStackInSlot(CORE);
        if (core != null) {
            partsHandler.setStackInSlot(CORE, null);
            updateCoreSlot(null);
            giveToPlayer(player, core);
        }
        ItemStack frame = partsHandler.getStackInSlot(FRAME);
        if (frame != null) {
            partsHandler.setStackInSlot(FRAME, null);
            updateFrameSlot(null);
            giveToPlayer(player, frame);
        }
        playSound(SoundResource.GTCEU_OP_WRENCH, 1.0F);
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
                    showAgain(previous);
                    playSound(SoundResource.GTCEU_OP_CLICK, 1.3F);
                    flashToken = ((flashToken >>> 5) + 1) << 5 | (category.ordinal() * LARGEST_FRAME + column);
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

    private static final class WornArmorHandler implements IItemHandlerModifiable {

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

        boolean canHold(int piece) {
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
            if (before != null && after != null && before.behaviors.keySet()
                .equals(after.behaviors.keySet())) return;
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
