package gregtech.common.gui.modularui.singleblock;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static gregtech.common.tileentities.machines.basic.MTEModificationTable.AUGMENT_SLOTS_COUNT;
import static gregtech.common.tileentities.machines.basic.MTEModificationTable.CORE;
import static gregtech.common.tileentities.machines.basic.MTEModificationTable.FRAME;
import static gregtech.common.tileentities.machines.basic.MTEModificationTable.LARGEST_FRAME;
import static gregtech.common.tileentities.machines.basic.MTEModificationTable.PIECES;

import java.util.Locale;
import java.util.function.Supplier;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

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
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.network.NetworkUtils;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.utils.Color;
import com.cleanroommc.modularui.value.BoolValue;
import com.cleanroommc.modularui.value.DoubleValue;
import com.cleanroommc.modularui.value.StringValue;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.EnumSyncValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.InteractionSyncHandler;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.PageButton;
import com.cleanroommc.modularui.widgets.PagedWidget;
import com.cleanroommc.modularui.widgets.SliderWidget;
import com.cleanroommc.modularui.widgets.SlotGroupWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.cleanroommc.modularui.widgets.ToggleButton;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import com.gtnewhorizon.gtnhlib.color.ColorResource;

import gregtech.api.items.ItemAugment;
import gregtech.api.items.ItemAugmentCore;
import gregtech.api.items.ItemAugmentFrame;
import gregtech.api.items.armor.ArmorState;
import gregtech.api.items.armor.AugmentBuilder.AugmentCategory;
import gregtech.api.items.armor.MechArmorAugmentRegistries.ArmorType;
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.modularui2.GTGuis;
import gregtech.api.modularui2.GTWidgetThemes;
import gregtech.api.util.ColorUtils;
import gregtech.common.items.armor.MechArmorCosmetics;
import gregtech.common.items.armor.MechArmorStyle;
import gregtech.common.modularui2.sync.LinkedBoolValue;
import gregtech.common.modularui2.widget.SelectButton;
import gregtech.common.modularui2.widget.SlotLikeButtonWidget;
import gregtech.common.tileentities.machines.basic.MTEModificationTable;

public class MTEModificationTableGui {

    private static final long FLASH_MILLIS = 350;
    private static final int FLASH_STEPS = 6;
    private static final long COLOR_SEND_MILLIS = 100;
    private static final int MESSAGE_WIDTH = 120;
    private static final int GUI_WIDTH = 214;
    private static final int GUI_HEIGHT = 222;
    private static final int SCREEN_X = 37;
    private static final int SCREEN_Y = 6;
    private static final int SCREEN_WIDTH = 170;
    private static final int SCREEN_HEIGHT = 128;
    private static final int ROW_TOP = 31;
    private static final int ROW_STEP = 20;
    private static final int GRID_WIDTH = 5 + LARGEST_FRAME * 18;
    private static final int PART_LABEL_WIDTH = 36;
    private static final int SECTION_GAP = 10;
    private static final int PART_LABEL_X = SCREEN_X + (SCREEN_WIDTH - PART_LABEL_WIDTH - SECTION_GAP - GRID_WIDTH) / 2;
    private static final int PART_X = PART_LABEL_X + (PART_LABEL_WIDTH - 18) / 2;
    private static final int GRID_X = PART_LABEL_X + PART_LABEL_WIDTH + SECTION_GAP;
    private static final int LABEL_HEIGHT = 14;
    private static final int GRID_HEIGHT = AugmentCategory.VALUES.length * ROW_STEP - 2;
    private static final int GRID_TOP = SCREEN_Y + (SCREEN_HEIGHT - LABEL_HEIGHT - 2 - GRID_HEIGHT) / 2
        + LABEL_HEIGHT
        + 2;
    private static final int VISIBILITY_BUTTON_WIDTH = 46;
    private static final int VISIBILITY_X = SCREEN_X
        + (SCREEN_WIDTH - VISIBILITY_BUTTON_WIDTH - SECTION_GAP - GRID_WIDTH) / 2;
    private static final int VISIBILITY_GRID_X = VISIBILITY_X + VISIBILITY_BUTTON_WIDTH + SECTION_GAP;
    private static final int CONTENT_X = 43;
    private static final int CONTENT_TOP = 12;
    private static final int CONTENT_WIDTH = 158;
    private static final int GAP = 4;
    private static final int VIEW_TOP = CONTENT_TOP + 14 + GAP;
    private static final int PICKER_TOP = VIEW_TOP + 16 + GAP;
    private static final int PICKER_SIZE = 58;
    private static final int STYLE_TOP = PICKER_TOP + PICKER_SIZE + GAP;
    private static final int CHIP_WIDTH = (CONTENT_WIDTH - 2 * GAP) / 3;
    private static final int VISIBILITY_TOP = VIEW_TOP + (SCREEN_Y + SCREEN_HEIGHT - VIEW_TOP - GRID_HEIGHT - GAP) / 2;
    private static final Icon PALETTE_ICON = GTGuiTextures.MODIFICATION_TABLE_ICON_PALETTE.asIcon()
        .size(16, 14);
    private static final Icon WRENCH_ICON = GTGuiTextures.MODIFICATION_TABLE_ICON_WRENCH.asIcon()
        .size(14, 14);
    private static final Icon EJECT_ICON = GTGuiTextures.MODIFICATION_TABLE_ICON_EJECT.asIcon()
        .size(10, 9);
    private static final Icon STRIP_ICON = GTGuiTextures.MODIFICATION_TABLE_ICON_STRIP.asIcon()
        .size(10, 10);
    private static final IDrawable HIDDEN_ICON = GTGuiTextures.MODIFICATION_TABLE_ICON_HIDDEN.asIcon()
        .size(10, 10)
        .alignment(Alignment.BottomRight)
        .margin(1);

