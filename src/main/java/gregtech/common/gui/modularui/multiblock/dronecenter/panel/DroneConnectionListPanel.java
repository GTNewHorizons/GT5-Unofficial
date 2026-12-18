package gregtech.common.gui.modularui.multiblock.dronecenter.panel;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import org.jetbrains.annotations.Nullable;

import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.screen.RichTooltip;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.BoolValue;
import com.cleanroommc.modularui.value.ObjectValue;
import com.cleanroommc.modularui.value.StringValue;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.DynamicSyncHandler;
import com.cleanroommc.modularui.value.sync.EnumSyncValue;
import com.cleanroommc.modularui.value.sync.GenericListSyncHandler;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.InteractionSyncHandler;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.widget.EmptyWidget;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widget.scroll.VerticalScrollData;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.CycleButtonWidget;
import com.cleanroommc.modularui.widgets.DynamicSyncedWidget;
import com.cleanroommc.modularui.widgets.ItemDisplayWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.ToggleButton;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;

import gregtech.GTMod;
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.common.data.drone.CameraViewportClientManager;
import gregtech.common.gui.modularui.multiblock.dronecenter.DroneCenterGuiUtil;
import gregtech.common.gui.modularui.multiblock.dronecenter.sync.DroneConnectionSyncHandler;
import gregtech.common.gui.modularui.multiblock.dronecenter.widget.DroneListWidget;
import gregtech.common.gui.modularui.widget.UpdatableToggleButton;
import gregtech.common.modularui2.sync.LinkedBoolValue;
import gregtech.common.modularui2.widget.SelectButton;
import gregtech.common.tileentities.machines.multi.drone.DroneConnection;
import gregtech.common.tileentities.machines.multi.drone.MTEDroneCenter;

public class DroneConnectionListPanel extends ModularPanel {

    private static final int BUTTON_SIZE = 16;
    private static final int ROW_HEIGHT = 18;

    private final MTEDroneCenter center;
    private final boolean isClient;
    private final DroneConnectionSyncHandler connectionSync;
    private final GenericListSyncHandler<String> groupNamesSync;
    private final DynamicSyncHandler groupHandler;
    private final DynamicSyncHandler titleBarHandler;
    private final DroneListWidget listWidget;
    private final List<DroneConnection> shownConnections = new ArrayList<>();
    IPanelHandler productionPanel;
    IPanelHandler cameraObservePanel;
    private final IPanelHandler machineListPanel;

