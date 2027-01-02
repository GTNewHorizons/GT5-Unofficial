package tectech.voidcraft.uss;

import net.minecraft.nbt.NBTTagCompound;

/**
 * Stops the program immediately and drops remaining nodes.
 *
 * <p>
 * The ship remains in place without an implicit return or delivery.
 */
public final class USSCommandStop implements USSCommandHandler {

    @Override
    public int commandId() {
        return USSCommand.STOP;
    }

    @Override
    public USSCommandStatus begin(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        return USSCommandStatus.STOP;
    }

    @Override
    public USSCommandStatus tick(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        return USSCommandStatus.DONE; // begin() stops the program, so tick() is unreachable
    }
}
