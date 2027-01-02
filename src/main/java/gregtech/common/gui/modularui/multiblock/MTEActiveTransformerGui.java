package gregtech.common.gui.modularui.multiblock;

import static gregtech.api.enums.GTValues.TIER_COLORS;
import static gregtech.api.enums.GTValues.V;
import static gregtech.api.enums.GTValues.VN;
import static tectech.thing.metaTileEntity.multi.MTEActiveTransformer.formatUIAmperage;
import static tectech.thing.metaTileEntity.multi.MTEActiveTransformer.formatUIEUt;

import net.minecraft.util.StatCollector;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.DoubleSyncValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;

import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.modularui2.GTWidgetThemes;
import gregtech.common.gui.modularui.multiblock.base.TTMultiblockBaseGui;
import tectech.thing.metaTileEntity.multi.MTEActiveTransformer;

public class MTEActiveTransformerGui extends TTMultiblockBaseGui<MTEActiveTransformer> {

    public MTEActiveTransformerGui(MTEActiveTransformer multiblock) {
        super(multiblock);
    }

    @Override
    protected boolean shouldDisplayParametersButtonInPanelGap() {
        return false;
    }

    @Override
    protected IWidget createPowerPassButton() {
        return new ButtonWidget<>().widgetTheme(GTWidgetThemes.BUTTON_DISABLED)
            .overlay(GTGuiTextures.OVERLAY_BUTTON_POWER_PASS_DISABLED)
            .tooltipBuilder(t -> {
                t.addLine(IKey.lang("tt.gui.tooltip.power_pass"));
                t.addLine(IKey.lang("tt.gui.tooltip.at.power_pass"));
            });
    }

    @Override
    protected Flow createButtonColumn(ModularPanel panel, PanelSyncManager syncManager) {
        return Flow.column()
            .width(18)
            .leftRel(1, -2, 1)
            .mainAxisAlignment(Alignment.MainAxis.END)
            .child(createPowerPassButton())
            .child(createStructureUpdateButton(syncManager))
            .child(createPowerSwitchButton())
            .childIf(multiblock.doesBindPlayerInventory(), this::createControllerSlot);
    }

    @Override
    protected ListWidget<IWidget, ?> createTerminalTextWidget(PanelSyncManager syncManager, ModularPanel parent) {
        DoubleSyncValue transferredLast5Secs = new DoubleSyncValue(
            multiblock::getTransferredLast5Secs,
            multiblock::setTransferredLast5Secs);
        DoubleSyncValue transferredLast30Secs = new DoubleSyncValue(
            multiblock::getTransferredLast30Secs,
            multiblock::setTransferredLast30Secs);
        DoubleSyncValue transferredLast1Min = new DoubleSyncValue(
            multiblock::getTransferredLast1Min,
            multiblock::setTransferredLast1Min);
        syncManager.syncValue("transferredLast5Secs", transferredLast5Secs);
        syncManager.syncValue("transferredLast30Secs", transferredLast30Secs);
        syncManager.syncValue("transferredLast1Min", transferredLast1Min);

        IntSyncValue hatchTierSyncer = new IntSyncValue(multiblock::calculateHatchTier);
        syncManager.syncValue("hatchTier", hatchTierSyncer);

        Flow throughputColumn = Flow.column();
        throughputColumn.coverChildrenHeight()
            .fullWidth();

        throughputColumn.child(
            createIndividualThroughputColumn(
                transferredLast5Secs,
                hatchTierSyncer,
                "GT5U.gui.text.at_past_5secs.header"));
        throughputColumn.child(
            createIndividualThroughputColumn(
                transferredLast30Secs,
                hatchTierSyncer,
                "GT5U.gui.text.at_past_30secs.header"));
        throughputColumn.child(
            createIndividualThroughputColumn(transferredLast1Min, hatchTierSyncer, "GT5U.gui.text.at_past_min.header"));
        return super.createTerminalTextWidget(syncManager, parent).child(
            IKey.lang("GT5U.gui.text.at_eu_transferred")
                .asWidget()
                .widgetTheme(GTWidgetThemes.TRANSFORMER_HISTORY_TITLE)
                .fullWidth()
                .marginBottom(2))
            .child(throughputColumn);
    }

    private Flow createIndividualThroughputColumn(DoubleSyncValue transferSyncer, IntSyncValue hatchTierSyncer,
        String headerLangKey) {
        return Flow.column()
            .coverChildrenHeight()
            .fullWidth()
            .marginBottom(2)
            .child(
                IKey.lang(headerLangKey)
                    .asWidget()
                    .widgetTheme(GTWidgetThemes.TRANSFORMER_HISTORY_TEXT)
                    .fullWidth())
            .child(IKey.dynamic(() -> {
                int tier = hatchTierSyncer.getIntValue();
                double transfer = transferSyncer.getDoubleValue();
                return StatCollector.translateToLocalFormatted(
                    "GT5U.gui.text.at_history.values",
                    formatUIEUt(transfer),
                    formatUIAmperage(transfer / V[tier]),
                    TIER_COLORS[tier] + VN[tier]);
            })
                .asWidget()
                .widgetTheme(GTWidgetThemes.TRANSFORMER_HISTORY_TEXT)
                .fullWidth());
    }
}
