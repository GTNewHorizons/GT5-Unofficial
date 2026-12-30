package gregtech.common.gui.modularui.multiblock.godforge;

import gregtech.common.gui.modularui.multiblock.godforge.sync.Modules;
import tectech.thing.metaTileEntity.multi.godforge.MTESmeltingModule;

public class MTESmeltingModuleGui extends MTEBaseModuleGui<MTESmeltingModule> {

    public MTESmeltingModuleGui(MTESmeltingModule multiblock) {
        super(multiblock);
    }

    @Override
    public Modules<MTESmeltingModule> getModuleType() {
        return Modules.SMELTING;
    }
}
