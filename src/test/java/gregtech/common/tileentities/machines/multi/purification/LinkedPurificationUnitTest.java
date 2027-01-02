package gregtech.common.tileentities.machines.multi.purification;

import static gregtech.common.tileentities.machines.multi.purification.LinkedPurificationUnit.resolveState;
import static gregtech.common.tileentities.machines.multi.purification.PurificationUnitStatus.DISABLED;
import static gregtech.common.tileentities.machines.multi.purification.PurificationUnitStatus.IDLE;
import static gregtech.common.tileentities.machines.multi.purification.PurificationUnitStatus.INCOMPLETE_STRUCTURE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LinkedPurificationUnitTest {

    @Test
    void workPermissionDoesNotCancelRunningCycle() {
        assertEquals("active", resolveState(true, true, false, DISABLED, "unknown"));
        assertEquals("disabled", resolveState(true, false, false, DISABLED, "waiting_next_cycle"));
        assertEquals("waiting_next_cycle", resolveState(true, false, true, IDLE, "waiting_next_cycle"));
    }

    @Test
    void onlyShowSelectionResultForCurrentCycle() {
        assertEquals("unknown", resolveState(true, false, true, IDLE, "unknown"));
        assertEquals("insufficient_fluid", resolveState(true, false, true, IDLE, "insufficient_fluid"));
        assertEquals("plant_idle", resolveState(false, false, true, IDLE, "insufficient_fluid"));
        assertEquals("incomplete_structure", resolveState(true, false, true, INCOMPLETE_STRUCTURE, "no_recipe"));
    }
}
