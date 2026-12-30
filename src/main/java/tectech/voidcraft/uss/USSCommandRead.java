package tectech.voidcraft.uss;

import net.minecraft.nbt.NBTTagCompound;

/**
 * The READ command copies one USS variable slot into another within the variable space.
 *
 * <p>
 * The variable space is the ship's in/out channel. The value moved by the ship is visible to an external machine
 * reading the destination slot.
 *
 * <p>
 * The command has {@code from} and {@code to} slots from 0 through 255. The command completes immediately with DONE at
 * begin.
 */
public final class USSCommandRead implements USSCommandHandler {

    public static final String PARAM_FROM = "from";
    public static final String PARAM_TO = "to";

    @Override
    public int commandId() {
        return USSCommand.READ;
    }

    @Override
    public USSCommandStatus begin(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        NBTTagCompound p = node.params();
        int from = p.hasKey(PARAM_FROM) ? p.getInteger(PARAM_FROM) : 0;
        int to = p.hasKey(PARAM_TO) ? p.getInteger(PARAM_TO) : 0;
        ctx.writeVar(to, ctx.readVar(from));
        return USSCommandStatus.DONE;
    }

    @Override
    public USSCommandStatus tick(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        return USSCommandStatus.DONE; // the command is immediate and never runs in flight
    }
}
