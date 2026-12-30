package gregtech.common.gui.modularui.multiblock;

import bartworks.common.tileentities.multis.MTECircuitAssemblyLine;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;

public class MTECircuitAssemblyLineGui extends MTEMultiBlockBaseGui<MTECircuitAssemblyLine> {

    public MTECircuitAssemblyLineGui(MTECircuitAssemblyLine multiblock) {
        super(multiblock);
    }

    @Override
    public boolean showMaxParallelRow() {
        return false;
    }
}