    private final MTEModificationTable machine;
    private final long[] flashStart = new long[AUGMENT_SLOTS_COUNT];
    private final IntSyncValue[] colorSyncs = new IntSyncValue[MechArmorCosmetics.Channel.VALUES.length];
    private int editingChannel;
    private double editHue;
    private double editSaturation;
    private double editValue;
    private int editorKey = -1;
    private int pendingColor = -1;
    private long pendingSince;
    private int queuedColor = -1;
    private long lastColorSent;

    public MTEModificationTableGui(MTEModificationTable machine) {
        this.machine = machine;
    }

    public ModularPanel build(PosGuiData data, PanelSyncManager syncManager, UISettings uiSettings) {
        ModularPanel panel = GTGuis.mteTemplatePanelBuilder(machine, data, syncManager, uiSettings)
            .setWidth(GUI_WIDTH)
            .setHeight(GUI_HEIGHT)
            .doesAddGregTechLogo(false)
            .doesBindPlayerInventory(false)
            .build();
        EntityPlayer player = data.getPlayer();
        machine.openFor(player, data.isClient());
        syncManager.addCloseListener(closing -> {
            if (NetworkUtils.isClient(closing)) return;
            machine.closeFor(closing);
            if (closing instanceof EntityPlayerMP playerMP) {
                playerMP.sendContainerToPlayer(playerMP.inventoryContainer);
            }
        });

        IntSyncValue selectedSync = new IntSyncValue(machine::getSelected, machine::select).allowC2S();
        syncManager.syncValue("selected", selectedSync);
        syncManager.registerSyncedAction("flash", true, false, packet -> {
            int index = packet.readVarIntFromBuffer();
            if (index >= 0 && index < flashStart.length) flashStart[index] = System.currentTimeMillis();
        });
        if (!data.isClient()) {
            machine.setInstallListener(
                index -> syncManager.callSyncedAction("flash", packet -> packet.writeVarIntToBuffer(index)));
        }

        syncManager.registerSlotGroup("armor", PIECES, 130);
        syncManager.registerSlotGroup("parts", 2, 135);
        for (AugmentCategory category : AugmentCategory.VALUES) {
            syncManager.registerSlotGroup("augment" + category.name(), LARGEST_FRAME, 140 + category.ordinal());
        }

        panel.child(
            new Widget<>().pos(SCREEN_X, SCREEN_Y)
                .size(SCREEN_WIDTH, SCREEN_HEIGHT)
                .widgetTheme(GTWidgetThemes.BACKGROUND_TERMINAL));
        panel.child(SlotGroupWidget.playerInventory(6, true));

        PagedWidget.Controller pages = new PagedWidget.Controller();
        ParentWidget<?> augmentPage = new ParentWidget<>().size(GUI_WIDTH, SCREEN_Y + SCREEN_HEIGHT);
        ParentWidget<?> cosmeticsPage = new ParentWidget<>().size(GUI_WIDTH, SCREEN_Y + SCREEN_HEIGHT);
        panel.child(
            new PagedWidget<>().pos(0, 0)
                .size(GUI_WIDTH, SCREEN_Y + SCREEN_HEIGHT)
                .controller(pages)
                .addPage(augmentPage)
                .addPage(cosmeticsPage));
        addPageTab(panel, pages, 0, WRENCH_ICON, "button.page_augments.tooltip");
        addPageTab(panel, pages, 1, PALETTE_ICON, "button.page_cosmetics.tooltip");
        for (int piece = 0; piece < PIECES; piece++) {
            addPieceRow(panel, selectedSync, piece);
        }
        addRemoveButton(panel, player);

        addAugmentPage(augmentPage, player);
        addCosmeticsPage(cosmeticsPage, syncManager);
        return panel;
    }

