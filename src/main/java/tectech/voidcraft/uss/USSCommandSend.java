package tectech.voidcraft.uss;

import net.minecraft.nbt.NBTTagCompound;

/** USSCommandSend defines the ship-to-ship cargo transfer command. */
public final class USSCommandSend implements USSCommandHandler {

    @Override
    public int commandId() {
        return USSCommand.SEND;
    }

    @Override
    public USSCommandStatus begin(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        NBTTagCompound p = node.params();
        String target = p.getString(USSProgramDefaults.PARAM_TARGET);
        if (target.isEmpty()) {
            ctx.log("SEND: missing target — skipping");
            return USSCommandStatus.FAILED;
        }
        long amount = readLongParam(p, USSProgramDefaults.PARAM_AMOUNT, -1L);
        String filter = p.getString(USSProgramDefaults.PARAM_FILTER);
        if (ctx.transferStart(USSCommand.SEND, target, amount, filter)) {
            return USSCommandStatus.RUNNING;
        }
        ctx.log("SEND: cannot transfer to '" + target + "' — skipping");
        return USSCommandStatus.FAILED;
    }

    @Override
    public USSCommandStatus tick(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        return ctx.transferTick(USSCommand.SEND) ? USSCommandStatus.RUNNING : USSCommandStatus.DONE;
    }

    static long readLongParam(NBTTagCompound p, String key, long def) {
        if (p == null || !p.hasKey(key)) {
            return def;
        }
        if (p.hasKey(key, 3)) { // NBTTagInt
            return p.getInteger(key);
        }
        if (p.hasKey(key, 4)) { // NBTTagLong
            return p.getLong(key);
        }
        if (p.hasKey(key, 8)) { // NBTTagString
            try {
                return Long.parseLong(
                    p.getString(key)
                        .trim());
            } catch (RuntimeException ex) {
                return def;
            }
        }
        return def;
    }
}
