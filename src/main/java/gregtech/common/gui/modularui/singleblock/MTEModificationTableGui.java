package gregtech.common.gui.modularui.singleblock;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static gregtech.common.tileentities.machines.basic.MTEModificationTable.AUGMENT_SLOTS_COUNT;
import static gregtech.common.tileentities.machines.basic.MTEModificationTable.CORE;
import static gregtech.common.tileentities.machines.basic.MTEModificationTable.FRAME;
import static gregtech.common.tileentities.machines.basic.MTEModificationTable.LARGEST_FRAME;
import static gregtech.common.tileentities.machines.basic.MTEModificationTable.PIECES;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.cleanroommc.modularui.api.GuiAxis;
import com.cleanroommc.modularui.api.IThemeApi;
import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.drawable.DynamicDrawable;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.drawable.HueBar;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.drawable.Stencil;
import com.cleanroommc.modularui.drawable.UITexture;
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
import com.cleanroommc.modularui.value.sync.EnumSyncValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.InteractionSyncHandler;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widget.SingleChildWidget;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.PageButton;
import com.cleanroommc.modularui.widgets.PagedWidget;
import com.cleanroommc.modularui.widgets.SliderWidget;
import com.cleanroommc.modularui.widgets.SlotGroupWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import com.google.common.collect.Lists;
import com.gtnewhorizon.gtnhlib.color.ColorResource;

import cpw.mods.fml.relauncher.Side;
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
import gregtech.common.items.armor.MechArmorAugmentModels;
import gregtech.common.items.armor.MechArmorCosmetics;
import gregtech.common.items.armor.MechArmorStyle;
import gregtech.common.modularui2.sync.LinkedBoolValue;
import gregtech.common.modularui2.widget.ArmorDisplayWidget;
import gregtech.common.modularui2.widget.SelectButton;
import gregtech.common.modularui2.widget.SlotLikeButtonWidget;
import gregtech.common.tileentities.machines.basic.MTEModificationTable;

public class MTEModificationTableGui {

    private static final long FLASH_MILLIS = 350;
    private static final int FLASH_STEPS = 6;
    private static final int FLASH_ALPHA = 0xA0;
    private static final long COLOR_SEND_MILLIS = 100;

    private static final int GUI_WIDTH = 198;
    private static final int GUI_HEIGHT = 203;
    private static final int MARGIN = 5;
    private static final int GAP = 3;
    private static final int SECTION_GAP = 5;
    private static final int PARTS_PER_ROW = 3;
    private static final int WINDOW_HEIGHT = 110;
    private static final int ARMOR_WINDOW_WIDTH = 56;
    private static final int BOARD_WIDTH = 101;
    private static final int ARMOR_TOP = 34;
    private static final int ARMOR_BOTTOM = 7;
    private static final int LABEL_HEIGHT = 11;
    private static final int PADDING = 3;
    private static final int PART_LABEL_WIDTH = 30;
    private static final int BUTTON_HEIGHT = 15;
    private static final int CHANNEL_HEIGHT = 19;
    private static final int PICKER_WIDTH = 59;
    private static final int PICKER_HEIGHT = 82;
    private static final int HEX_PADDING = 2;

    private final MTEModificationTable machine;
    private final long[] flashStart = new long[AUGMENT_SLOTS_COUNT];
    private PanelSyncManager syncManager;
    private int editingChannel;
    private double editHue;
    private double editSaturation;
    private double editValue;
    private int editorKey = -1;
    private int pendingColor = -1;
    private long pendingSince;
    private int queuedColor = -1;
    private boolean queuedForEveryPiece;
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
        this.syncManager = syncManager;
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

