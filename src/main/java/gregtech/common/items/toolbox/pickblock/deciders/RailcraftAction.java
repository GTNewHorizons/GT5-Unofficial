package gregtech.common.items.toolbox.pickblock.deciders;

import com.google.common.collect.ImmutableSet;

import gregtech.api.enums.Mods;
import gregtech.api.enums.ToolboxSlot;
import gregtech.common.items.toolbox.pickblock.DependentAction;
import gregtech.common.items.toolbox.pickblock.MultipleClassAction;
import mods.railcraft.common.blocks.machine.alpha.TileAnchorWorld;
import mods.railcraft.common.blocks.machine.beta.TileSentinel;
import mods.railcraft.common.blocks.tracks.TileTrack;

public class RailcraftAction extends DependentAction {

    public RailcraftAction() {
        // This set has to live inside the lambda, or it'll crash the client every time you try to pick block with the
        // toolbox
        super(
            Mods.Railcraft,
            () -> new MultipleClassAction(
                ImmutableSet.of(TileTrack.class, TileAnchorWorld.class, TileSentinel.class),
                ToolboxSlot.CROWBAR));
    }
}
