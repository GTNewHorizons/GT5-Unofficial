package gregtech.common.items.toolbox.pickblock.deciders;

import crazypants.enderio.TileEntityEio;
import gregtech.api.enums.Mods;
import gregtech.api.enums.ToolboxSlot;
import gregtech.common.items.toolbox.pickblock.DependentAction;
import gregtech.common.items.toolbox.pickblock.SimpleAction;

public class EnderIOAction extends DependentAction {

    public EnderIOAction() {
        super(Mods.EnderIO, () -> new SimpleAction<>(TileEntityEio.class, ToolboxSlot.WRENCH));
    }
}
