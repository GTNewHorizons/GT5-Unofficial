package tectech.voidcraft.uss;

import net.minecraft.nbt.NBTTagCompound;

/**
 * A work leg of kind {@link USSWorkKind#MINE} is used to mine the current target planet. The leg duration is selected
 * from the shared tables using mining power. Real-time execution occurs on the game side, and the executor polls
 * completion.
 *
 * <p>
 * The parameter list is empty. The current target is set by the preceding MOVE. The result is SKIP when mining power is
 * zero.
 */
public final class USSCommandMine implements USSCommandHandler {

    @Override
    public int commandId() {
        return USSCommand.MINE;
    }

    @Override
    public USSCommandStatus begin(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        if (!ctx.startLeg(ctx.position(), 0.0, USSWorkKind.MINE)) {
            ctx.log("MINE: work-leg start refused — skipping");
            return USSCommandStatus.FAILED;
        }
        return USSCommandStatus.RUNNING;
    }

    @Override
    public USSCommandStatus tick(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        return ctx.legComplete() ? USSCommandStatus.DONE : USSCommandStatus.RUNNING;
    }
}
