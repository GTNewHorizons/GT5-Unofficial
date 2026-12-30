package tectech.voidcraft.multiblock;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import tectech.voidcraft.ship.VoidcraftComponent;

/**
 * The audit checks multiblock component cells in an assembler scan volume.
 *
 * <p>
 * The audit uses plain data and is testable in a bare JVM.
 *
 * <ul>
 * <li>An incomplete component structure uses {@link #ERROR_INCOMPLETE}.</li>
 * <li>A formed component uses {@link #ERROR_OUT_OF_VOLUME} when the volume has fewer than expectedCells times the
 * controller count.</li>
 * <li>Stray casings are tolerated as inert mass and add small mass to the digitized stats.</li>
 * </ul>
 */
public final class MultiblockAudit {

    /** The found component structure is incomplete. */
    public static final String ERROR_INCOMPLETE = "voidcraft_multiblock_incomplete";

    /** The formed component structure extends beyond the scanned volume. */
    public static final String ERROR_OUT_OF_VOLUME = "voidcraft_multiblock_out_of_volume";

    private MultiblockAudit() {}

    /** The component audit has registration data and cell counts for one scan. */
    public static final class ComponentAudit {

        public final VoidcraftComponent controller;
        public final List<VoidcraftComponent> casings;
        public final int expectedCells;
        public final long controllerCells;
        public final long casingCells;
        public final int formedControllers;

        public ComponentAudit(VoidcraftComponent controller, List<VoidcraftComponent> casings, int expectedCells,
            long controllerCells, long casingCells, int formedControllers) {
            this.controller = controller;
            this.casings = casings;
            this.expectedCells = expectedCells;
            this.controllerCells = controllerCells;
            this.casingCells = casingCells;
            this.formedControllers = formedControllers;
        }
    }

    /**
     * @param audits one {@link ComponentAudit} per component type found in the volume
     * @return the unique error keys, or an empty list when the volume is fine
     */
    public static List<String> audit(Collection<ComponentAudit> audits) {
        List<String> errors = new ArrayList<>();
        for (ComponentAudit a : audits) {
            if (a.controllerCells <= 0) {
                continue; // stray casings are tolerated as inert mass when this type has zero controllers
            }
            if (a.formedControllers < a.controllerCells) {
                addOnce(errors, ERROR_INCOMPLETE);
                continue;
            }
            long total = a.controllerCells + a.casingCells;
            long required = (long) a.expectedCells * a.controllerCells;
            if (total < required) {
                addOnce(errors, ERROR_OUT_OF_VOLUME);
            }
        }
        return Collections.unmodifiableList(errors);
    }

    private static void addOnce(List<String> errors, String key) {
        if (!errors.contains(key)) {
            errors.add(key);
        }
    }
}
