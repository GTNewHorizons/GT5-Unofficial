package tectech.voidcraft.uss;

import net.minecraft.nbt.NBTTagCompound;

/**
 * {@link USSCommandTake} implements the TAKE command for ship-to-ship cargo transfer. Cargo is moved from the target
 * ship storage into the executing ship storage by the command. The same {@code amount}, {@code filter}, and
 * {@code target} parameters are used by the command as {@link USSCommandSend}. The shared-location rule is the same as
 * {@link USSCommandSend}. The logistics-power rate is the same as {@link USSCommandSend}. The success contract is the
 * same as {@link USSCommandSend}. The transfer is not refused by the target.
 */
public final class USSCommandTake implements USSCommandHandler {

    @Override
    public int commandId() {
        return USSCommand.TAKE;
    }

    @Override
    public USSCommandStatus begin(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        NBTTagCompound p = node.params();
        String target = p.getString(USSProgramDefaults.PARAM_TARGET);
        if (target.isEmpty()) {
            ctx.log("TAKE: missing target — skipping");
            return USSCommandStatus.FAILED;
        }
        long amount = USSCommandSend.readLongParam(p, USSProgramDefaults.PARAM_AMOUNT, -1L);
        String filter = p.getString(USSProgramDefaults.PARAM_FILTER);
        if (ctx.transferStart(USSCommand.TAKE, target, amount, filter)) {
            return USSCommandStatus.RUNNING;
        }
        ctx.log("TAKE: cannot take from '" + target + "' — skipping");
        return USSCommandStatus.FAILED;
    }

    @Override
    public USSCommandStatus tick(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        return ctx.transferTick(USSCommand.TAKE) ? USSCommandStatus.RUNNING : USSCommandStatus.DONE;
    }
}
