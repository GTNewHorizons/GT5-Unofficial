package gregtech.common.gui.modularui.multiblock;

import static net.minecraft.util.StatCollector.translateToLocal;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.drawable.ItemDrawable;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.RichTooltip;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.utils.Color;
import com.cleanroommc.modularui.utils.item.ItemStackHandler;
import com.cleanroommc.modularui.utils.serialization.IByteBufAdapter;
import com.cleanroommc.modularui.value.BoolValue;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.GenericSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.ToggleButton;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;

import bwcrossmod.galacticgreg.MTEVoidMinerBase;
import bwcrossmod.galacticgreg.VoidMinerUtility;
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.util.GTUtility;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;

public class MTEVoidMinerBaseGui extends MTEMultiBlockBaseGui<MTEVoidMinerBase> {

    String search = "";
    private Set<GTUtility.ItemId> selectedOres = Collections.emptySet();

    public MTEVoidMinerBaseGui(MTEVoidMinerBase base) {
        super(base);
    }

    @Override
    protected Flow createRightPanelGapRow(ModularPanel parent, PanelSyncManager syncManager) {
        IPanelHandler filterPopup = syncManager.syncedPanel("filter", true, this::createFilterPopup);
        return super.createRightPanelGapRow(parent, syncManager)
            .childIf(multiblock.dropMap != null, () -> new ButtonWidget<>().onMousePressed(button -> {
                if (filterPopup.isPanelOpen()) {
                    filterPopup.closePanel();
                } else filterPopup.openPanel();
                return true;
            })
                .overlay(GuiTextures.GEAR));
    }

    public ModularPanel createFilterPopup(PanelSyncManager syncManager, IPanelHandler panelHandler) {
        GTUtility.ItemId[] ores = sortOres(multiblock.dropMap);
        GenericSyncValue<ItemStackHandler, ?> listSyncer = new GenericSyncValue<>(
            ItemStackHandler.class,
            () -> multiblock.selected,
            handler -> {
                multiblock.selected = handler;
                selectedOres = getSelectedOres();
            },
            new ItemStackListAdapter());
        syncManager.syncValue("selected", listSyncer);
        registerFilterActions(syncManager, ores);

        return new ModularPanel("gt:vm:filter").child(ButtonWidget.panelCloseButton())
            .child(
                Flow.column()
                    .child(
                        IKey.lang("GT5U.gui.text.vm.title")
                            .asWidget())
                    .child(
                        Flow.row()
                            .child(createOreToggleButtonGrid(syncManager, ores))
                            .child(createRightButtonColumn(syncManager))
                            .childPadding(3)
                            .crossAxisAlignment(Alignment.CrossAxis.START)
                            .coverChildren())
                    .child(
                        new TextFieldWidget().value(new StringSyncValue(() -> search, str -> search = str).allowC2S())
                            .hintText(translateToLocal("GT5U.gui.text.vm.searchhint"))
                            .autoUpdateOnChange(true)
                            .anchorLeft(0)
                            .width(100))
                    .childPadding(3)
                    .margin(8)
                    .coverChildren())
            .coverChildren();
    }

    private ListWidget<IWidget, ?> createOreToggleButtonGrid(PanelSyncManager syncManager, GTUtility.ItemId[] ores) {
        int buttonsPerRow = 10;
        int rowCount = (int) Math.ceil((double) ores.length / buttonsPerRow);
        return new ListWidget<>().child(
            Flow.row()
                .children(ores.length, index -> {
                    GTUtility.ItemId ore = ores[index];
                    ItemStack stack = ore.getItemStack();
                    return new ToggleButton().value(
                        new BoolValue.Dynamic(
                            () -> selectedOres.contains(ore),
                            _ -> syncManager.callSyncedAction("toggleOre", buf -> {
                                buf.writeVarIntToBuffer(Item.getIdFromItem(ore.item()));
                                buf.writeVarIntToBuffer(ore.metaData());
                            })))
                        .overlay(
                            new ItemDrawable(stack).asIcon()
                                .size(16))
                        .background(true, GTGuiTextures.BUTTON_STANDARD_PRESSED.withColorOverride(Color.GREY.main))
                        .background(false, GTGuiTextures.BUTTON_STANDARD)
                        .tooltipBuilder(false, t -> getOreButtonTooltip(t, stack, false))
                        .tooltipBuilder(true, t -> getOreButtonTooltip(t, stack, true))
                        .setEnabledIf($ -> matchesSearch(stack));
                })
                .wrap()
                .crossAxisAlignment(Alignment.CrossAxis.START)
                .width(18 * buttonsPerRow)
                .coverChildrenHeight()
                .collapseDisabledChild())
            .coverChildrenWidth()
            .height(18 * Math.min(rowCount, 8));
    }

