package tectech.voidcraft.uss;

import net.minecraft.nbt.NBTTagCompound;

/**
 * The REPAIR command restores target integrity over time. Energy is drawn from the executor buffer.
 *
 * <p>
 * The repair rate is one integrity per second at the repair draw. A Voidbase runs the command at the base anchor. The
 * target is the base itself by default or a ship at the base. A Voidcraft skips the command because the ship does not
 * have a repair bay.
 *
 * <p>
 * The command runs over time. {@code repairStart} fails when the target cannot be repaired. {@code repairTick}
 * completes when target integrity is full or the target leaves the shared location or is lost.
 *
 * <p>
 * The optional {@code target} parameter accepts empty, {@code SELF}, a fleet index, or a fleet name. Empty and
 * {@code SELF} select the executing entity. Other values use the SEND and TAKE target resolution and shared-location
 * rules.
 */
public final class USSCommandRepair implements USSCommandHandler {

    public static final String TARGET_SELF = "SELF";

    @Override
    public int commandId() {
        return USSCommand.REPAIR;
    }

    @Override
    public USSCommandStatus begin(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        String target = node.params()
            .getString(USSProgramDefaults.PARAM_TARGET);
        if (ctx.repairStart(target)) {
            return USSCommandStatus.RUNNING;
        }
        ctx.log("REPAIR: nothing to repair - skipping");
        return USSCommandStatus.FAILED;
    }

    @Override
    public USSCommandStatus tick(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        return ctx.repairTick() ? USSCommandStatus.RUNNING : USSCommandStatus.DONE;
    }
}
