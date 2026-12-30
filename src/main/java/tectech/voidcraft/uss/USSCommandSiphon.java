package tectech.voidcraft.uss;

import net.minecraft.nbt.NBTTagCompound;

/** USSCommandSiphon defines the star-siphon work-leg command. */
public final class USSCommandSiphon implements USSCommandHandler {

    @Override
    public int commandId() {
        return USSCommand.SIPHON;
    }

    @Override
    public USSCommandStatus begin(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        if (!ctx.startLeg(ctx.position(), 0.0, USSWorkKind.SIPHON)) {
            ctx.log("SIPHON: work-leg start refused — skipping");
            return USSCommandStatus.FAILED;
        }
        return USSCommandStatus.RUNNING;
    }

    @Override
    public USSCommandStatus tick(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        return ctx.legComplete() ? USSCommandStatus.DONE : USSCommandStatus.RUNNING;
    }
}