    private static IKey text(String key, Object... args) {
        return IKey.lang("gt.gui.modificationTable." + key, args);
    }

    private static int rgb(ColorResource color) {
        return color.getColor() & 0xFFFFFF;
    }

    private static Rectangle colored(ColorResource color) {
        return new Rectangle().setColor(color.getColor());
    }

    private void addPageTab(ModularPanel panel, PagedWidget.Controller pages, int index, IDrawable icon, String key) {
        panel.child(
            new PageButton(index, pages).pos(GUI_WIDTH - 3, 8 + index * 24)
                .size(26, 22)
                .background(true, GTGuiTextures.MODIFICATION_TABLE_TAB_ACTIVE)
                .background(false, GTGuiTextures.MODIFICATION_TABLE_TAB)
                .overlay(icon)
                .tooltip(tooltip -> tooltip.addLine(text(key))));
    }

    private void addLabel(ParentWidget<?> container, String key, int y) {
        container.child(
            label(text(key)).pos(PART_LABEL_X, y)
                .size(PART_LABEL_WIDTH, LABEL_HEIGHT)
                .setEnabledIf(widget -> machine.getArmorStack() != null));
    }

    private static TextWidget<?> label(IKey key) {
        return new TextWidget<>(key).widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN_TITLE)
            .alignment(Alignment.Center);
    }

    private void addRemoveButton(ModularPanel panel, EntityPlayer player) {
        panel.child(
            new ButtonWidget<>().pos(7, ROW_TOP + PIECES * ROW_STEP)
                .size(18, 18)
                .overlay(new DynamicDrawable(() -> Interactable.hasShiftDown() ? STRIP_ICON : EJECT_ICON))
                .syncHandler(new InteractionSyncHandler().setOnMousePressed(mouse -> {
                    if (mouse.isClient()) return;
                    if (mouse.shift) machine.removeEverything(player);
                    else machine.removeAllAugments(player);
                }))
                .tooltipAutoUpdate(true)
                .tooltipDynamic(tooltip -> {
                    if (Interactable.hasShiftDown()) {
                        tooltip.addLine(text("button.remove_all.tooltip"));
                        tooltip.addLine(text("button.remove_all.detail.tooltip").style(EnumChatFormatting.GRAY));
                        return;
                    }
                    tooltip.addLine(text("button.remove_augments.tooltip"));
                    tooltip.addLine(text("button.remove_augments.shift.tooltip").style(EnumChatFormatting.GRAY));
                }));
    }

    private void addPieceRow(ModularPanel panel, IntSyncValue selectedSync, int piece) {
        ArmorType type = MTEModificationTable.PIECE_TYPES[piece];
        int y = ROW_TOP + piece * ROW_STEP;

        panel.child(
            new ItemSlot().slot(
                new ModularSlot(machine.getArmorHandler(), piece).slotGroup("armor")
                    .filter(
                        stack -> MTEModificationTable.isPieceFor(stack, piece) && machine.getArmorHandler()
                            .canHold(piece))
                    .changeListener(
                        (newItem, onlyAmountChanged, client, init) -> {
                            if (!client) machine.onArmorChanged(piece, newItem, init);
                        }))
                .pos(7, y)
                .overlay(
                    whenEmpty(
                        () -> machine.getArmorHandler()
                            .getStackInSlot(piece),
                        emptyArmorIcon(type).asIcon()
                            .size(16, 16))));

        panel.child(
            new SelectButton().pos(26, y)
                .size(8, 18)
                .value(LinkedBoolValue.of(selectedSync, piece))
                .background(false, GTGuiTextures.MODIFICATION_TABLE_SELECT)
                .hoverBackground(false, GTGuiTextures.MODIFICATION_TABLE_SELECT)
                .background(true, GTGuiTextures.MODIFICATION_TABLE_SELECT_ACTIVE)
                .hoverBackground(true, GTGuiTextures.MODIFICATION_TABLE_SELECT_ACTIVE)
                .tooltipAutoUpdate(true)
                .tooltipDynamic(tooltip -> {
                    tooltip.addLine(pieceName(type));
                    if (machine.getArmorHandler()
                        .getStackInSlot(piece) == null) {
                        tooltip.addLine(text("info.empty").style(EnumChatFormatting.GRAY));
                        return;
                    }
                    tooltip.addLine(
                        text("info.augments", formatNumber(machine.augmentCount(piece)))
                            .style(EnumChatFormatting.GRAY));
                }));
    }

    private void addAugmentPage(ParentWidget<?> container, EntityPlayer player) {
        addCircuit(container, GTGuiTextures.MODIFICATION_TABLE_CIRCUIT);
        container.child(
            label(IKey.dynamicKey(() -> pieceName(MTEModificationTable.PIECE_TYPES[machine.getSelected()])))
                .pos(GRID_X, GRID_TOP - LABEL_HEIGHT - 2)
                .size(GRID_WIDTH, LABEL_HEIGHT));

        for (AugmentCategory category : AugmentCategory.VALUES) {
            int y = GRID_TOP + category.ordinal() * ROW_STEP;
            addCategoryTab(container, category, GRID_X, y);
            for (int column = 0; column < LARGEST_FRAME; column++) {
                int x = GRID_X + 5 + column * 18;
                container.child(
                    new Widget<>().pos(x, y)
                        .size(18, 18)
                        .widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN)
                        .background(GTGuiTextures.MODIFICATION_TABLE_SLOT_LOCKED)
                        .tooltipAutoUpdate(true)
                        .tooltipDynamic(
                            tooltip -> tooltip.addLine(
                                machine.lockedReason(category)
                                    .style(EnumChatFormatting.GRAY))));
                container.child(buildAugmentSlot(player, category, column).pos(x, y));
            }
        }

        int slotX = PART_X;
        int frameY = GRID_TOP;
        int coreY = GRID_TOP + GRID_HEIGHT - 18;
        addLabel(container, "label.frame", frameY - LABEL_HEIGHT - 2);
        addLabel(container, "label.core", coreY - LABEL_HEIGHT - 2);
        container.child(
            new ItemSlot()
                .slot(
                    new MTEModificationTable.LockingSlot(machine.getPartsHandler(), FRAME)
                        .setCanTake(() -> machine.getInstalledAugments() == 0 && machine.getCoreStack() == null)
                        .slotGroup("parts")
                        .filter(stack -> stack.getItem() instanceof ItemAugmentFrame)
                        .changeListener((newItem, onlyAmountChanged, client, init) -> machine.updateFrameSlot(newItem)))
                .pos(slotX, frameY)
                .widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN_SLOT)
                .setEnabledIf(slot -> machine.getArmorStack() != null)
                .background(
                    GTGuiTextures.MODIFICATION_TABLE_SLOT_PART,
                    whenEmpty(
                        machine::getFrameStack,
                        GTGuiTextures.MODIFICATION_TABLE_ICON_FRAME.asIcon()
                            .size(16, 16)))
                .tooltip(tooltip -> tooltip.addLine(text("label.frame"))));

        container.child(
            new Widget<>().pos(slotX + 4, frameY + 21)
                .size(10, 19)
                .widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN)
                .background(
                    new DynamicDrawable(
                        () -> machine.getFrameStack() != null ? GTGuiTextures.MODIFICATION_TABLE_CHEVRONS_LIT
                            : GTGuiTextures.MODIFICATION_TABLE_CHEVRONS))
                .setEnabledIf(widget -> machine.getArmorStack() != null));

        container.child(
            new Widget<>().pos(slotX, coreY)
                .size(18, 18)
                .widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN)
                .background(GTGuiTextures.MODIFICATION_TABLE_SLOT_LOCKED)
                .setEnabledIf(widget -> machine.getArmorStack() != null && machine.getFrameStack() == null)
                .tooltip(tooltip -> tooltip.addLine(text("error.no_frame").style(EnumChatFormatting.GRAY))));
        container.child(
            new ItemSlot()
                .slot(
                    new MTEModificationTable.LockingSlot(machine.getPartsHandler(), CORE)
                        .setCanTake(() -> machine.getInstalledAugments() == 0)
                        .slotGroup("parts")
                        .filter(stack -> stack.getItem() instanceof ItemAugmentCore)
                        .changeListener((newItem, onlyAmountChanged, client, init) -> machine.updateCoreSlot(newItem)))
                .pos(slotX, coreY)
                .widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN_SLOT)
                .setEnabledIf(slot -> machine.getArmorStack() != null && machine.getFrameStack() != null)
                .background(
                    GTGuiTextures.MODIFICATION_TABLE_SLOT_PART,
                    whenEmpty(
                        machine::getCoreStack,
                        GTGuiTextures.MODIFICATION_TABLE_ICON_CORE.asIcon()
                            .size(16, 16)))
                .tooltip(tooltip -> tooltip.addLine(text("label.core"))));
    }

    private static void addCategoryTab(ParentWidget<?> container, AugmentCategory category, int x, int y) {
        container.child(
            new Widget<>().pos(x, y + 1)
                .size(3, 16)
                .widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN)
                .background(categoryTab(category))
                .tooltip(tooltip -> tooltip.addLine(categoryName(category))));
    }

    private ItemSlot buildAugmentSlot(EntityPlayer player, AugmentCategory category, int column) {
        Rectangle flash = new Rectangle();
        IDrawable valid = colored(ColorUtils.modificationTableSlotValid);
        IDrawable invalid = colored(ColorUtils.modificationTableSlotInvalid);
        int index = column + LARGEST_FRAME * category.ordinal();

        return new ItemSlot().slot(
            new MTEModificationTable.AugmentSlot(machine, index).slotGroup("augment" + category.name())
                .filter(stack -> machine.installProblem(stack, category) == null)
                .changeListener(
                    (newItem, onlyAmountChanged, client, init) -> machine.updateAugmentSlot(newItem, category, column)))
            .setEnabledIf(slot -> machine.hasAugmentSlot(category, column))
            .widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN_SLOT)
            .background(categorySlot(category))
            .overlay(new DynamicDrawable(() -> {
                long elapsed = System.currentTimeMillis() - flashStart[index];
                if (elapsed >= 0 && elapsed < FLASH_MILLIS) {
                    int step = (int) (elapsed * FLASH_STEPS / FLASH_MILLIS);
                    int alpha = 0xA0 * (FLASH_STEPS - step) / FLASH_STEPS;
                    return flash.setColor(alpha << 24 | rgb(ColorUtils.modificationTableFlash));
                }
                ItemStack held = heldAugment(player);
                if (held == null || machine.getAugmentsHandler()
                    .getStackInSlot(index) != null) return null;
                return machine.installProblem(held, category) != null ? invalid : valid;
            }))
            .tooltipAutoUpdate(true)
            .tooltipDynamic(tooltip -> {
                ItemStack held = heldAugment(player);
                if (held == null) return;
                IKey problem = machine.installProblem(held, category);
                if (problem != null) tooltip.addLine(problem.style(EnumChatFormatting.RED));
            });
    }

    private void addCosmeticsPage(ParentWidget<?> container, PanelSyncManager syncManager) {
        for (MechArmorCosmetics.Channel channel : MechArmorCosmetics.Channel.VALUES) {
            IntSyncValue sync = new IntSyncValue(
                () -> machine.getColor(channel),
                color -> { if (!NetworkUtils.isClient()) machine.setColor(channel, color); }).allowC2S();
            syncManager.syncValue("color_" + channel.getKey(), sync);
            colorSyncs[channel.ordinal()] = sync;
        }
        BooleanSyncValue applyAllSync = new BooleanSyncValue(machine::isApplyAll, machine::setApplyAll).allowC2S();
        syncManager.syncValue("apply_all", applyAllSync);
        EnumSyncValue<MechArmorStyle.Helmet, ?> helmetSync = new EnumSyncValue<>(
            MechArmorStyle.Helmet.class,
            machine::getHelmetStyle,
            machine::setHelmetStyle).allowC2S();
        syncManager.syncValue("helmet_style", helmetSync);
        EnumSyncValue<MechArmorStyle.Sleeves, ?> sleevesSync = new EnumSyncValue<>(
            MechArmorStyle.Sleeves.class,
            machine::getSleevesStyle,
            machine::setSleevesStyle).allowC2S();
        syncManager.syncValue("sleeves_style", sleevesSync);

        IKey noArmor = text("error.no_armor");
        IKey needsFrame = text("info.needs_frame").style(EnumChatFormatting.ITALIC);
        container.child(
            new TextWidget<>(IKey.dynamicKey(() -> machine.getArmorStack() == null ? noArmor : needsFrame))
                .widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN)
                .alignment(Alignment.Center)
                .pos(SCREEN_X + (SCREEN_WIDTH - MESSAGE_WIDTH) / 2, SCREEN_Y)
                .size(MESSAGE_WIDTH, SCREEN_HEIGHT)
                .setEnabledIf(widget -> !machine.hasFrame()));

        PagedWidget.Controller views = new PagedWidget.Controller();
        ParentWidget<?> colorsView = new ParentWidget<>().size(GUI_WIDTH, SCREEN_Y + SCREEN_HEIGHT);
        ParentWidget<?> augmentsView = new ParentWidget<>().size(GUI_WIDTH, SCREEN_Y + SCREEN_HEIGHT);
        ParentWidget<?> framed = new ParentWidget<>().pos(0, 0)
            .size(GUI_WIDTH, SCREEN_Y + SCREEN_HEIGHT)
            .setEnabledIf(widget -> machine.hasFrame());
        container.child(framed);
        framed.child(
            new PagedWidget<>().pos(0, 0)
                .size(GUI_WIDTH, SCREEN_Y + SCREEN_HEIGHT)
                .controller(views)
                .addPage(colorsView)
                .addPage(augmentsView));

        int halfWidth = (CONTENT_WIDTH - GAP) / 2;
        addViewButton(framed, views, 0, CONTENT_X, halfWidth, "button.colors");
        addViewButton(framed, views, 1, CONTENT_X + halfWidth + GAP, halfWidth, "button.augments");
        addCircuit(colorsView, GTGuiTextures.MODIFICATION_TABLE_CIRCUIT);
        addCircuit(augmentsView, GTGuiTextures.MODIFICATION_TABLE_CIRCUIT);
        addColorTools(colorsView, applyAllSync);
        addStyleRow(colorsView, helmetSync, machine::getHelmetStyle, MechArmorStyle.Helmet.VALUES, ArmorType.Helmet);
        addStyleRow(
            colorsView,
            sleevesSync,
            machine::getSleevesStyle,
            MechArmorStyle.Sleeves.VALUES,
            ArmorType.Chestplate);
        addAugmentVisibility(augmentsView);
    }

    private static void addCircuit(ParentWidget<?> container, IDrawable circuit) {
        container.child(
            new Widget<>().pos(SCREEN_X + 2, SCREEN_Y + 2)
                .size(SCREEN_WIDTH - 4, SCREEN_HEIGHT - 4)
                .background(circuit)
                .widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN));
    }

    private static void addViewButton(ParentWidget<?> container, PagedWidget.Controller views, int index, int x,
        int width, String key) {
        container.child(
            new PageButton(index, views).pos(x, CONTENT_TOP)
                .size(width, 14)
                .widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN_TOGGLE)
                .overlay(text(key)));
    }

    private void addColorTools(ParentWidget<?> container, BooleanSyncValue applyAllSync) {
        for (MechArmorCosmetics.Channel channel : MechArmorCosmetics.Channel.VALUES) {
            int index = channel.ordinal();
            int x = CONTENT_X + index * (CHIP_WIDTH + GAP);
            container.child(
                new SelectButton().pos(x, VIEW_TOP)
                    .size(CHIP_WIDTH, 16)
                    .widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN_TOGGLE)
                    .value(new BoolValue.Dynamic(() -> editingChannel == index, selected -> editingChannel = index)));
            Rectangle swatch = new Rectangle();
            container.child(
                new Widget<>().pos(x + 5, VIEW_TOP + 4)
                    .size(8, 8)
                    .background(
                        colored(ColorUtils.modificationTableSwatchBorder),
                        new DynamicDrawable(() -> swatch.setColor(0xFF000000 | displayColor(channel))).asIcon()
                            .margin(1)));
            container.child(
                new TextWidget<>(IKey.lang(channel.getTranslationKey()))
                    .widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN)
                    .pos(x + 17, VIEW_TOP + 4));
        }

        container.child(
            new ColorSquare().pos(CONTENT_X, PICKER_TOP)
                .size(PICKER_SIZE, PICKER_SIZE));
        int hueX = CONTENT_X + PICKER_SIZE + GAP;
        container.child(
            new SliderWidget().setAxis(GuiAxis.Y)
                .pos(hueX, PICKER_TOP)
                .size(8, PICKER_SIZE)
                .bounds(0, 360)
                .background(new HueBar(GuiAxis.Y))
                .sliderTexture(colored(ColorUtils.modificationTableSliderHandle))
                .sliderSize(8, 2)
                .value(new DoubleValue.Dynamic(() -> {
                    syncEditor();
                    return editHue;
                }, hue -> {
                    editHue = hue;
                    queueEdit();
                })));

        int sideX = hueX + 8 + GAP;
        int sideWidth = CONTENT_X + CONTENT_WIDTH - sideX;
        Rectangle preview = new Rectangle();
        container.child(
            new Widget<>().pos(sideX, PICKER_TOP)
                .size(sideWidth, 20)
                .background(
                    colored(ColorUtils.modificationTableSwatchBorder),
                    new DynamicDrawable(() -> preview.setColor(0xFF000000 | displayColor(editingChannel()))).asIcon()
                        .margin(1)));
        container.child(
            new TextFieldWidget().pos(sideX, PICKER_TOP + 20 + GAP)
                .size(sideWidth, 14)
                .widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN_TEXT_FIELD)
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
                .widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN_BUTTON)
                .overlay(text("button.reset"))
                .onMousePressed(mouseButton -> {
                    queuedColor = -1;
                    colorSyncs[editingChannel].setIntValue(MechArmorCosmetics.DEFAULT, true, true);
                    editorKey = -1;
                    return true;
                })
                .tooltip(tooltip -> tooltip.addLine(text("button.reset.tooltip").style(EnumChatFormatting.GRAY))));
        container.child(
            new ToggleButton().pos(sideX + halfWidth + GAP, buttonY)
                .size(sideWidth - halfWidth - GAP, 16)
                .widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN_TOGGLE)
                .value(applyAllSync)
                .overlay(text("button.all"))
                .tooltip(tooltip -> tooltip.addLine(text("button.all.tooltip").style(EnumChatFormatting.GRAY))));
    }

    private <E extends Enum<E> & MechArmorStyle.Style> void addStyleRow(ParentWidget<?> container,
        EnumSyncValue<E, ?> sync, Supplier<E> current, E[] values, ArmorType type) {
        for (int i = 0; i < values.length; i++) {
            E value = values[i];
            container.child(
                new SelectButton().pos(CONTENT_X + i * (CHIP_WIDTH + GAP), STYLE_TOP)
                    .size(CHIP_WIDTH, 16)
                    .widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN_TOGGLE)
                    .value(new BoolValue.Dynamic(() -> current.get() == value, selected -> sync.setValue(value)))
                    .overlay(IKey.lang(value.getTranslationKey()))
                    .setEnabledIf(widget -> MTEModificationTable.PIECE_TYPES[machine.getSelected()] == type));
        }
    }

    private void addAugmentVisibility(ParentWidget<?> container) {
        IDrawable hiddenDim = colored(ColorUtils.modificationTableHiddenDim);
        for (AugmentCategory category : AugmentCategory.VALUES) {
            int y = VISIBILITY_TOP + category.ordinal() * ROW_STEP;
            addCategoryTab(container, category, VISIBILITY_GRID_X, y);
            for (int column = 0; column < LARGEST_FRAME; column++) {
                int x = VISIBILITY_GRID_X + 5 + column * 18;
                int index = column + LARGEST_FRAME * category.ordinal();
                int slot = column;
                container.child(
                    new Widget<>().pos(x, y)
                        .size(18, 18)
                        .widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN)
                        .background(GTGuiTextures.MODIFICATION_TABLE_SLOT_LOCKED)
                        .setEnabledIf(widget -> !machine.hasAugmentSlot(category, slot)));
                container.child(
                    new SlotLikeButtonWidget(
                        () -> machine.getAugmentsHandler()
                            .getStackInSlot(index)).pos(x, y)
                                .size(18, 18)
                                .widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN_SLOT)
                                .background(categorySlot(category))
                                .overlay(
                                    new DynamicDrawable(() -> machine.isHiddenAt(index) ? hiddenDim : null),
                                    new DynamicDrawable(() -> machine.isHiddenAt(index) ? HIDDEN_ICON : null))
                                .setEnabledIf(widget -> machine.hasAugmentSlot(category, slot))
                                .syncHandler(
                                    new InteractionSyncHandler().setOnMousePressed(
                                        mouse -> { if (!mouse.isClient()) machine.toggleHidden(category, slot); }))
                                .tooltipAutoUpdate(true)
                                .tooltipDynamic(tooltip -> {
                                    ItemStack stack = machine.getAugmentsHandler()
                                        .getStackInSlot(index);
                                    if (stack == null) return;
                                    tooltip.addLine(IKey.str(stack.getDisplayName()));
                                    tooltip.addLine(
                                        text(machine.isHiddenAt(index) ? "info.augment_hidden" : "info.augment_shown")
                                            .style(EnumChatFormatting.GRAY));
                                }));
            }
        }

        String[] keys = { "button.show_all", "button.hide_all" };
        for (int i = 0; i < keys.length; i++) {
            boolean hide = i == 1;
            container.child(
                new ButtonWidget<>().pos(VISIBILITY_X, VISIBILITY_TOP + 1 + i * ROW_STEP)
                    .size(VISIBILITY_BUTTON_WIDTH, 16)
                    .widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_SCREEN_BUTTON)
                    .overlay(text(keys[i]))
                    .syncHandler(
                        new InteractionSyncHandler()
                            .setOnMousePressed(mouse -> { if (!mouse.isClient()) machine.setAllHidden(hide); })));
        }
    }

    private MechArmorCosmetics.Channel editingChannel() {
        return MechArmorCosmetics.Channel.VALUES[editingChannel];
    }

    private int displayColor(MechArmorCosmetics.Channel channel) {
        int color = machine.getColor(channel);
        if (color != MechArmorCosmetics.DEFAULT) return color;
        if (channel == MechArmorCosmetics.Channel.MESH) return rgb(ColorUtils.modificationTableMeshDefault);
        ArmorState state = machine.cachedState(machine.getSelected());
        if (state == null || state.frame == null) return rgb(ColorUtils.modificationTableNoFrame);
        short[] frame = state.frame.getColor();
        return frame[0] << 16 | frame[1] << 8 | frame[2];
    }

    private void syncEditor() {
        flushEdit();
        int key = machine.getSelected() * 8 + editingChannel;
        int shown = displayColor(editingChannel());
        boolean waiting = (queuedColor >= 0 || pendingColor >= 0 && shown != pendingColor)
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

    private void queueEdit() {
        queuedColor = editedColor();
        pendingSince = System.currentTimeMillis();
        flushEdit();
    }

    private void flushEdit() {
        if (queuedColor < 0) return;
        long now = System.currentTimeMillis();
        if (now - lastColorSent < COLOR_SEND_MILLIS) return;
        pendingColor = queuedColor;
        queuedColor = -1;
        lastColorSent = now;
        colorSyncs[editingChannel].setIntValue(pendingColor, true, true);
    }

    private static @Nullable ItemStack heldAugment(EntityPlayer player) {
        ItemStack held = player.inventory.getItemStack();
        return held != null && held.getItem() instanceof ItemAugment ? held : null;
    }

    public static IKey pieceName(ArmorType type) {
        return text(
            "label." + type.name()
                .toLowerCase(Locale.ROOT));
    }

    public static IKey categoryName(AugmentCategory category) {
        return text(
            "label." + category.name()
                .toLowerCase(Locale.ROOT));
    }

    private static IDrawable whenEmpty(Supplier<ItemStack> stack, IDrawable icon) {
        return new DynamicDrawable(() -> stack.get() == null ? icon : null);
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
            queueEdit();
        }
    }
}
