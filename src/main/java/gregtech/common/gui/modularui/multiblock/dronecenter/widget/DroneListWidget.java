package gregtech.common.gui.modularui.multiblock.dronecenter.widget;

import java.util.function.IntFunction;

import com.cleanroommc.modularui.api.layout.IViewportStack;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.widgets.ListWidget;

/**
 * {@code DroneListWidget} is a scrolling list of rows of one height, and has a row widget for each row on screen only.
 * The row widget in slot {@code n} must show row {@link #getFirstRow()} + {@code n}. {@link #transformChildren} moves
 * the row widgets by the scroll offset modulo the row height.
 */
public class DroneListWidget extends ListWidget<IWidget, DroneListWidget> {

    private final int rowHeight;
    private int rowCount;

    public DroneListWidget(int rowHeight, int slotCount, IntFunction<IWidget> slotFactory) {
        this.rowHeight = rowHeight;
        collapseDisabledChild(false);
        children(slotCount, slotFactory);
    }

    public void setRowCount(int rowCount) {
        if (this.rowCount == rowCount) return;
        this.rowCount = rowCount;
        if (isValid()) scheduleResize();
    }

    public int getFirstRow() {
        return getScrollY() / rowHeight;
    }

    @Override
    public void transformChildren(IViewportStack stack) {
        stack.translate(-getScrollX(), -(getScrollY() % rowHeight));
    }

    @Override
    public boolean layoutWidgets() {
        if (!super.layoutWidgets()) return false;
        getScrollData().setScrollSize(
            getArea().getPadding()
                .vertical() + rowCount * rowHeight);
        getScrollData().clamp(getScrollArea());
        return true;
    }
}
