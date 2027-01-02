package tectech.voidcraft.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraftforge.common.util.ForgeDirection;

import gregtech.api.metatileentity.MetaTileEntity;
import tectech.voidcraft.machine.AssemblyBayLayout;

/** Assembler render state stores dimension ids for identity checks against the rendered world. */
public final class AssemblerVisuals {

    public static final class Snapshot {

        /** The machine's dimension id (the render handler skips machines of other dimensions). */
        public final int dimensionId;
        public final MetaTileEntity machine;
        public final int x, y, z;
        /** Machine front direction, ForgeDirection ordinal. */
        public final int facing;
        /** Scan volume size in blocks (cross-section width, cross-section height, depth along the front). */
        public final int volumeX, volumeY, volumeZ;
        /** True for the voidbase assembler (15×15×15 volume), false for the voidcraft (5×5×10). */
        public final boolean base;
        public final boolean machineValid;
        /** The assembler is actively digitizing (work bar running). */
        public final boolean scanning;

        Snapshot(int dimensionId, MetaTileEntity machine, int x, int y, int z, int facing, int volumeX, int volumeY,
            int volumeZ, boolean base, boolean machineValid, boolean scanning) {
            this.dimensionId = dimensionId;
            this.machine = machine;
            this.x = x;
            this.y = y;
            this.z = z;
            this.facing = facing;
            this.volumeX = volumeX;
            this.volumeY = volumeY;
            this.volumeZ = volumeZ;
            this.base = base;
            this.machineValid = machineValid;
            this.scanning = scanning;
        }

        public boolean equalsState(Snapshot other) {
            return other != null && dimensionId == other.dimensionId
                && x == other.x
                && y == other.y
                && z == other.z
                && facing == other.facing
                && volumeX == other.volumeX
                && volumeY == other.volumeY
                && volumeZ == other.volumeZ
                && base == other.base
                && machineValid == other.machineValid
                && scanning == other.scanning;
        }
    }

    private static final Map<MetaTileEntity, Snapshot> SNAPSHOTS = new ConcurrentHashMap<>();

    /** The world tick each machine last published at (stale snapshots are dropped). */
    private static final Map<MetaTileEntity, Long> SEEN = new ConcurrentHashMap<>();

    /** Ticks without a publish after which a snapshot is dropped. */
    static final long STALE_TICKS = 40L;

    /**
     * @param worldTime the client world's tick (the staleness clock)
     */
    public static void publish(MetaTileEntity machine, int dimensionId, int x, int y, int z, int facing, int volumeX,
        int volumeY, int volumeZ, boolean base, boolean machineValid, boolean scanning, long worldTime) {
        publish(machine, dimensionId, x, y, z, facing, volumeX, volumeY, volumeZ, base, machineValid, scanning);
        SEEN.put(machine, worldTime);
    }

    /** @return the snapshots refreshed within {@link #STALE_TICKS} of the world tick (stale ones are dropped) */
    public static List<Snapshot> current(long worldTime) {
        java.util.Iterator<Map.Entry<MetaTileEntity, Snapshot>> it = SNAPSHOTS.entrySet()
            .iterator();
        while (it.hasNext()) {
            Map.Entry<MetaTileEntity, Snapshot> entry = it.next();
            Long seen = SEEN.get(entry.getKey());
            if (seen != null && (worldTime - seen > STALE_TICKS || worldTime < seen)) {
                it.remove();
                SEEN.remove(entry.getKey());
            }
        }
        return current();
    }

    public static void publish(MetaTileEntity machine, int dimensionId, int x, int y, int z, int facing, int volumeX,
        int volumeY, int volumeZ, boolean base, boolean machineValid, boolean scanning) {
        Snapshot next = new Snapshot(
            dimensionId,
            machine,
            x,
            y,
            z,
            facing,
            volumeX,
            volumeY,
            volumeZ,
            base,
            machineValid,
            scanning);
        if (shouldReplace(SNAPSHOTS.get(machine), next)) {
            SNAPSHOTS.put(machine, next);
        }
    }

    /** True when the new snapshot should replace the current one (a missing current one always replaces). */
    static boolean shouldReplace(Snapshot current, Snapshot next) {
        return current == null || !current.equalsState(next);
    }

    /** Remove this machine's snapshot. Called from the assembler's onRemoval. */
    public static void unpublish(MetaTileEntity machine) {
        SNAPSHOTS.remove(machine);
        SEEN.remove(machine);
    }

    /** Point-in-time copy of all current snapshots. Called from the render thread. */
    public static List<Snapshot> current() {
        return new ArrayList<>(SNAPSHOTS.values());
    }

    // ---- scan volume geometry (mirrors the assemblers' scanCell) ----

    /**
     * The scan-plane axes use X-Z for up and down, Y-Z for east and west, and X-Y for north and south.
     *
     * @param frontOrdinal the machine's front direction (ForgeDirection ordinal)
     * @return {a1x, a1y, a1z, a2x, a2y, a2z}
     */
    public static double[] scanAxes(int frontOrdinal) {
        ForgeDirection front = ForgeDirection.getOrientation(frontOrdinal);
        double[] axes = new double[6];
        if (front.offsetY != 0) {
            axes[0] = 1.0;
            axes[5] = 1.0;
        } else if (front.offsetX != 0) {
            axes[1] = 1.0;
            axes[5] = 1.0;
        } else {
            axes[0] = 1.0;
            axes[4] = 1.0;
        }
        return axes;
    }

    /**
     * @return {x, y, z}
     */
    public static double[] scanCell(int i, int j, int depth, int bx, int by, int bz, int frontOrdinal, double[] axes) {
        ForgeDirection front = ForgeDirection.getOrientation(frontOrdinal);
        return new double[] { bx + front.offsetX * depth + axes[0] * i + axes[3] * j,
            by + front.offsetY * depth + axes[1] * i + axes[4] * j,
            bz + front.offsetZ * depth + axes[2] * i + axes[5] * j };
    }

    /**
     * @param half   scan cross-section half size ((volumeSize - 1) / 2)
     * @param width  grid width (a1 axis size)
     * @param height grid height (a2 axis size)
     */
    public static int gridIndex(int i, int j, int depth, int half, int width, int height) {
        return i + half + width * (j + half + height * (depth - 1));
    }

    /**
     * @return {near plane, far plane}
     */
    public static double[] planeDepths(double t, int depth) {
        double halfDepth = depth / 2.0;
        return new double[] { 0.5 + t * halfDepth, depth + 0.5 - t * halfDepth };
    }

    /**
     * @param frontOrdinal the machine's front direction
     * @param base         a Voidbase Assembler (else a Voidcraft Assembler), the two control rooms differ in depth
     * @return {dx, dy, dz}
     */
    public static double[] tableOffset(int frontOrdinal, boolean base) {
        ForgeDirection front = ForgeDirection.getOrientation(frontOrdinal);
        AssemblyBayLayout.Kind kind = base ? AssemblyBayLayout.Kind.VOIDBASE : AssemblyBayLayout.Kind.VOIDCRAFT;
        double behind = -kind.tableZ();
        if (front.offsetY != 0) {
            return new double[] { 0.0, -front.offsetY * behind, 0.0 };
        }
        return new double[] { -front.offsetX * behind, AssemblyBayLayout.TABLE_Y + 0.5, -front.offsetZ * behind };
    }

    private AssemblerVisuals() {
        throw new AssertionError("Static helpers");
    }
}