        PagedWidget.Controller pages = new PagedWidget.Controller();
        return panel.child(SlotGroupWidget.playerInventory(true))
            .child(
                Flow.row()
                    .pos(MARGIN, MARGIN)
                    .coverChildren()
                    .childPadding(GAP)
                    .child(createPieceColumn(selectedSync))
                    .child(createArmorWindow(player))
                    .child(
                        new PagedWidget<>().size(BOARD_WIDTH, WINDOW_HEIGHT)
                            .controller(pages)
                            .addPage(createAugmentPage(player))
                            .addPage(createStylePage(syncManager))
                            .addPage(createColorPage(syncManager))
                            .addPage(createVisibilityPage(syncManager))))
            .child(createPageTabs(pages, uiSettings));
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

    private static IWidget createPageTabs(PagedWidget.Controller pages, UISettings uiSettings) {
        Flow column = Flow.column()
            .coverChildren()
            .leftRel(1F, -3, 0F)
            .top(8)
            .childPadding(2)
            .child(createPageTab(pages, 0, -1, "augments", GTGuiTextures.MODIFICATION_TABLE_ICON_AUGMENT, 14, 14))
            .child(createPageTab(pages, 1, 0, "style", GTGuiTextures.MODIFICATION_TABLE_ICON_WRENCH, 14, 14))
            .child(createPageTab(pages, 2, 0, "colors", GTGuiTextures.MODIFICATION_TABLE_ICON_PALETTE, 16, 14))
            .child(createPageTab(pages, 3, 1, "visibility", GTGuiTextures.MODIFICATION_TABLE_ICON_VISIBILITY, 16, 10));
        uiSettings.getRecipeViewerSettings()
            .addExclusionArea(column);
        return column;
    }

    private static IWidget createPageTab(PagedWidget.Controller pages, int page, int location, String name,
        UITexture icon, int iconWidth, int iconHeight) {
        return new PageButton(page, pages).tab(GTGuiTextures.MODIFICATION_TABLE_TAB, location)
            .overlay(
                icon.asIcon()
                    .size(iconWidth, iconHeight))
            .tooltip(tooltip -> tooltip.addLine(text("button.page_" + name + ".tooltip")));
    }

    private Flow createPieceColumn(IntSyncValue selectedSync) {
        return Flow.column()
            .coverChildren()
            .childPadding(2)
            .children(
                PIECES,
                piece -> Flow.row()
                    .coverChildren()
                    .childPadding(1)
                    .child(createPieceSlot(piece))
                    .child(createPieceButton(selectedSync, piece)));
    }

    private IWidget createPieceSlot(int piece) {
        return new ItemSlot().slot(
            new ModularSlot(machine.getArmorHandler(), piece).slotGroup("armor")
                .filter(
                    stack -> MTEModificationTable.isPieceFor(stack, piece) && machine.getArmorHandler()
                        .canHold(piece))
                .changeListener(
                    (newItem, onlyAmountChanged, client, init) -> {
                        if (!client) machine.onArmorChanged(piece, newItem, init);
                    }))
            .overlay(
                whenEmpty(
                    () -> machine.getArmorHandler()
                        .getStackInSlot(piece),
                    emptyArmorIcon(MTEModificationTable.PIECE_TYPES[piece])));
    }

    private IWidget createPieceButton(IntSyncValue selectedSync, int piece) {
        return new SelectButton().size(6, ItemSlot.SIZE)
            .value(LinkedBoolValue.of(selectedSync, piece))
            .tooltipAutoUpdate(true)
            .tooltipDynamic(tooltip -> {
                tooltip.addLine(pieceName(MTEModificationTable.PIECE_TYPES[piece]));
                boolean empty = machine.getArmorHandler()
                    .getStackInSlot(piece) == null;
                IKey info = empty ? text("info.empty")
                    : text("info.augments", formatNumber(machine.augmentCount(piece)));
                tooltip.addLine(info.style(EnumChatFormatting.GRAY));
            });
    }

    private IWidget createArmorWindow(EntityPlayer player) {
        return new ParentWidget<>().size(ARMOR_WINDOW_WIDTH, WINDOW_HEIGHT)
            .padding(1)
            .background(GTGuiTextures.MODIFICATION_TABLE_ARMOR_WINDOW)
            .child(
                new ArmorDisplayWidget(player).full()
                    .padding(0, 0, ARMOR_TOP, ARMOR_BOTTOM))
            .child(
                createLabel(IKey.dynamicKey(() -> pieceName(selectedType()))).widthRel(1F)
                    .top(PADDING));
    }