    public DroneConnectionListPanel(PanelSyncManager syncManager, MTEDroneCenter center, IPanelHandler productionPanel,
        IPanelHandler cameraObservePanel, IPanelHandler machineListPanel) {
        super("machineListPanel");
        this.center = center;
        this.isClient = syncManager.isClient();
        this.productionPanel = productionPanel;
        this.cameraObservePanel = cameraObservePanel;
        this.machineListPanel = machineListPanel;
        connectionSync = syncManager.findSyncHandler("droneList", DroneConnectionSyncHandler.class);
        groupNamesSync = syncManager.findSyncHandler("groupNameList", GenericListSyncHandler.class);

        DynamicSyncedWidget<?> titleBarWidget = new DynamicSyncedWidget<>().widthRel(0.95f)
            .coverChildrenHeight();
        titleBarHandler = new DynamicSyncHandler().widgetProvider((pSyncManager, packet) -> {
            if (packet == null) {
                return new EmptyWidget();
            }
            return createTitleBar(syncManager, pSyncManager);
        })
            .allowC2S();
        titleBarWidget.syncHandler(titleBarHandler);

        groupHandler = new DynamicSyncHandler().widgetProvider((pSyncManager, packet) -> {
            if (packet == null) {
                return new EmptyWidget();
            }
            return createGroupTab(syncManager, pSyncManager);
        })
            .allowC2S();

        syncManager.findSyncHandler("sortMode", EnumSyncValue.class)
            .setChangeListener(this::refreshRows);
        syncManager.findSyncHandler("activeGroup", IntSyncValue.class)
            .setChangeListener(() -> {
                center.setRenamingActiveGroup(false);
                titleBarHandler.notifyUpdate(packet -> {});
                refreshRows();
            });
        BooleanSyncValue updateSync = syncManager.findSyncHandler("update", BooleanSyncValue.class);
        connectionSync.setChangeListener(
            change -> {
                if (change == DroneConnectionSyncHandler.Change.STRUCTURE || updateSync.getBoolValue()) refreshRows();
            });
        groupNamesSync.setChangeListener(() -> {
            groupHandler.notifyUpdate(packet -> {});
            titleBarHandler.notifyUpdate(packet -> {});
        });
        syncManager.findSyncHandler("editMode", BooleanSyncValue.class)
            .setChangeListener(this::refreshRows);
        syncManager.findSyncHandler("searchOri", BooleanSyncValue.class)
            .setChangeListener(this::refreshRows);
        updateSync.setChangeListener(this::refreshRows);

        int heightCoff = isClient ? Minecraft.getMinecraft().currentScreen.height - 40 : 0;
        // the list is shorter than the panel, so `rowSlotCount` covers the rows on screen and a partly scrolled row at
        // each edge
        int rowSlotCount = isClient ? heightCoff / ROW_HEIGHT + 1 : 0;
        listWidget = new DroneListWidget(ROW_HEIGHT, rowSlotCount, this::createRow).widthRel(0.95f)
            .expanded()
            .setEnabledIf(
                list -> !connectionSync.getConnections()
                    .isEmpty());

        this.width(270)
            .height(heightCoff)
            .background(GTGuiTextures.BACKGROUND_STANDARD)
            .child(ButtonWidget.panelCloseButton())
            .child(
                new DynamicSyncedWidget<>().width(54)
                    .heightRel(0.8f)
                    .topRel(0.5f)
                    .leftRel(0f, 0, 1f)
                    .syncHandler(groupHandler))
            .child(
                Flow.column()
                    .fullWidth()
                    .center()
                    .padding(8, 4)
                    .heightRel(0.95f)
                    .collapseDisabledChild()
                    .child(
                        IKey.lang("GT5U.gui.text.drone_title")
                            .asWidget()
                            .scale(2))
                    .child(createFunctionArea(syncManager))
                    .child(titleBarWidget)
                    .child(listWidget)
                    .child(
                        IKey.lang("GT5U.gui.text.drone_no_connection")
                            .asWidget()
                            .textAlign(Alignment.CENTER)
                            .widthRel(0.95f)
                            .scale(2)
                            .setEnabledIf(
                                label -> connectionSync.getConnections()
                                    .isEmpty())));
    }

    @Override
    public void onOpen(ModularScreen screen) {
        super.onOpen(screen);
        refreshRows();
        titleBarHandler.notifyUpdate(packet -> {});
        groupHandler.notifyUpdate(packet -> {});
    }

    @Override
    public boolean isDraggable() {
        return false;
    }

    private void refreshRows() {
        if (!isClient) return;
        shownConnections.clear();
        for (DroneConnection connection : connectionSync.getConnections()) {
            if (DroneCenterGuiUtil.matchesSearchFilter(connection, center) && isInActiveGroup(connection)) {
                shownConnections.add(connection);
            }
        }
        shownConnections.sort(createSorter());
        listWidget.setRowCount(shownConnections.size());
    }

    private Comparator<DroneConnection> createSorter() {
        return switch (center.getSortMode()) {
            case NAME -> Comparator.comparing(DroneConnection::getCustomName, Collator.getInstance(Locale.UK));
            case DISTANCE -> Comparator.comparing(DroneConnection::getDistanceSquared);
            case STATUS -> Comparator.comparing(DroneConnection::isMachineShutdown)
                .reversed();
        };
    }

