package tectech.voidcraft.uss;

import net.minecraft.nbt.NBTTagCompound;

/** USSCommandMove defines the travel-leg move command. */
public final class USSCommandMove implements USSCommandHandler {

    @Override
    public int commandId() {
        return USSCommand.MOVE;
    }

    @Override
    public USSCommandStatus begin(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        NBTTagCompound p = node.params();
        String target = p.getString(USSProgramDefaults.PARAM_TARGET);
        if (target.isEmpty()) {
            ctx.log("MOVE: missing target — skipping");
            return USSCommandStatus.FAILED;
        }
        int index = p.hasKey(USSProgramDefaults.PARAM_INDEX) ? p.getInteger(USSProgramDefaults.PARAM_INDEX) : 0;
        USSPosition dest = ctx.resolveMoveTarget(target, index);
        if (dest == null) {
            ctx.log("MOVE: target '" + target + "' (index " + index + ") unresolvable — skipping");
            return USSCommandStatus.FAILED;
        }
        double dist = ctx.distanceTo(dest);
        if (!ctx.startLeg(dest, dist, USSWorkKind.TRAVEL)) {
            ctx.log("MOVE: leg start refused — skipping");
            return USSCommandStatus.FAILED;
        }
        return USSCommandStatus.RUNNING;
    }

    @Override
    public USSCommandStatus tick(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        return ctx.legComplete() ? USSCommandStatus.DONE : USSCommandStatus.RUNNING;
    }
}
