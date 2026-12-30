package tectech.voidcraft.uss;

import net.minecraft.nbt.NBTTagCompound;

/** A fixed-duration stabilization window is run by the STABILIZE command. */
public final class USSCommandStabilize implements USSCommandHandler {

    /** Param key: the window length in ticks. */
    public static final String PARAM_TICKS = "ticks";
    public static final long MAX_STABILIZE_TICKS = 2_147_483_647L;

    @Override
    public int commandId() {
        return USSCommand.STABILIZE;
    }

    @Override
    public USSCommandStatus begin(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        NBTTagCompound p = node.params();
        long ticks = p.hasKey(PARAM_TICKS) ? p.getLong(PARAM_TICKS) : 0L;
        if (ticks <= 0L) {
            return USSCommandStatus.DONE;
        }
        if (ticks > MAX_STABILIZE_TICKS) {
            ticks = MAX_STABILIZE_TICKS;
        }
        if (ctx.stabilizeStart(ticks)) {
            return USSCommandStatus.RUNNING;
        }
        ctx.log("STABILIZE: no stabilization window available - skipping");
        return USSCommandStatus.FAILED;
    }

    @Override
    public USSCommandStatus tick(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        return ctx.stabilizeTick() ? USSCommandStatus.RUNNING : USSCommandStatus.DONE;
    }
}