    private IWidget createFunctionArea(PanelSyncManager syncManager) {
        return Flow.row()
            .heightRel(0.1f)
            .widthRel(0.95f)
            .childPadding(4)
            .marginBottom(4)
            .child(
                new CycleButtonWidget().size(16)
                    .value(syncManager.findSyncHandler("sortMode", EnumSyncValue.class))
                    .stateOverlay(DroneCenterGuiUtil.SortMode.NAME, GTGuiTextures.OVERLAY_BUTTON_TRANSPOSE)
                    .stateOverlay(DroneCenterGuiUtil.SortMode.DISTANCE, GTGuiTextures.OVERLAY_BUTTON_SORTING_MODE)
                    .stateOverlay(DroneCenterGuiUtil.SortMode.STATUS, GTGuiTextures.OVERLAY_BUTTON_POWER_SWITCH_OFF)
                    .tooltipBuilder(
                        t -> t.addLine(
                            IKey.dynamic(
                                () -> StatCollector.translateToLocal(
                                    "GT5U.gui.button.drone_" + center.getSortMode()
                                        .toString()
                                        .toLowerCase())))))
            .child(
                new ToggleButton().size(16)
                    .value(syncManager.findSyncHandler("searchOri", BooleanSyncValue.class))
                    .overlay(true, GTGuiTextures.OVERLAY_BUTTON_WHITELIST)
                    .overlay(false, GTGuiTextures.OVERLAY_BUTTON_BLACKLIST)
                    .tooltipBuilder(t -> t.addLine(IKey.lang("GT5U.gui.button.drone_searchoriname"))))
            .child(
                new ButtonWidget<>().size(16)
                    .overlay(
                        GTGuiTextures.OVERLAY_BUTTON_REDSTONESNIFFERLOCATE.asIcon()
                            .size(12))
                    .onMousePressed(mouseButton -> {
                        productionPanel.openPanel();
                        return true;
                    })
                    .tooltipBuilder(t -> t.addLine(IKey.lang("GT5U.gui.button.drone_production"))))
            .child(
                new UpdatableToggleButton(groupHandler, titleBarHandler).size(16)
                    .value(syncManager.findSyncHandler("editMode", BooleanSyncValue.class))
                    .overlay(true, GTGuiTextures.OVERLAY_BUTTON_BATCH_MODE_ON)
                    .overlay(false, GTGuiTextures.OVERLAY_BUTTON_BATCH_MODE_OFF)
                    .tooltipBuilder(t -> t.addLine(IKey.lang("GT5U.gui.button.drone_editmode"))))
            .child(
                new ToggleButton().size(16)
                    .value(syncManager.findSyncHandler("update", BooleanSyncValue.class))
                    .overlay(GTGuiTextures.OVERLAY_BUTTON_CYCLIC)
                    .tooltipBuilder(
                        t -> t.addLine(IKey.lang("GT5U.gui.button.drone_pause.1"))
                            .addLine(IKey.lang("GT5U.gui.button.drone_pause.2"))))
            .child(new TextFieldWidget() {

                @Override
                public void onRemoveFocus(ModularGuiContext context) {
                    super.onRemoveFocus(context);
                    refreshRows();
                }
            }.height(16)
                .expanded()
                .value(syncManager.findSyncHandler("searchFilter", StringSyncValue.class)));
    }

    private IWidget createGroupTab(PanelSyncManager syncManager, PanelSyncManager dynamicSyncManager) {
        GenericListSyncHandler<String> groupSyncValue = syncManager
            .findSyncHandler("groupNameList", GenericListSyncHandler.class);
        IntSyncValue activeGroupSyncHandler = syncManager.findSyncHandler("activeGroup", IntSyncValue.class);

        Flow column = Flow.column()
            .full()
            .childPadding(4);

        ListWidget<IWidget, ?> groupListWidget = new ListWidget<>().fullWidth()
            .expanded()
            .scrollDirection(new VerticalScrollData(true));

        int size = groupSyncValue.getValue()
            .size();
        for (int i = 0; i < size; i++) {
            final int finalI = i;
            String name = finalI == 0 ? "All"
                : groupSyncValue.getValue()
                    .get(finalI);
            if (name == null) {
                name = String.valueOf(finalI);
            }
            String displayName = name;
            if (name.length() > 5) {
                displayName = name.substring(0, 4) + "..";
            }
            groupListWidget.child(
                new SelectButton().size(54, 16)
                    .right(0)
                    .marginBottom(4)
                    .overlay(IKey.str(displayName))
                    .tooltipBuilder(
                        var -> var.add(
                            finalI == 0 ? "All"
                                : groupSyncValue.getValue()
                                    .get(finalI)))
                    .value(LinkedBoolValue.of(activeGroupSyncHandler, i)));
        }

        column.child(groupListWidget);

        column.child(
            new ButtonWidget<>().size(54, 16)
                .overlay(
                    IKey.str("+")
                        .alignment(Alignment.CENTER))
                .syncHandler(syncManager.findSyncHandler("addNewGroup", InteractionSyncHandler.class))
                .tooltipBuilder(t -> t.add(IKey.lang("GT5U.gui.button.drone_add_group"))));

        return column;
    }

