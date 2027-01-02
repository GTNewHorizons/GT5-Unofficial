package tectech.voidcraft.uss;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;

/**
 * The WRITE command writes a value into the 256-slot USS variable space. Data is communicated out of the USS.
 *
 * <p>
 * The {@code value} parameter accepts a plain string or a nested {@link USSValue} compound. LITERAL, VAR, and STAT
 * values are accepted by the compound form. The {@code slot} parameter accepts an index from 0 to 255 and defaults to
 * 0. Immediate completion is used for this command.
 */
public final class USSCommandWrite implements USSCommandHandler {

    /** Param key: the value (string, or a nested USSValue compound). */
    public static final String PARAM_VALUE = "value";
    /** Param key: the destination slot (0..255). */
    public static final String PARAM_SLOT = "slot";

    @Override
    public int commandId() {
        return USSCommand.WRITE;
    }

    @Override
    public USSCommandStatus begin(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        NBTTagCompound p = node.params();
        int slot = p.hasKey(PARAM_SLOT) ? p.getInteger(PARAM_SLOT) : 0;
        NBTBase raw = p.getTag(PARAM_VALUE);
        String value;
        if (raw instanceof NBTTagCompound) {
            value = ctx.resolve(USSValue.readFromNBT((NBTTagCompound) raw));
        } else {
            value = p.getString(PARAM_VALUE);
        }
        ctx.writeVar(slot, value == null ? "" : value);
        return USSCommandStatus.DONE;
    }

    @Override
    public USSCommandStatus tick(USSExecutionContext ctx, USSNode node, NBTTagCompound state) {
        return USSCommandStatus.DONE; // immediate completion is used
    }
}
