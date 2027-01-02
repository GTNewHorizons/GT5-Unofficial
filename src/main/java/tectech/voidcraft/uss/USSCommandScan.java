package tectech.voidcraft.uss;

import net.minecraft.nbt.NBTTagCompound;

/**
 * {@link USSCommandScan} implements the SCAN command. A work leg is started at the ship position with
 * {@link USSWorkKind#SCAN} by the command. The work leg is scanned at the ship scan power. The ripple point is visible
 * to the fleet. The ripple point is made visible to the fleet by the yield. Cargo is not transferred. The yield is
 * applied by the game side when the leg is complete. The leg is polled by the executor. The command parameters are
 * empty because the target is set by the preceding MOVE. The leg is rejected by the game side when the ship has zero
 * scan power. The command is marked as failed.
 */
public final class USSCommandScan implements USSCommandHandler {

    @Override
    public int commandId() {
        return USSCommand.SCAN;
    }

    @Override
    public USSCommandStatus begin(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        if (!ctx.startLeg(ctx.position(), 0.0, USSWorkKind.SCAN)) {
            ctx.log("SCAN: work-leg start refused — skipping");
            return USSCommandStatus.FAILED;
        }
        return USSCommandStatus.RUNNING;
    }

    @Override
    public USSCommandStatus tick(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        return ctx.legComplete() ? USSCommandStatus.DONE : USSCommandStatus.RUNNING;
    }
}