    private Flow createRightButtonColumn(PanelSyncManager syncManager) {
        return Flow.column()
            .child(
                new ToggleButton().value(
                    new BooleanSyncValue(() -> multiblock.blacklist, bool -> multiblock.blacklist = bool).allowC2S())
                    .tooltip(false, t -> t.add(translateToLocal("GT5U.gui.button.vm.whitelist")))
                    .tooltip(true, t -> t.add(translateToLocal("GT5U.gui.button.vm.blacklist")))
                    .overlay(
                        false,
                        GTGuiTextures.OVERLAY_BUTTON_WHITELIST.asIcon()
                            .size(16))
                    .overlay(
                        true,
                        GTGuiTextures.OVERLAY_BUTTON_BLACKLIST.asIcon()
                            .size(16)))
            .child(new ButtonWidget<>().onMousePressed(button -> {
                syncManager.callSyncedAction("selectAllOres");
                return true;
            })
                .tooltip(t -> t.add(translateToLocal("GT5U.gui.button.vm.select")))
                .overlay(
                    GTGuiTextures.OVERLAY_BUTTON_CHECKMARK.asIcon()
                        .size(16)))
            .child(
                new ButtonWidget<>().tooltip(t -> t.add(translateToLocal("GT5U.gui.button.vm.deselect")))
                    .onMousePressed(button -> {
                        syncManager.callSyncedAction("deselectAllOres");
                        return true;
                    })
                    .overlay(
                        GTGuiTextures.OVERLAY_BUTTON_CROSS.asIcon()
                            .size(16)))
            .crossAxisAlignment(Alignment.CrossAxis.START)
            .childPadding(3)
            .coverChildrenWidth()
            .heightRel(1F);
    }

    private void registerFilterActions(PanelSyncManager syncManager, GTUtility.ItemId[] ores) {
        syncManager.registerServerSyncedAction("toggleOre", buf -> {
            Item item = Item.getItemById(buf.readVarIntFromBuffer());
            int meta = buf.readVarIntFromBuffer();
            // Not by index, ores with the same meta can be in a different order on the client
            for (GTUtility.ItemId ore : ores) {
                if (ore.item() != item || ore.metaData() != meta) continue;
                Set<GTUtility.ItemId> selection = getSelectedOres();
                if (!selection.remove(ore)) selection.add(ore);
                setSelectedOres(ores, selection::contains);
                return;
            }
        });
        syncManager.registerServerSyncedAction("selectAllOres", _ -> setSelectedOres(ores, _ -> true));
        syncManager.registerServerSyncedAction("deselectAllOres", _ -> setSelectedOres(ores, _ -> false));
    }

    private Set<GTUtility.ItemId> getSelectedOres() {
        Set<GTUtility.ItemId> selection = new HashSet<>();
        for (ItemStack stack : multiblock.selected.getStacks()) {
            if (stack != null) selection.add(GTUtility.ItemId.createNoCopy(stack));
        }
        return selection;
    }

    private void setSelectedOres(GTUtility.ItemId[] ores, Predicate<GTUtility.ItemId> isSelected) {
        ItemStackHandler handler = new ItemStackHandler(ores.length);
        for (int i = 0; i < ores.length; i++) {
            if (isSelected.test(ores[i])) handler.setStackInSlot(i, ores[i].getItemStack());
        }
        multiblock.selected = handler;
    }

    // On game launch the order in the multis drop map randomizes, so we sort it by meta so everything can stay the same
    private GTUtility.ItemId[] sortOres(VoidMinerUtility.DropMap dropMap) {
        return Arrays.stream(dropMap.getOres())
            .sorted((ore1, ore2) -> {
                if (ore1.metaData() == ore2.metaData()) return 0;
                return ore1.metaData() > ore2.metaData() ? 1 : -1;
            })
            .toArray(GTUtility.ItemId[]::new);
    }

    private void getOreButtonTooltip(RichTooltip tt, ItemStack stack, boolean selected) {
        tt.addFromItem(stack);
        if (multiblock.blacklist) {
            tt.addLine(translateToLocal("GT5U.gui.button.vm.tt." + (selected ? "void" : "novoid")));
        } else tt.addLine(translateToLocal("GT5U.gui.button.vm.tt." + (selected ? "novoid" : "void")));
        tt.setAutoUpdate(true);
    }

    private boolean matchesSearch(ItemStack ore) {
        return search.isEmpty() || ore.getDisplayName()
            .toLowerCase()
            .contains(search.toLowerCase());
    }

    private static class ItemStackListAdapter implements IByteBufAdapter<ItemStackHandler> {

        @Override
        public ItemStackHandler deserialize(PacketBuffer buffer) throws IOException {
            ItemStackHandler handler = new ItemStackHandler();
            handler.deserializeNBT(buffer.readNBTTagCompoundFromBuffer());
            return handler;
        }

        @Override
        public void serialize(PacketBuffer buffer, ItemStackHandler u) throws IOException {
            buffer.writeNBTTagCompoundToBuffer(u.serializeNBT());
        }

        @Override
        public boolean areEqual(@NotNull ItemStackHandler t1, @NotNull ItemStackHandler t2) {
            if (t1.getSlots() != t2.getSlots()) return false;
            for (int i = 0; i < t1.getSlots(); i++) {
                if (!ItemStack.areItemStacksEqual(t1.getStackInSlot(i), t2.getStackInSlot(i))) return false;
            }
            return true;
        }
    }

}
