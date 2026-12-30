package tectech.voidcraft.uss;

import net.minecraft.nbt.NBTTagCompound;

/** A Voidbase is built or filled at the hover point by the CONSTRUCT command. */
public final class USSCommandConstruct implements USSCommandHandler {

    @Override
    public int commandId() {
        return USSCommand.CONSTRUCT;
    }

    @Override
    public USSCommandStatus begin(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        if (ctx.constructStart()) {
            return USSCommandStatus.RUNNING;
        }
        ctx.log("CONSTRUCT: nothing to construct at this hover point - skipping");
        return USSCommandStatus.FAILED;
    }

    @Override
    public USSCommandStatus tick(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        return ctx.constructTick() ? USSCommandStatus.RUNNING : USSCommandStatus.DONE;
    }
}
