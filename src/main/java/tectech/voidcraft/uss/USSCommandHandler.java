package tectech.voidcraft.uss;

import net.minecraft.nbt.NBTTagCompound;

/**
 * {@link USSCommandHandler} is the stateless command handler seam. Per-instruction state is stored in the {@code state}
 * compound supplied by the executor and persisted with the executor cursor. A command is started by {@link #begin}.
 * MOVE, WORK, and WAIT return {@link USSCommandStatus#RUNNING}. WRITE, READ, and STOP return DONE, FAILED, or STOP. An
 * active command is polled each tick by {@link #tick}. The leg completion is polled by MOVE and WORK through
 * {@link USSExecutionContext#legComplete()}. The WAIT countdown is decremented. A handler, a
 * {@link USSCommandRegistry#register} entry, and an id in {@link USSCommand} are required to add a command. The
 * executor and program format remain unchanged when a command is added.
 */
public interface USSCommandHandler {

    /** Returns the command id for this implementation. */
    int commandId();

    /**
     * Starts a command with the execution context, node, and persistent state.
     *
     * @param ctx   the game execution context
     * @param node  the command node and parameters
     * @param state the instruction state persisted across save and reload
     * @return RUNNING while the command is active, or DONE, FAILED, or STOP
     */
    USSCommandStatus begin(USSExecutionContext ctx, USSNode node, NBTTagCompound state);

    /**
     * Polls an active command with the execution context, node, and persistent state.
     *
     * @param ctx   the game execution context
     * @param node  the active command node
     * @param state the persisted instruction state
     * @return RUNNING while polling continues, or DONE, FAILED, or STOP
     */
    USSCommandStatus tick(USSExecutionContext ctx, USSNode node, NBTTagCompound state);
}
