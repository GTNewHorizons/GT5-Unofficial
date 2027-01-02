package tectech.voidcraft.uss;

import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;

import gregtech.api.enums.Materials;

/**
 * One in-flight transfer moves cargo between two ship cargo storages.
 *
 * <p>
 * The game side has at most one transfer per executing ship. Each machine tick advances the pacing countdown. After
 * each {@code ticksPerUnit}-tick interval, one cargo unit is moved from the source cargo storage to the target cargo
 * storage. One unit is one item or {@code CargoHold.MB_PER_UNIT} mB of fluid. The name filter, unit limit, and target
 * capacity are honored. A full target stops the transfer and the remainder is left in the source.
 *
 * <p>
 * The returned cargo storages are immutable. A null storage means that the tick left the storage unchanged. The updated
 * cargo storages and derived cargo NBT are applied to the ships by the caller. For SEND, the source is the executing
 * ship. For TAKE, the direction is reversed.
 *
 * <p>
 * The class uses plain Java and NBT data and is testable in a bare JVM.
 */
public final class USSCargoTransfer {

    public static final String FILTER_ALL = "*";

    public static final String REASON_TARGET_FULL = "target full";
    public static final String REASON_LIMIT_REACHED = "amount limit reached";
    public static final String REASON_NO_CARGO = "no matching cargo left";
    public static final String REASON_NO_HOLD = "no cargo hold";

    private final String filter;
    private final long limit;
    private long transferred;
    private int countdown;
    private final int ticksPerUnit;

    private USSCargoTransfer(String filter, long limit, int ticksPerUnit) {
        this.filter = filter;
        this.limit = Math.max(-1L, limit);
        this.ticksPerUnit = Math.max(1, ticksPerUnit);
        this.countdown = this.ticksPerUnit;
    }

    /**
     * Arm a fresh transfer.
     *
     * @param filter       the name filter. Null, empty, and {@code "*"} select match-all. Other filters are
     *                     case-insensitive item keys or material names.
     * @param limit        the unit limit. A negative value below -1 is clamped to -1.
     * @param ticksPerUnit the pacing in machine ticks per cargo unit, at least 1
     * @return the armed transfer, whose first unit arrives after {@code ticksPerUnit} ticks
     */
    public static USSCargoTransfer arm(String filter, long limit, int ticksPerUnit) {
        return new USSCargoTransfer(normalizeFilter(filter), limit, ticksPerUnit);
    }

    /**
     * Advance the transfer by one machine tick.
     *
     * @param source the source ship's current cargo storage. For SEND the source is the executing ship. For TAKE the
     *               source is the target ship.
     * @param target the target ship's current cargo storage
     * @return the tick result, which is never null
     */
    public Result tick(CargoHold source, CargoHold target) {
        if (source == null || target == null) {
            return new Result(false, REASON_NO_HOLD, null, null);
        }
        countdown--;
        if (countdown > 0) {
            return new Result(true, null, null, null);
        }
        if (remaining() == 0) {
            return new Result(false, REASON_LIMIT_REACHED, null, null);
        }
        if (target.remainingUnits() <= 0L) {
            return new Result(false, REASON_TARGET_FULL, null, null);
        }
        // The next matching unit is an item in insertion order, then a fluid.
        for (Map.Entry<String, Long> e : source.getItems()
            .entrySet()) {
            if (e.getValue() != null && e.getValue() > 0L && matches(filter, e.getKey())) {
                return moveItem(source, target, e.getKey());
            }
        }
        for (Map.Entry<Materials, Long> e : source.getFluids()
            .entrySet()) {
            if (e.getValue() != null && e.getValue() >= CargoHold.MB_PER_UNIT
                && matches(
                    filter,
                    e.getKey()
                        .getName())) {
                return moveFluid(source, target, e.getKey());
            }
        }
        return new Result(false, REASON_NO_CARGO, null, null);
    }

    private Result moveItem(CargoHold source, CargoHold target, String key) {
        return finishTick(source.removeItem(key, 1L), target.addItem(key, 1L));
    }

    private Result moveFluid(CargoHold source, CargoHold target, Materials material) {
        return finishTick(
            source.removeFluids(material, CargoHold.MB_PER_UNIT),
            target.addFluids(material, CargoHold.MB_PER_UNIT));
    }

    private Result finishTick(CargoHold source, CargoHold target) {
        transferred++;
        if (remaining() == 0) {
            return new Result(false, REASON_LIMIT_REACHED, source, target);
        }
        countdown = ticksPerUnit;
        return new Result(true, null, source, target);
    }

