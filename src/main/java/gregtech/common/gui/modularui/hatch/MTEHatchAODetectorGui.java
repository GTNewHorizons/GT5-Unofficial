package gregtech.common.gui.modularui.hatch;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;

import gregtech.api.modularui2.common.CommonWidgets;
import gregtech.common.gui.modularui.hatch.base.MTEHatchRedstoneBaseGui;
import gregtech.common.tileentities.machines.multi.artificialorganisms.MTEHatchAODetector;

public class MTEHatchAODetectorGui extends MTEHatchRedstoneBaseGui<MTEHatchAODetector> {

    public MTEHatchAODetectorGui(MTEHatchAODetector detector) {
        super(detector);
    }

    @Override
    protected Flow createContentColumn() {
        return Flow.column()
            .child(
                CommonWidgets
                    .createInvertButtonRow(new BooleanSyncValue(machine::isInverted, machine::setInverted).allowC2S()))
            .child(createThresholdFieldRow())
            .coverChildren()
            .crossAxisAlignment(Alignment.CrossAxis.START)
            .childPadding(2);
    }

    public Flow createThresholdFieldRow() {
        return Flow.row()
            .child(
                new TextFieldWidget().formatAsInteger(true)
                    .numbersInt(() -> 0, () -> Integer.MAX_VALUE)
                    .size(77, 12)
                    .value(new IntSyncValue(machine::getThreshold, machine::setThreshold).allowC2S())
                    .setFocusOnGuiOpen(true))
            .child(
                IKey.lang("GT5U.gui.text.ao_detector.threshold")
                    .asWidget()
                    .maxWidth(70))
            .coverChildren()
            .childPadding(2);
    }
}
