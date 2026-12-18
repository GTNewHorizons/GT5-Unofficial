package gregtech.common.gui.modularui.cover;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.cleanroommc.modularui.api.GuiAxis;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.DynamicDrawable;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.EnumSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.layout.Grid;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;
import com.cleanroommc.modularui.widgets.slot.PhantomItemSlot;

import gregtech.api.modularui2.CoverGuiData;
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.modularui2.GTWidgetThemes;
import gregtech.common.covers.CoverItemFilterCover;
import gregtech.common.covers.modes.BlockMode;
import gregtech.common.covers.modes.FilterDirectionMode;
import gregtech.common.covers.modes.FilterType;
import gregtech.common.gui.modularui.cover.base.CoverBaseGui;
import gregtech.common.modularui2.widget.builder.EnumSeriesBuilder;

public class CoverItemFilterCoverGui extends CoverBaseGui<CoverItemFilterCover> {

    public CoverItemFilterCoverGui(CoverItemFilterCover cover) {
        super(cover);
    }

    @Override
    protected String getGuiId() {
        return "cover.item_filter_cover";
    }

    @Override
    public void addUIWidgets(PanelSyncManager syncManager, Flow column, CoverGuiData data) {
        EnumSyncValue<FilterDirectionMode, ?> ioModeSyncValue = new EnumSyncValue<>(
            FilterDirectionMode.class,
            cover::getFilterDirection,
            cover::setFilterDirection).allowC2S();
        syncManager.syncValue("io_mode", ioModeSyncValue);
        EnumSyncValue<FilterType, ?> filterTypeSyncValue = new EnumSyncValue<>(
            FilterType.class,
            cover::getFilterType,
            cover::setFilterType).allowC2S();
        syncManager.syncValue("filter_type", filterTypeSyncValue);
        EnumSyncValue<BlockMode, ?> blockModeSyncValue = new EnumSyncValue<>(
            BlockMode.class,
            cover::getBlockMode,
            cover::setBlockMode).allowC2S();
        syncManager.syncValue("block_mode", blockModeSyncValue);

        column.child(
            new Grid().marginLeft(WIDGET_MARGIN)
                .coverChildren()
                .minElementMarginRight(WIDGET_MARGIN)
                .minElementMarginBottom(2)
                .minElementMarginTop(0)
                .minElementMarginLeft(0)
                .alignment(Alignment.CenterLeft)
                .row(
                    new EnumSeriesBuilder<>(FilterDirectionMode.class).value(ioModeSyncValue)
                        .overlay(GTGuiTextures.OVERLAY_BUTTON_IMPORT, GTGuiTextures.OVERLAY_BUTTON_EXPORT)
                        .build(GuiAxis.X),
                    IKey.lang("gt.interact.desc.FluidFilter.Direction")
                        .asWidget())
                .row(
                    new EnumSeriesBuilder<>(FilterType.class).value(filterTypeSyncValue)
                        .overlay(GTGuiTextures.OVERLAY_BUTTON_WHITELIST, GTGuiTextures.OVERLAY_BUTTON_BLACKLIST)
                        .build(GuiAxis.X),
                    IKey.lang("gt.interact.desc.FluidFilter.Type")
                        .asWidget())
                .row(
                    new EnumSeriesBuilder<>(BlockMode.class).value(blockModeSyncValue)
                        .overlay(
                            new DynamicDrawable(
                                () -> ioModeSyncValue.getValue() == FilterDirectionMode.INPUT
                                    ? GTGuiTextures.OVERLAY_BUTTON_BLOCK_OUTPUT
                                    : GTGuiTextures.OVERLAY_BUTTON_BLOCK_INPUT),
                            new DynamicDrawable(
                                () -> ioModeSyncValue.getValue() == FilterDirectionMode.INPUT
                                    ? GTGuiTextures.OVERLAY_BUTTON_ALLOW_OUTPUT
                                    : GTGuiTextures.OVERLAY_BUTTON_ALLOW_INPUT))
                        .tooltip(
                            IKey.dynamic(
                                () -> ioModeSyncValue.getValue() == FilterDirectionMode.INPUT
                                    ? StatCollector.translateToLocal("gt.interact.desc.FluidFilter.AllowOutput")
                                    : StatCollector.translateToLocal("gt.interact.desc.FluidFilter.AllowInput")),
                            IKey.dynamic(
                                () -> ioModeSyncValue.getValue() == FilterDirectionMode.INPUT
                                    ? StatCollector.translateToLocal("gt.interact.desc.FluidFilter.BlockOutput")
                                    : StatCollector.translateToLocal("gt.interact.desc.FluidFilter.BlockInput")))
                        .build(GuiAxis.X),
                    IKey.lang("gt.interact.desc.FluidFilter.BlockFlow")
                        .asWidget()))
            .child(
                Flow.row()
                    .marginLeft(WIDGET_MARGIN)
                    .marginTop(WIDGET_MARGIN)
                    .coverChildren()
                    .childPadding(WIDGET_MARGIN)
                    .child(new PhantomItemSlot().slot(new ModularSlot(cover.getFilter(), 0)))
                    .child(IKey.dynamic(() -> {
                        ItemStack stack = cover.getFilter()
                            .getStackInSlot(0);
                        if (stack != null) {
                            return stack.getDisplayName();
                        }
                        return StatCollector.translateToLocal("gt.interact.desc.FluidFilter.Empty");
                    })
                        .asWidget()
                        .widgetTheme(GTWidgetThemes.DISPLAY_TEXT_GRAY)));
    }

}
