package tectech.voidcraft.uss;

import net.minecraft.nbt.NBTTagCompound;

/** USSCommandWait defines a timed wait in program ticks. */
public final class USSCommandWait implements USSCommandHandler {

    /** Param key: the wait duration in ticks. */
    public static final String PARAM_TICKS = "ticks";
    public static final long MAX_WAIT_TICKS = 2_147_483_647L;
    /** State key: the remaining ticks. */
    public static final String STATE_REMAINING = "t";

    @Override
    public int commandId() {
        return USSCommand.WAIT;
    }

    @Override
    public USSCommandStatus begin(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        NBTTagCompound p = node.params();
        long ticks = p.hasKey(PARAM_TICKS) ? p.getLong(PARAM_TICKS) : 0L;
        if (ticks <= 0L) {
            return USSCommandStatus.DONE;
        }
        if (ticks > MAX_WAIT_TICKS) {
            ticks = MAX_WAIT_TICKS;
        }
        state.setLong(STATE_REMAINING, ticks);
        return USSCommandStatus.RUNNING;
    }

    @Override
    public USSCommandStatus tick(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        long remaining = state.getLong(STATE_REMAINING) - 1L;
        state.setLong(STATE_REMAINING, remaining);
        return remaining <= 0L ? USSCommandStatus.DONE : USSCommandStatus.RUNNING;
    }
}