    private static TextWidget<?> createLabel(IKey key) {
        return new TextWidget<>(key).widgetTheme(GTWidgetThemes.MODIFICATION_TABLE_LABEL)
            .height(LABEL_HEIGHT)
            .textAlign(Alignment.TopCenter);
    }

    private static TextWidget<?> createPartLabel(String key, BooleanSupplier available) {
        return createLabel(text(key)).width(PART_LABEL_WIDTH)
            .onUpdateListener(
                label -> label.widgetTheme(
                    available.getAsBoolean() ? GTWidgetThemes.MODIFICATION_TABLE_LABEL
                        : GTWidgetThemes.MODIFICATION_TABLE_LABEL_DISABLED));
    }

    private IWidget createAugmentPage(EntityPlayer player) {
        return Flow.column()
            .mainAxisAlignment(Alignment.MainAxis.CENTER)
            .crossAxisAlignment(Alignment.CrossAxis.END)
            .paddingRight(PADDING)
            .childPadding(GAP)
            .background(GTGuiTextures.MODIFICATION_TABLE_BOARD)
            .child(createPartRow(player))
            .child(createAugmentGrid((category, column) -> createAugmentSlot(player, category, column)));
    }

    private Flow createPartRow(EntityPlayer player) {
        BooleanSupplier hasArmor = () -> machine.getArmorStack() != null;
        BooleanSupplier hasFrame = () -> hasArmor.getAsBoolean() && machine.getFrameStack() != null;
        MTEModificationTable.LockingSlot frame = new MTEModificationTable.LockingSlot(machine.getPartsHandler(), FRAME)
            .setCanTake(() -> machine.getInstalledAugments() == 0 && machine.getCoreStack() == null);
        frame.filter(stack -> stack.getItem() instanceof ItemAugmentFrame)
            .changeListener((newItem, onlyAmountChanged, client, init) -> machine.updateFrameSlot(newItem));
        MTEModificationTable.LockingSlot core = new MTEModificationTable.LockingSlot(machine.getPartsHandler(), CORE)
            .setCanTake(() -> machine.getInstalledAugments() == 0);
        core.filter(stack -> stack.getItem() instanceof ItemAugmentCore)
            .changeListener((newItem, onlyAmountChanged, client, init) -> machine.updateCoreSlot(newItem));

        return Flow.row()
            .coverChildren()
            .crossAxisAlignment(Alignment.CrossAxis.END)
            .child(createPart(frame, "label.frame", GTGuiTextures.MODIFICATION_TABLE_ICON_FRAME, hasArmor))
            .child(
                new Widget<>().size(ItemSlot.SIZE)
                    .overlay(
                        litWhen(hasFrame, GTGuiTextures.MODIFICATION_TABLE_CHEVRONS).asIcon()
                            .size(12, 8)))
            .child(createPart(core, "label.core", GTGuiTextures.MODIFICATION_TABLE_ICON_CORE, hasFrame))
            .child(createRemoveButton(player).marginLeft(ItemSlot.SIZE));
    }

    private IWidget createPart(ModularSlot slot, String label, UITexture icon, BooleanSupplier available) {
        return new ParentWidget<>().size(ItemSlot.SIZE, LABEL_HEIGHT + ItemSlot.SIZE)
            .child(
                createPartLabel(label, available).horizontalCenter()
                    .top(0))
            .child(createPartSlot(slot, label, icon, available).bottom(0));
    }

    private SingleChildWidget<?> createPartSlot(ModularSlot slot, String label, UITexture icon,
        BooleanSupplier available) {
        return createLockableSlot(
            new ItemSlot().slot(slot.slotGroup("parts"))
                .background(GTGuiTextures.MODIFICATION_TABLE_SLOT_PART, whenEmpty(slot::getStack, icon))
                .setEnabledIf(widget -> available.getAsBoolean())
                .tooltip(tooltip -> tooltip.addLine(text(label))),
            () -> text(machine.getArmorStack() == null ? "error.no_armor" : "error.no_frame"));
    }