    private IWidget createTitleBar(PanelSyncManager syncManager, PanelSyncManager dynamicSyncManager) {
        int activeGroup = center.getActiveGroup();
        if (activeGroup == 0) {
            return Flow.row()
                .fullWidth()
                .height(18)
                .childPadding(4)
                .child(
                    IKey.lang("GT5U.gui.text.drone_group_all")
                        .asWidget()
                        .scale(1.2f)
                        .textAlign(Alignment.CENTER)
                        .expanded());
        }

        if (center.getRenamingActiveGroup()) {
            StringSyncValue nameSyncValue = dynamicSyncManager.getOrCreateSyncHandler(
                "groupName" + activeGroup,
                StringSyncValue.class,
                () -> new StringSyncValue(
                    () -> (String) syncManager.findSyncHandler("groupNameList", GenericListSyncHandler.class)
                        .getValue()
                        .get(activeGroup),
                    var -> {
                        if (!syncManager.isClient()) {
                            if (var != null && !var.trim()
                                .isEmpty()) {
                                center.group.set(activeGroup, var);
                            }
                            syncManager.findSyncHandler("groupNameList", GenericListSyncHandler.class)
                                .notifyUpdate();
                        }
                    }).allowC2S());
            return Flow.row()
                .fullWidth()
                .height(18)
                .childPadding(4)
                .child(new TextFieldWidget() {

                    @Override
                    public void onRemoveFocus(ModularGuiContext context) {
                        super.onRemoveFocus(context);
                        center.setRenamingActiveGroup(false);
                        syncManager.findSyncHandler("renamingActiveGroup", BooleanSyncValue.class)
                            .notifyUpdate();
                        titleBarHandler.notifyUpdate(packet -> {});
                    }
                }.height(16)
                    .expanded()
                    .value(nameSyncValue));
        }

        String groupName = (String) syncManager.findSyncHandler("groupNameList", GenericListSyncHandler.class)
            .getValue()
            .get(activeGroup);
        Flow row = Flow.row()
            .fullWidth()
            .height(18)
            .childPadding(4);
        if (center.getEditMode()) {
            row.child(
                new ButtonWidget<>().size(16)
                    .overlay(GTGuiTextures.OVERLAY_BUTTON_CHECKMARK)
                    .syncHandler(syncManager.findSyncHandler("toggleSelectAll", InteractionSyncHandler.class))
                    .tooltipBuilder(t -> t.add(IKey.lang("GT5U.gui.button.drone_toggle_select_all"))));
        }
        row.child(
            new ButtonWidget<>().size(16)
                .overlay(GTGuiTextures.OVERLAY_BUTTON_PRINT)
                .onMousePressed(mouseButton -> {
                    if (mouseButton == 0) {
                        center.setRenamingActiveGroup(true);
                        syncManager.findSyncHandler("renamingActiveGroup", BooleanSyncValue.class)
                            .notifyUpdate();
                        titleBarHandler.notifyUpdate(packet -> {});
                    }
                    return true;
                })
                .tooltipBuilder(t -> t.add(IKey.lang("GT5U.gui.button.drone_rename_group"))))
            .child(
                IKey.str(groupName)
                    .asWidget()
                    .scale(1.2f)
                    .textAlign(Alignment.CENTER)
                    .expanded())
            .child(
                new ButtonWidget<>().size(16)
                    .overlay(GTGuiTextures.OVERLAY_BUTTON_CROSS)
                    .syncHandler(syncManager.findSyncHandler("deleteGroup", InteractionSyncHandler.class))
                    .tooltipBuilder(t -> t.add(IKey.lang("GT5U.gui.button.drone_delete_group"))));
        return row;
    }

