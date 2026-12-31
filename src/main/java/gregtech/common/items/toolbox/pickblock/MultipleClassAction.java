package gregtech.common.items.toolbox.pickblock;

import java.util.List;
import java.util.Set;

import net.minecraftforge.common.util.ForgeDirection;

import com.google.common.collect.ImmutableList;

import gregtech.api.enums.ToolboxSlot;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;

/**
 * Convenience action for returning a static list of tools for any class in a set.
 */
public class MultipleClassAction implements IDeciderAction {

    private final Set<Class<?>> validClasses;
    private final ToolboxSlot[] slotsWhenValid;

    public MultipleClassAction(final Set<Class<?>> validClasses, final ToolboxSlot... slots) {
        this.validClasses = validClasses;
        this.slotsWhenValid = slots;
    }

    @Override
    public boolean isValid(final Object obj) {
        final Class<?> objClass = obj.getClass();

        for (Class<?> c : validClasses) {
            if (c.isAssignableFrom(objClass)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public List<ToolboxSlot> apply(final Object obj, final ForgeDirection side) {
        if (obj instanceof final IMetaTileEntity mte) {
            return CoverableAction.addCrowbar(mte, side, slotsWhenValid);
        }
        return ImmutableList.copyOf(slotsWhenValid);
    }
}