    private static SingleChildWidget<?> createLockableSlot(IWidget slot, Supplier<IKey> lockedReason) {
        return new SingleChildWidget<>().size(ItemSlot.SIZE)
            .background(GTGuiTextures.MODIFICATION_TABLE_SLOT_LOCKED)
            .child(slot)
            .tooltipAutoUpdate(true)
            .tooltipDynamic(
                tooltip -> tooltip.addLine(
                    lockedReason.get()
                        .style(EnumChatFormatting.GRAY)));
    }

    private ButtonWidget<?> createRemoveButton(EntityPlayer player) {
        IDrawable eject = GTGuiTextures.MODIFICATION_TABLE_ICON_EJECT.asIcon()
            .size(10, 9);
        IDrawable ejectAll = GTGuiTextures.MODIFICATION_TABLE_ICON_EJECT_ALL.asIcon()
            .size(10, 9);
        return createShiftButton().size(ItemSlot.SIZE)
            .overlay(new DynamicDrawable(() -> isShiftHeld() ? ejectAll : eject))
            .syncHandler(new InteractionSyncHandler().setOnMousePressed(mouse -> {
                if (mouse.isClient()) return;
                if (mouse.shift) machine.removeEverything(player);
                else machine.removeAllAugments(player);
            }))
            .tooltipAutoUpdate(true)
            .tooltipDynamic(tooltip -> {
                if (isShiftHeld()) {
                    tooltip.addLine(text("button.remove_all.tooltip"));
                    tooltip.addLine(text("button.remove_all.detail.tooltip").style(EnumChatFormatting.GRAY));
                    return;
                }
                tooltip.addLine(text("button.remove_augments.tooltip"));
            });
    }

    private Flow createAugmentGrid(BiFunction<AugmentCategory, Integer, IWidget> slotCreator) {
        return Flow.column()
            .coverChildren()
            .children(
                Arrays.asList(AugmentCategory.VALUES),
                category -> Flow.row()
                    .coverChildren()
                    .childPadding(2)
                    .child(
                        new Widget<>().size(3, 16)
                            .background(litWhen(() -> machine.getCoreStack() != null, categoryBar(category)))
                            .tooltip(tooltip -> tooltip.addLine(categoryName(category))))
                    .child(
                        Flow.row()
                            .coverChildren()
                            .children(
                                LARGEST_FRAME,
                                column -> createLockableSlot(
                                    slotCreator.apply(category, column),
                                    () -> machine.lockedReason(category)))));
    }