    private IWidget createRow(int slot) {
        Supplier<@Nullable DroneConnection> shown = () -> getShownConnection(slot);
        return Flow.row()
            .fullWidth()
            .height(BUTTON_SIZE)
            .childPadding(4)
            .paddingRight(4)
            .marginBottom(ROW_HEIGHT - BUTTON_SIZE)
            .collapseDisabledChild()
            .setEnabledIf(row -> shown.get() != null)
            .child(createGroupButton(shown))
            .child(
                new ItemDisplayWidget().disableThemeBackground(true)
                    .disableHoverThemeBackground(true)
                    .displayAmount(false)
                    .item(new ObjectValue.Dynamic<>(ItemStack.class, () -> {
                        DroneConnection connection = shown.get();
                        return connection == null ? null : connection.getMachineItem();
                    }, null))
                    .size(BUTTON_SIZE)
                    .tooltipDynamic(tooltip -> {
                        DroneConnection connection = shown.get();
                        if (connection != null) {
                            DroneCenterGuiUtil.getTooltipFromItemSafely(tooltip, connection.getMachineItem());
                        }
                    })
                    .tooltipAutoUpdate(true))
            .child(DroneCenterGuiUtil.createHighLightButton(shown, connectionSync))
            .child(createObserveButton(shown))
            .child(
                new ToggleButton().size(BUTTON_SIZE)
                    .value(new BoolValue.Dynamic(() -> {
                        DroneConnection connection = shown.get();
                        return connection != null && connection.isSelected();
                    }, isSelected -> {
                        DroneConnection connection = shown.get();
                        if (connection != null) connectionSync.setSelected(connection, isSelected);
                    }))
                    .overlay(GTGuiTextures.OVERLAY_BUTTON_PRINT)
                    .tooltipBuilder(t -> t.add(IKey.lang("GT5U.gui.button.drone_setname"))))
            .child(
                new ToggleButton().size(BUTTON_SIZE)
                    .value(new BoolValue.Dynamic(() -> {
                        DroneConnection connection = shown.get();
                        return connection != null && connection.isActive();
                    }, isOn -> {
                        DroneConnection connection = shown.get();
                        if (connection != null) connectionSync.setPower(connection, isOn);
                    }))
                    .overlay(true, GTGuiTextures.OVERLAY_BUTTON_POWER_SWITCH_ON)
                    .overlay(false, GTGuiTextures.OVERLAY_BUTTON_POWER_SWITCH_OFF))
            .child(
                new Widget<>().size(BUTTON_SIZE)
                    .background(GTGuiTextures.OVERLAY_POWER_LOSS)
                    .setEnabledIf(icon -> {
                        DroneConnection connection = shown.get();
                        return connection != null && connection.isMachineShutdown();
                    })
                    .tooltipDynamic(tooltip -> {
                        DroneConnection connection = shown.get();
                        if (connection != null) tooltip.add(connection.getShutdownReason());
                    })
                    .tooltipAutoUpdate(true))
            .child(IKey.dynamic(() -> {
                DroneConnection connection = shown.get();
                return connection == null ? "" : connection.getCustomName();
            })
                .asWidget()
                .expanded()
                .setEnabledIf(label -> {
                    DroneConnection connection = shown.get();
                    return connection != null && !connection.isSelected();
                }))
            .child(new TextFieldWidget() {

                // `getShownConnection()` can return another connection before the field loses focus. Rename the
                // connection that `onFocus()` read.
                private @Nullable DroneConnection editedConnection;

                @Override
                public void onFocus(ModularGuiContext context) {
                    super.onFocus(context);
                    editedConnection = shown.get();
                }

                @Override
                public void onRemoveFocus(ModularGuiContext context) {
                    super.onRemoveFocus(context);
                    String name = getText();
                    if (editedConnection != null && !name.trim()
                        .isEmpty()) connectionSync.rename(editedConnection, name);
                    editedConnection = null;
                }
            }.expanded()
                .value(new StringValue.Dynamic(() -> {
                    DroneConnection connection = shown.get();
                    return connection == null ? "" : connection.getCustomName();
                }, name -> {}))
                .setEnabledIf(field -> {
                    DroneConnection connection = shown.get();
                    return connection != null && connection.isSelected();
                }));
    }