    /** The method returns the units moved so far. */
    public long transferred() {
        return transferred;
    }

    /** The method returns the units left to move, with -1 for unlimited. */
    public long remaining() {
        return (limit < 0L) ? -1L : Math.max(0L, limit - transferred);
    }

    /** The method returns the normalized filter, with the empty string for match-all. */
    public String getFilter() {
        return filter;
    }

    /**
     * A filter is normalized to match-all when the raw value is null, blank, or {@code "*"}.
     *
     * @param filter the raw filter parameter
     * @return the normalized filter, which is never null
     */
    public static String normalizeFilter(String filter) {
        if (filter == null) {
            return "";
        }
        String f = filter.trim();
        if (f.isEmpty() || FILTER_ALL.equals(f)) {
            return "";
        }
        return f;
    }

    /**
     * A cargo entry passes the normalized filter when the filter is match-all or the entry name matches
     * case-insensitively.
     *
     * @param normalizedFilter the filter from {@link #normalizeFilter}. A null filter is match-all.
     * @param name             the cargo entry name, which is an item key or fluid material name
     * @return true when the entry may transfer
     */
    public static boolean matches(String normalizedFilter, String name) {
        if (normalizedFilter == null || normalizedFilter.isEmpty()) {
            return true;
        }
        if (name == null || name.isEmpty()) {
            return false;
        }
        return normalizedFilter.equalsIgnoreCase(name);
    }

    /**
     * The transfer state is serialized into {@code nbt}, including filter, limit, progress, and pacing phase.
     *
     * <p>
     * One serialized transfer per in-flight SEND or TAKE is saved with the fleet MTE. A ship saved mid-transfer resumes
     * at the saved progress. The program cursor is persisted separately for each ship.
     */
    public void writeToNBT(NBTTagCompound nbt) {
        nbt.setString(TAG_FILTER, filter);
        nbt.setLong(TAG_LIMIT, limit);
        nbt.setLong(TAG_TRANSFERRED, transferred);
        nbt.setInteger(TAG_COUNTDOWN, countdown);
        nbt.setInteger(TAG_TICKS_PER_UNIT, ticksPerUnit);
    }

    /**
     * Restore a transfer from {@link #writeToNBT}.
     *
     * @param nbt the serialized transfer
     * @return the restored transfer with progress and pacing phase, or null when a core tag is missing. A corrupt
     *         transfer is dropped by the caller so a half-leg is not restarted.
     */
    public static USSCargoTransfer readFromNBT(NBTTagCompound nbt) {
        if (nbt == null || !nbt.hasKey(TAG_FILTER) || !nbt.hasKey(TAG_LIMIT) || !nbt.hasKey(TAG_TICKS_PER_UNIT)) {
            return null;
        }
        USSCargoTransfer transfer = new USSCargoTransfer(
            normalizeFilter(nbt.getString(TAG_FILTER)),
            nbt.getLong(TAG_LIMIT),
            nbt.getInteger(TAG_TICKS_PER_UNIT));
        transfer.transferred = nbt.hasKey(TAG_TRANSFERRED) ? Math.max(0L, nbt.getLong(TAG_TRANSFERRED)) : 0L;
        int countdown = nbt.hasKey(TAG_COUNTDOWN) ? nbt.getInteger(TAG_COUNTDOWN) : transfer.ticksPerUnit;
        if (countdown < 0 || countdown > transfer.ticksPerUnit) {
            countdown = transfer.ticksPerUnit;
        }
        transfer.countdown = countdown;
        return transfer;
    }

    /** This result is the outcome of one transfer tick. */
    public static final class Result {

        /** The transfer is still running when this flag is true. */
        public final boolean running;
        /** The stop reason is null while the transfer is running. */
        public final String reason;
        /** The source cargo storage after this tick is stored here, with null for unchanged. */
        public final CargoHold source;
        /** The target cargo storage after this tick is stored here, with null for unchanged. */
        public final CargoHold target;

        Result(boolean running, String reason, CargoHold source, CargoHold target) {
            this.running = running;
            this.reason = reason;
            this.source = source;
            this.target = target;
        }
    }

    private static final String TAG_FILTER = "vc_tr_filter";
    private static final String TAG_LIMIT = "vc_tr_limit";
    private static final String TAG_TRANSFERRED = "vc_tr_transferred";
    private static final String TAG_COUNTDOWN = "vc_tr_countdown";
    private static final String TAG_TICKS_PER_UNIT = "vc_tr_ticks_per_unit";
}
