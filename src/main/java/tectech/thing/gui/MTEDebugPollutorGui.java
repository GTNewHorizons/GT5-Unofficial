package tectech.thing.gui;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.DoubleSyncValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.PageButton;
import com.cleanroommc.modularui.widgets.PagedWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;

import gregtech.api.pollution.ChunkPollutionType;
import gregtech.api.pollution.EmittingPollutionType;
import gregtech.api.pollution.PollutionType;
import gregtech.api.pollution.PollutionTypes;
import gregtech.common.gui.modularui.singleblock.base.MTETieredMachineBlockBaseGui;
import tectech.thing.metaTileEntity.single.MTEDebugPollutor;

public class MTEDebugPollutorGui extends MTETieredMachineBlockBaseGui<MTEDebugPollutor> {

    private static final int ROW_HEIGHT = 14;
    private static final int TAB_HEIGHT = 12;
    private static final int TAB_WIDTH = 50;
    private static final int CORNER_BUTTONS_WIDTH = 20;

    public MTEDebugPollutorGui(MTEDebugPollutor machine) {
        super(machine);
    }

    @Override
    protected ParentWidget<?> createContentSection(ModularPanel panel, PanelSyncManager syncManager) {
        PagedWidget.Controller controller = new PagedWidget.Controller();
        ListWidget<IWidget, ?> tabs = new ListWidget<>().width(TAB_WIDTH)
            .fullHeight();
        @SuppressWarnings({ "rawtypes" })
        PagedWidget<?> pages = new PagedWidget();
        pages.controller(controller)
            .expanded()
            .fullHeight()
            .marginRight(CORNER_BUTTONS_WIDTH);

        int index = 0;
        for (PollutionType type : PollutionTypes.leaves()) {
            if (!MTEDebugPollutor.isSupported(type)) continue;
            tabs.child(createTab(type, index++, controller));
            pages.addPage(createPage(type, syncManager));
        }
        return super.createContentSection(panel, syncManager).child(
            Flow.row()
                .full()
                .childPadding(4)
                .child(tabs)
                .child(pages));
    }

    private static PageButton createTab(PollutionType type, int index, PagedWidget.Controller controller) {
        return new PageButton(index, controller).size(TAB_WIDTH, TAB_HEIGHT)
            .marginBottom(1)
            .overlay(IKey.dynamic(type::getShortName))
            .tooltipBuilder(t -> t.addLine(type.getLocalizedName()));
    }

    private Flow createPage(PollutionType type, PanelSyncManager syncManager) {
        InputForm form = new InputForm();
        if (type instanceof EmittingPollutionType field) {
            addFieldInputs(form, field, syncManager);
        } else if (type instanceof ChunkPollutionType chunkType) {
            addChunkInputs(form, chunkType, syncManager);
        }
        return Flow.column()
            .full()
            .childPadding(2)
            .crossAxisAlignment(Alignment.CrossAxis.START)
            .child(
                IKey.dynamic(type::getLocalizedName)
                    .asWidget()
                    .height(ROW_HEIGHT))
            .child(form.build());
    }

    private void addChunkInputs(InputForm form, ChunkPollutionType type, PanelSyncManager syncManager) {
        form.add("tt.gui.text.debug_pollutor.rate", createAmountInput(type, syncManager));
    }

    private void addFieldInputs(InputForm form, EmittingPollutionType type, PanelSyncManager syncManager) {
        IntSyncValue radiusSyncer = new IntSyncValue(
            () -> machine.getRadius(type),
            radius -> machine.setRadius(type, radius)).allowC2S();
        syncManager.syncValue("radius_" + type.getId(), radiusSyncer);

        form.add("tt.gui.text.debug_pollutor.rate", createAmountInput(type, syncManager))
            .add(
                "tt.gui.text.debug_pollutor.radius",
                new TextFieldWidget().value(radiusSyncer)
                    .formatAsInteger(true)
                    .numbersInt(1, type.getMaxRadius())
                    .defaultNumber(1));
    }

    private TextFieldWidget createAmountInput(PollutionType type, PanelSyncManager syncManager) {
        DoubleSyncValue amountSyncer = new DoubleSyncValue(
            () -> machine.getAmount(type),
            amount -> machine.setAmount(type, amount)).allowC2S();
        syncManager.syncValue("amount_" + type.getId(), amountSyncer);
        return new TextFieldWidget().value(amountSyncer)
            .numbersDouble(-MTEDebugPollutor.MAX_AMOUNT, MTEDebugPollutor.MAX_AMOUNT)
            .defaultNumber(0);
    }

    private static final class InputForm {

        private final Flow labels = Flow.column()
            .coverChildren()
            .childPadding(2)
            .crossAxisAlignment(Alignment.CrossAxis.START);
        private final Flow fields = Flow.column()
            .expanded()
            .coverChildrenHeight()
            .childPadding(2);

        InputForm add(String labelKey, TextFieldWidget field) {
            labels.child(
                IKey.lang(labelKey)
                    .asWidget()
                    .height(ROW_HEIGHT));
            fields.child(
                field.setTextAlignment(Alignment.CenterRight)
                    .fullWidth()
                    .height(ROW_HEIGHT));
            return this;
        }

        Flow build() {
            return Flow.row()
                .fullWidth()
                .coverChildrenHeight()
                .childPadding(4)
                .child(labels)
                .child(fields);
        }
    }
}
