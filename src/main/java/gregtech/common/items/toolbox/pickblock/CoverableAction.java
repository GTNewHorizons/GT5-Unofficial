package gregtech.common.items.toolbox.pickblock;

import net.minecraftforge.common.util.ForgeDirection;

import com.google.common.collect.ImmutableList;

import gregtech.api.enums.ToolboxSlot;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;

/**
 * Action that picks the crowbar if you look at a coverable side, or the supplied mining tool otherwise.
 *
 * @param <V> any {@link IMetaTileEntity}
 */
public class CoverableAction<V extends IMetaTileEntity> extends SimpleAction<V> {

    public CoverableAction(Class<V> targetClass, ToolboxSlot... otherTools) {
        super(targetClass, (metaTileEntity, side) -> addCrowbar(metaTileEntity, side, otherTools));
    }

    public static ImmutableList<ToolboxSlot> addCrowbar(final IMetaTileEntity metaTileEntity, final ForgeDirection side,
        final ToolboxSlot[] otherTools) {
        final ImmutableList.Builder<ToolboxSlot> builder = ImmutableList.builder();
        if (metaTileEntity.getBaseMetaTileEntity()
            .hasCoverAtSide(side)) {
            builder.add(ToolboxSlot.CROWBAR);
        }
        builder.add(otherTools);
        return builder.build();
    }
}
