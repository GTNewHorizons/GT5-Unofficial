package gregtech.common.tileentities.machines.multi.purification;

import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;

/**
 * Small wrapper around a MTEPurificationUnitBase, to be stored in the main purification plant controller. May be useful
 * for storing additional data in the controller that the individual units do not need to know about.
 */
public class LinkedPurificationUnit {

    /**
     * Whether this unit is active in the current cycle. We need to keep track of this so units cannot come online in
     * the middle of a cycle and suddenly start processing.
     */
    private boolean mIsActive = false;
    private String cycleState = "unknown";

    private final MTEPurificationUnitBase<?> mMetaTileEntity;

    public LinkedPurificationUnit(MTEPurificationUnitBase<?> unit) {
        this.mMetaTileEntity = unit;
    }

    public MTEPurificationUnitBase<?> metaTileEntity() {
        return mMetaTileEntity;
    }

    /**
     * Whether this unit is considered as active in the current cycle
     *
     * @return true if this unit is active in the current cycle
     */
    public boolean isActive() {
        return mIsActive;
    }

    public void setActive(boolean active) {
        this.mIsActive = active;
        cycleState = "unknown";
    }

    void recordSkippedUnit(PurificationUnitStatus status) {
        cycleState = switch (status) {
            case DISABLED -> "waiting_next_cycle";
            case INCOMPLETE_STRUCTURE -> "incomplete_structure";
            default -> "unknown";
        };
    }

    void recordRecipeFailure() {
        CheckRecipeResult result = mMetaTileEntity.getCheckRecipeResult();
        if (result == CheckRecipeResultRegistry.NO_RECIPE) {
            cycleState = mMetaTileEntity.lackedRecipeFluid() ? "insufficient_fluid" : "no_recipe";
        } else if (result == CheckRecipeResultRegistry.FLUID_OUTPUT_FULL) {
            cycleState = "fluid_output_full";
        } else if (result == CheckRecipeResultRegistry.ITEM_OUTPUT_FULL) {
            cycleState = "item_output_full";
        } else {
            cycleState = "unknown";
        }
    }

    public String getWaterLineState(boolean plantActive, boolean running) {
        return resolveState(
            plantActive,
            running,
            mMetaTileEntity.isAllowedToWork(),
            mMetaTileEntity.status(),
            cycleState);
    }

    static String resolveState(boolean plantActive, boolean running, boolean allowed, PurificationUnitStatus status,
        String cycleState) {
        if (running) return "active";
        if (!allowed) return "disabled";
        if (status == PurificationUnitStatus.INCOMPLETE_STRUCTURE) return "incomplete_structure";
        return plantActive ? cycleState : "plant_idle";
    }
}