    private IWidget createAugmentSlot(EntityPlayer player, AugmentCategory category, int column) {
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
            .background(categorySlot(category))
            .overlay(new DynamicDrawable(() -> {
                long elapsed = System.currentTimeMillis() - flashStart[index];
                if (elapsed >= 0 && elapsed < FLASH_MILLIS) {
                    int step = (int) (elapsed * FLASH_STEPS / FLASH_MILLIS);
                    int alpha = FLASH_ALPHA * (FLASH_STEPS - step) / FLASH_STEPS;
                    return flash.setColor(Color.withAlpha(ColorUtils.modificationTableFlash.getColor(), alpha));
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

    private IWidget createStylePage(PanelSyncManager syncManager) {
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

        return new ParentWidget<>().full()
            .padding(PADDING)
            .background(GTGuiTextures.MODIFICATION_TABLE_BOARD)
            .child(createNotice(text("error.no_armor")).setEnabledIf(widget -> machine.getArmorStack() == null))
            .child(
                Flow.column()
                    .childPadding(SECTION_GAP)
                    .collapseDisabledChild()
                    .setEnabledIf(widget -> machine.getArmorStack() != null)
                    .child(createStyleGroup(ArmorType.Helmet, helmetSync, MechArmorStyle.Helmet.VALUES))
                    .child(createStyleGroup(ArmorType.Chestplate, sleevesSync, MechArmorStyle.Sleeves.VALUES))
                    .child(createGroup("label.parts", createPartRows()))
                    .child(
                        createGroup("label.lights", createLightsRow())
                            .setEnabledIf(widget -> machine.hasFrame() && machine.hasLights())));
    }

    private static TextWidget<?> createNotice(IKey message) {
        return new TextWidget<>(message).full()
            .textAlign(Alignment.Center);
    }

    private static Flow createGroup(String label, IWidget controls) {
        return Flow.column()
            .coverChildrenHeight()
            .child(createLabel(text(label)).widthRel(1F))
            .child(controls);
    }

    private static Flow createButtonRow() {
        return Flow.row()
            .height(BUTTON_HEIGHT)
            .childPadding(1);
    }

    private <E extends Enum<E> & MechArmorStyle.Style> IWidget createStyleGroup(ArmorType type,
        EnumSyncValue<E, ?> sync, E[] styles) {
        return createGroup(
            "label.style",
            createButtonRow().children(
                Arrays.asList(styles),
                style -> new SelectButton().heightRel(1F)
                    .expanded()
                    .value(LinkedBoolValue.of(sync, style))
                    .overlay(IKey.lang(style.getTranslationKey())))).setEnabledIf(widget -> selectedType() == type);
    }

    private IWidget createPartRows() {
        Flow rows = Flow.column()
            .coverChildrenHeight()
            .childPadding(1)
            .collapseDisabledChild()
            .child(
                createNotice(text("info.frame_missing")).height(BUTTON_HEIGHT)
                    .setEnabledIf(widget -> !machine.hasFrame()));
        for (ArmorType type : MTEModificationTable.PIECE_TYPES) {
            List<MechArmorStyle.Part> parts = Arrays.stream(MechArmorStyle.Part.VALUES)
                .filter(part -> part.getArmorType() == type)
                .collect(Collectors.toList());
            for (List<MechArmorStyle.Part> row : Lists.partition(parts, PARTS_PER_ROW)) {
                rows.child(
                    createButtonRow().children(row, this::createPartSwitch)
                        .setEnabledIf(widget -> machine.hasFrame() && selectedType() == type));
            }
        }
        return rows;
    }

    private IWidget createPartSwitch(MechArmorStyle.Part part) {
        return createSwitch(() -> machine.hasPart(part), false).overlay(IKey.lang(part.getTranslationKey()))
            .syncHandler(
                new InteractionSyncHandler()
                    .setOnMousePressed(mouse -> { if (!mouse.isClient()) machine.togglePart(part); }));
    }

    private IWidget createLightsRow() {
        return createButtonRow().child(createLightsButton("button.lights_on", false))
            .child(createLightsButton("button.lights_off", true));
    }

    private IWidget createLightsButton(String key, boolean off) {
        return createSwitch(() -> machine.areLightsOff() == off, true).overlay(text(key))
            .syncHandler(
                new InteractionSyncHandler()
                    .setOnMousePressed(mouse -> { if (!mouse.isClient()) machine.setLightsOff(off, mouse.shift); }));
    }

    private static ButtonWidget<?> createSwitch(BooleanSupplier on, boolean shift) {
        ButtonWidget<?> button = new ButtonWidget<>().heightRel(1F)
            .expanded();
        return button.onUpdateListener(
            widget -> widget.widgetTheme(
                shift && isShiftHeld() ? GTWidgetThemes.MODIFICATION_TABLE_BUTTON_DANGER
                    : on.getAsBoolean() ? GTWidgetThemes.MODIFICATION_TABLE_BUTTON_ON : IThemeApi.BUTTON));
    }

    private IWidget createColorPage(PanelSyncManager syncManager) {
        syncManager.registerSyncedAction("set_color", Side.SERVER, packet -> {
            int channel = packet.readVarIntFromBuffer();
            int color = packet.readInt();
            boolean everyPiece = packet.readBoolean();
            if (channel < 0 || channel >= MechArmorCosmetics.Channel.VALUES.length) return;
            machine.setColor(MechArmorCosmetics.Channel.VALUES[channel], color, everyPiece);
        });
        syncManager.registerSyncedAction("reset_colors", Side.SERVER, packet -> machine.resetColors());

        IKey noArmor = text("error.no_armor");
        IKey needsFrame = text("info.needs_frame").style(EnumChatFormatting.ITALIC);
        return new ParentWidget<>().full()
            .padding(PADDING)
            .background(GTGuiTextures.MODIFICATION_TABLE_BOARD)
            .child(
                createNotice(IKey.dynamicKey(() -> machine.getArmorStack() == null ? noArmor : needsFrame))
                    .setEnabledIf(widget -> !machine.hasFrame()))
            .child(
                Flow.column()
                    .mainAxisAlignment(Alignment.MainAxis.SPACE_BETWEEN)
                    .child(
                        Flow.row()
                            .height(CHANNEL_HEIGHT)
                            .childPadding(1)
                            .setEnabledIf(widget -> machine.hasFrame())
                            .children(Arrays.asList(MechArmorCosmetics.Channel.VALUES), this::createChannelButton))
                    .child(
                        Flow.row()
                            .height(PICKER_HEIGHT)
                            .childPadding(2)
                            .setEnabledIf(widget -> machine.hasFrame())
                            .child(createColorPicker())
                            .child(createColorControls())));
    }

    private IWidget createChannelButton(MechArmorCosmetics.Channel channel) {
        return new SelectButton().heightRel(1F)
            .expanded()
            .value(
                new BoolValue.Dynamic(
                    () -> editingChannel == channel.ordinal(),
                    selected -> editingChannel = channel.ordinal()))
            .overlay(
                IKey.lang(channel.getTranslationKey())
                    .asIcon()
                    .marginBottom(6))
            .child(
                createSwatch(colored(ColorUtils.modificationTableSwatchBorder), () -> channelColor(channel)).height(5)
                    .left(3)
                    .right(3)
                    .bottom(2));
    }

    private static Widget<?> createSwatch(IDrawable border, IntSupplier color) {
        Rectangle fill = new Rectangle();
        return new Widget<>().background(
            border,
            new DynamicDrawable(() -> fill.setColor(Color.withAlpha(color.getAsInt(), 0xFF))).asIcon()
                .margin(1));
    }

    private IWidget createColorPicker() {
        return Flow.column()
            .width(PICKER_WIDTH)
            .childPadding(2)
            .child(
                Flow.row()
                    .expanded()
                    .childPadding(2)
                    .child(createColorSquare())
                    .child(createHueSlider()))
            .child(createHexField());
    }

    private SingleChildWidget<?> createPickerFrame(IWidget picker) {
        return new SingleChildWidget<>().heightRel(1F)
            .padding(1)
            .background(colored(ColorUtils.modificationTablePickerBorder))
            .child(picker);
    }

    private IWidget createColorSquare() {
        return createPickerFrame(new ColorSquare().full()).expanded();
    }

    private IWidget createHueSlider() {
        return createPickerFrame(
            new SliderWidget().setAxis(GuiAxis.Y)
                .full()
                .bounds(0, 360)
                .background(new HueBar(GuiAxis.Y))
                .sliderTexture(
                    IDrawable.of(
                        colored(ColorUtils.modificationTableCursorOuter),
                        colored(ColorUtils.modificationTableCursorInner).asIcon()
                            .margin(0, 1)))
                .sliderSize(7, 3)
                .value(new DoubleValue.Dynamic(() -> {
                    syncEditor();
                    return editHue;
                }, hue -> {
                    editHue = hue;
                    queueEdit();
                }))).width(9);
    }

    private IWidget createHexField() {
        return new TextFieldWidget().widthRel(1F)
            .height(BUTTON_HEIGHT)
            .padding(HEX_PADDING, 0)
            .setMaxLength(7)
            .setValidator(raw -> raw.startsWith("#") ? raw : "#" + raw)
            .value(new StringValue.Dynamic(() -> String.format("#%06X", displayColor(editingChannel())), raw -> {
                try {
                    int color = Integer.parseInt(raw.substring(1), 16) & 0xFFFFFF;
                    if (color == displayColor(editingChannel()) && !isShiftHeld()) return;
                    sendColor(color, isShiftHeld());
                    loadEditor(color);
                } catch (NumberFormatException | StringIndexOutOfBoundsException ignored) {}
            }));
    }

    private Flow createColorControls() {
        return Flow.column()
            .expanded()
            .childPadding(2)
            .child(
                createSwatch(colored(ColorUtils.modificationTablePickerBorder), () -> displayColor(editingChannel()))
                    .widthRel(1F)
                    .expanded())
            .child(
                createShiftButton().widthRel(1F)
                    .height(BUTTON_HEIGHT)
                    .overlay(text("button.reset"))
                    .onMousePressed(mouseButton -> {
                        queuedColor = -1;
                        if (isShiftHeld()) syncManager.callSyncedAction("reset_colors");
                        else sendColor(MechArmorCosmetics.DEFAULT, false);
                        editorKey = -1;
                        return true;
                    })
                    .tooltipAutoUpdate(true)
                    .tooltipDynamic(
                        tooltip -> tooltip.addLine(
                            text(isShiftHeld() ? "button.reset.all.tooltip" : "button.reset.tooltip")
                                .style(EnumChatFormatting.GRAY))));
    }

    private static boolean isShiftHeld() {
        return Interactable.hasShiftDown();
    }

    private static ButtonWidget<?> createShiftButton() {
        ButtonWidget<?> button = new ButtonWidget<>();
        return button.onUpdateListener(
            widget -> widget
                .widgetTheme(isShiftHeld() ? GTWidgetThemes.MODIFICATION_TABLE_BUTTON_DANGER : IThemeApi.BUTTON));
    }

    private IWidget createVisibilityPage(PanelSyncManager syncManager) {
        syncManager.registerSyncedAction(
            "toggle_hidden",
            Side.SERVER,
            packet -> machine.toggleHidden(packet.readVarIntFromBuffer()));

        return Flow.column()
            .mainAxisAlignment(Alignment.MainAxis.CENTER)
            .childPadding(GAP)
            .background(GTGuiTextures.MODIFICATION_TABLE_BOARD_VISIBILITY)
            .child(
                Flow.row()
                    .coverChildren()
                    .childPadding(GAP)
                    .child(createHideAllButton("button.show_all", false))
                    .child(createHideAllButton("button.hide_all", true)))
            .child(createAugmentGrid(this::createVisibilitySlot));
    }

    private IWidget createHideAllButton(String key, boolean hide) {
        return createShiftButton().size(46, 16)
            .overlay(text(key))
            .syncHandler(
                new InteractionSyncHandler()
                    .setOnMousePressed(mouse -> { if (!mouse.isClient()) machine.setAllHidden(hide, mouse.shift); }));
    }

    private IWidget createVisibilitySlot(AugmentCategory category, int column) {
        int index = column + LARGEST_FRAME * category.ordinal();
        IDrawable dimmed = colored(ColorUtils.modificationTableHiddenDim).asIcon()
            .margin(1);
        IDrawable hidden = IDrawable.of(
            dimmed,
            GTGuiTextures.MODIFICATION_TABLE_ICON_HIDDEN.asIcon()
                .size(10, 10)
                .alignment(Alignment.BottomRight)
                .margin(1));
        return new SlotLikeButtonWidget(() -> augmentAt(index)).size(ItemSlot.SIZE)
            .background(categorySlot(category))
            .overlay(new DynamicDrawable(() -> {
                if (augmentAt(index) == null) return null;
                if (!isShownOnArmor(index)) return dimmed;
                return machine.isHiddenAt(index) ? hidden : null;
            }))
            .setEnabledIf(widget -> machine.hasAugmentSlot(category, column))
            .onMousePressed(mouseButton -> {
                if (!isShownOnArmor(index)) return false;
                syncManager.callSyncedAction("toggle_hidden", packet -> packet.writeVarIntToBuffer(index));
                return true;
            })
            .tooltipAutoUpdate(true)
            .tooltipDynamic(tooltip -> {
                ItemStack stack = augmentAt(index);
                if (stack == null) return;
                tooltip.addLine(IKey.str(stack.getDisplayName()));
                if (!isShownOnArmor(index)) return;
                tooltip.addLine(
                    text(machine.isHiddenAt(index) ? "info.augment_hidden" : "info.augment_shown")
                        .style(EnumChatFormatting.GRAY));
            });
    }

    private @Nullable ItemStack augmentAt(int index) {
        return machine.getAugmentsHandler()
            .getStackInSlot(index);
    }

    private boolean isShownOnArmor(int index) {
        ItemStack stack = augmentAt(index);
        return stack != null && stack.getItem() instanceof ItemAugment item
            && MechArmorAugmentModels.isShownOn(item.augment, selectedType());
    }

    private ArmorType selectedType() {
        return MTEModificationTable.PIECE_TYPES[machine.getSelected()];
    }

    private MechArmorCosmetics.Channel editingChannel() {
        return MechArmorCosmetics.Channel.VALUES[editingChannel];
    }

    private int channelColor(MechArmorCosmetics.Channel channel) {
        if (channel == MechArmorCosmetics.Channel.LIGHT && machine.areLightsOff()) {
            return rgb(ColorUtils.modificationTableLightsOff);
        }
        return displayColor(channel);
    }

    private int displayColor(MechArmorCosmetics.Channel channel) {
        int color = machine.getColor(channel);
        if (color != MechArmorCosmetics.DEFAULT) return color;
        if (channel == MechArmorCosmetics.Channel.MESH) return rgb(ColorUtils.modificationTableMeshDefault);
        if (channel == MechArmorCosmetics.Channel.LIGHT && selectedType() == ArmorType.Helmet) {
            return rgb(ColorUtils.mechArmorVisor);
        }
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
        queuedForEveryPiece = isShiftHeld();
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
        sendColor(pendingColor, queuedForEveryPiece);
    }

    private void sendColor(int color, boolean everyPiece) {
        syncManager.callSyncedAction("set_color", packet -> {
            packet.writeVarIntToBuffer(editingChannel);
            packet.writeInt(color);
            packet.writeBoolean(everyPiece);
        });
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

    private static IDrawable whenEmpty(Supplier<ItemStack> stack, UITexture texture) {
        IDrawable icon = texture.asIcon()
            .size(16);
        return new DynamicDrawable(() -> stack.get() == null ? icon : null);
    }

    private static IDrawable litWhen(BooleanSupplier lit, UITexture texture) {
        IDrawable dimmed = texture.withColorOverride(ColorUtils.modificationTableDimmed.getColor());
        return new DynamicDrawable(() -> lit.getAsBoolean() ? texture : dimmed);
    }

    private static UITexture emptyArmorIcon(ArmorType type) {
        return switch (type) {
            case Helmet -> GTGuiTextures.MODIFICATION_TABLE_EMPTY_HELMET;
            case Chestplate -> GTGuiTextures.MODIFICATION_TABLE_EMPTY_CHESTPLATE;
            case Leggings -> GTGuiTextures.MODIFICATION_TABLE_EMPTY_LEGGINGS;
            case Boots -> GTGuiTextures.MODIFICATION_TABLE_EMPTY_BOOTS;
        };
    }

    private static UITexture categoryBar(AugmentCategory category) {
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
            Stencil.applyAtZero(getArea(), context);
            GuiDraw
                .drawBorderInsideLTRB(x - 3, y - 3, x + 4, y + 4, ColorUtils.modificationTableCursorOuter.getColor());
            GuiDraw
                .drawBorderInsideLTRB(x - 2, y - 2, x + 3, y + 3, ColorUtils.modificationTableCursorInner.getColor());
            Stencil.remove();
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
