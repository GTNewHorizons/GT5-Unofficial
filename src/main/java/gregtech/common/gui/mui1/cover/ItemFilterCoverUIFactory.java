package gregtech.common.gui.mui1.cover;

import net.minecraft.util.StatCollector;

import com.gtnewhorizons.modularui.api.screen.ModularWindow;
import com.gtnewhorizons.modularui.common.widget.SlotWidget;
import com.gtnewhorizons.modularui.common.widget.TextWidget;

import gregtech.api.gui.modularui.CoverUIBuildContext;
import gregtech.api.gui.modularui.GTUITextures;
import gregtech.common.covers.Cover;
import gregtech.common.covers.CoverItemFilterCover;
import gregtech.common.gui.modularui.widget.CoverDataControllerWidget;
import gregtech.common.gui.modularui.widget.CoverDataFollowerToggleButtonWidget;

public class ItemFilterCoverUIFactory extends CoverUIFactory<CoverItemFilterCover> {

    private static final int startX = 10;
    private static final int startY = 25;
    private static final int spaceX = 18;
    private static final int spaceY = 18;

    public ItemFilterCoverUIFactory(CoverUIBuildContext buildContext) {
        super(buildContext);
    }

    @Override
    protected CoverItemFilterCover adaptCover(Cover cover) {
        if (cover instanceof CoverItemFilterCover adapterCover) {
            return adapterCover;
        }
        return null;
    }

    @SuppressWarnings("PointlessArithmeticExpression")
    @Override
    protected void addUIWidgets(ModularWindow.Builder builder) {
        CoverItemFilterCover cover = getCover();
        assert cover != null;
        builder
            .widget(
                new CoverDataControllerWidget.CoverDataIndexedControllerWidget_ToggleButtons<>(
                    this::getCover,
                    (id, coverData) -> !getClickable(id, coverData.getFilterMode()),
                    (id, coverData) -> coverData.setFilterMode(getNewFilterMode(id, coverData.getFilterMode())),
                    getUIBuildContext())
                        .addToggleButton(
                            0,
                            CoverDataFollowerToggleButtonWidget.ofDisableable(),
                            widget -> widget.setStaticTexture(GTUITextures.OVERLAY_BUTTON_IMPORT)
                                .addTooltip(StatCollector.translateToLocal("gt.interact.desc.FluidFilter.FilterInput"))
                                .setPos(spaceX * 0, spaceY * 0))
                        .addToggleButton(
                            1,
                            CoverDataFollowerToggleButtonWidget.ofDisableable(),
                            widget -> widget.setStaticTexture(GTUITextures.OVERLAY_BUTTON_EXPORT)
                                .addTooltip(StatCollector.translateToLocal("gt.interact.desc.FluidFilter.FilterOutput"))
                                .setPos(spaceX * 1, spaceY * 0))
                        .addToggleButton(
                            2,
                            CoverDataFollowerToggleButtonWidget.ofDisableable(),
                            widget -> widget.setStaticTexture(GTUITextures.OVERLAY_BUTTON_BLOCK_INPUT)
                                .addTooltip(StatCollector.translateToLocal("gt.interact.desc.FluidFilter.BlockOutput"))
                                .setPos(spaceX * 0, spaceY * 2))
                        .addToggleButton(
                            3,
                            CoverDataFollowerToggleButtonWidget.ofDisableable(),
                            widget -> widget.setStaticTexture(GTUITextures.OVERLAY_BUTTON_ALLOW_INPUT)
                                .addTooltip(StatCollector.translateToLocal("gt.interact.desc.FluidFilter.AllowOutput"))
                                .setPos(spaceX * 1, spaceY * 2))
                        .addToggleButton(
                            4,
                            CoverDataFollowerToggleButtonWidget.ofDisableable(),
                            widget -> widget.setStaticTexture(GTUITextures.OVERLAY_BUTTON_WHITELIST)
                                .addTooltip(
                                    StatCollector.translateToLocal("gt.interact.desc.Item_Filter.Whitelist_Mode"))
                                .setPos(spaceX * 0, spaceY * 1))
                        .addToggleButton(
                            5,
                            CoverDataFollowerToggleButtonWidget.ofDisableable(),
                            widget -> widget.setStaticTexture(GTUITextures.OVERLAY_BUTTON_BLACKLIST)
                                .addTooltip(
                                    StatCollector.translateToLocal("gt.interact.desc.Item_Filter.Blacklist_Mode"))
                                .setPos(spaceX * 1, spaceY * 1))
                        .setPos(startX, startY))
            .widget(
                new TextWidget(StatCollector.translateToLocal("gt.interact.desc.FluidFilter.Direction"))
                    .setPos(startX + spaceX * 2, 3 + startY + spaceY * 0))
            .widget(
                new TextWidget(StatCollector.translateToLocal("gt.interact.desc.FluidFilter.Type"))
                    .setPos(startX + spaceX * 2, 3 + startY + spaceY * 1))
            .widget(
                new TextWidget(StatCollector.translateToLocal("gt.interact.desc.FluidFilter.BlockFlow"))
                    .setPos(startX + spaceX * 2, 3 + startY + spaceY * 2))
            .widget(
                SlotWidget.phantom(cover.getFilter(), 0)
                    .setPos(startX + spaceX * 0, startY + spaceY * 3 + 2));
    }

    private int getNewFilterMode(int id, int filterMode) {
        return switch (id) {
            case 0 -> (filterMode & 0x3);
            case 1 -> (filterMode | 0x4);
            case 2 -> (filterMode & 0x5);
            case 3 -> (filterMode | 0x2);
            case 4 -> (filterMode & 0x6);
            case 5 -> (filterMode | 0x1);
            default -> filterMode;
        };
    }

    private boolean getClickable(int id, int filterMode) {
        return switch (id) {
            case 0, 1 -> (filterMode >> 2 & 0x1) != (id & 0x1);
            case 2, 3 -> (filterMode >> 1 & 0x1) != (id & 0x1);
            case 4, 5 -> (filterMode & 0x1) != (id & 0x1);
            default -> false;
        };
    }
}