    private @Nullable DroneConnection getShownConnection(int slot) {
        int index = listWidget.getFirstRow() + slot;
        return index < shownConnections.size() ? shownConnections.get(index) : null;
    }

    private IWidget createGroupButton(Supplier<@Nullable DroneConnection> shown) {
        return new ToggleButton().value(new BoolValue.Dynamic(() -> {
            DroneConnection connection = shown.get();
            return connection != null && center.getActiveGroup() != 0
                && (connection.getGroupMask() & (1L << center.getActiveGroup())) != 0;
        }, isInGroup -> {
            DroneConnection connection = shown.get();
            if (connection != null) connectionSync.setInActiveGroup(connection, isInGroup);
        }))
            .size(BUTTON_SIZE)
            .disableThemeBackground(true)
            .disableHoverThemeBackground(true)
            .setEnabledIf(button -> center.getEditMode())
            .tooltipDynamic(tooltip -> {
                DroneConnection connection = shown.get();
                if (connection != null) addGroupTooltip(tooltip, connection);
            })
            .tooltipAutoUpdate(true)
            .overlay(true, GTGuiTextures.OVERLAY_BUTTON_CHECKMARK)
            .overlay(false, GTGuiTextures.OVERLAY_BUTTON_CROSS);
    }

    private void addGroupTooltip(RichTooltip tooltip, DroneConnection connection) {
        if (center.getActiveGroup() == 0) {
            tooltip.addLine(IKey.lang("GT5U.gui.tooltip.drone_cannot_add_all_group"));
        } else {
            tooltip.addLine(IKey.lang("GT5U.gui.button.drone_select_group"));
        }
        List<String> groupNames = groupNamesSync.getValue();
        long mask = connection.getGroupMask();
        List<String> inGroups = new ArrayList<>();
        int maxGroups = Math.min(groupNames.size(), MTEDroneCenter.MAX_GROUPS);
        for (int i = 1; i < maxGroups; i++) {
            if ((mask & (1L << i)) != 0) {
                String name = groupNames.get(i);
                if (name == null || name.isEmpty()) {
                    name = String.valueOf(i);
                }
                inGroups.add(name);
            }
        }
        if (inGroups.isEmpty()) {
            tooltip.addLine(IKey.lang("GT5U.gui.tooltip.drone_in_no_group"));
        } else {
            tooltip.addLine(IKey.lang("GT5U.gui.tooltip.drone_in_groups"));
            for (String groupName : inGroups) {
                tooltip.addLine(IKey.str("  - " + groupName));
            }
        }
    }

    private IWidget createObserveButton(Supplier<@Nullable DroneConnection> shown) {
        return new ButtonWidget<>().size(BUTTON_SIZE)
            .overlay(GTGuiTextures.OVERLAY_BUTTON_HIGHLIGHT_BLOCK)
            .tooltipDynamic(tooltip -> {
                DroneConnection connection = shown.get();
                if (connection == null) return;
                tooltip.addLine(
                    IKey.lang(
                        isInPlayerDimension(connection) ? "GT5U.gui.button.drone_observe"
                            : "GT5U.gui.button.drone_observe.diff_dim"));
            })
            .tooltipAutoUpdate(true)
            .onMousePressed(mouseButton -> {
                DroneConnection connection = shown.get();
                if (mouseButton == 0 && connection != null && isInPlayerDimension(connection)) {
                    ((CameraViewportClientManager) GTMod.proxy.cameraViewportManager).startObserving(connection);
                    cameraObservePanel.openPanel();
                    if (machineListPanel != null) {
                        machineListPanel.closePanel();
                    }
                }
                return true;
            });
    }

    private boolean isInPlayerDimension(DroneConnection connection) {
        return connection.getMachineWorld() == Minecraft.getMinecraft().thePlayer.dimension;
    }

    private boolean isInActiveGroup(DroneConnection conn) {
        return center.getActiveGroup() == 0 || (conn.getGroupMask() & (1L << center.getActiveGroup())) != 0
            || center.getEditMode();
    }
}
