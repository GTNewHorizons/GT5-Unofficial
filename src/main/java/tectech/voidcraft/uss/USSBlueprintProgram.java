package tectech.voidcraft.uss;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;

import tectech.voidcraft.ship.VoidcraftNbt;

/**
 * {@link USSBlueprintProgram} is the program stored in a digitized blueprint item NBT. The item NBT tag is
 * {@link VoidcraftNbt#TAG_PROGRAM}. Server-side edits are applied with {@link USSProgramSync#handle} and written back
 * to the item.
 *
 * <p>
 * The inventory write-back is in the GUI source wrapper, so the program class is bare-JVM safe without entity or MUI2
 * dependencies.
 */
public final class USSBlueprintProgram {

    private USSProgram program;
    private final USSCapabilities caps;
    private String note = "";

    /**
     * @param nbt the blueprint item NBT, or null for an empty program
     */
    public USSBlueprintProgram(NBTTagCompound nbt) {
        this(nbt, null);
    }

    /**
     * @param nbt  the blueprint item NBT, or null for an empty program
     * @param caps the capability set, or null to skip the capability check
     */
    public USSBlueprintProgram(NBTTagCompound nbt, USSCapabilities caps) {
        this.program = readProgram(nbt);
        this.caps = caps;
    }

    /** Returns the program stored in an item NBT, or the empty program when the tag is absent. */
    public static USSProgram readProgram(NBTTagCompound nbt) {
        if (nbt != null && nbt.hasKey(VoidcraftNbt.TAG_PROGRAM)) {
            USSProgram p = USSProgram.readFromNBT(nbt.getTagList(VoidcraftNbt.TAG_PROGRAM, 10));
            if (p != null) {
                return p;
            }
        }
        return USSProgram.empty();
    }

    /**
     * The program is stored in an item NBT. The tag is removed for an empty program, and the node list is stored for a
     * non-empty program.
     */
    public static void writeProgram(NBTTagCompound nbt, USSProgram program) {
        if (nbt == null) {
            return;
        }
        if (program == null || program.isEmpty()) {
            nbt.removeTag(VoidcraftNbt.TAG_PROGRAM);
        } else {
            nbt.setTag(VoidcraftNbt.TAG_PROGRAM, program.writeToNBT());
        }
    }

    /** Returns the non-null current program. */
    public USSProgram getProgram() {
        return program;
    }

    /** Returns the current program as flat row wire strings for GUI list sync. */
    public List<String> getProgramRows() {
        return USSProgramView.rowsJsonList(program);
    }

    /** Returns the last rejected action reason, or an empty string for an accepted action. */
    public String getNote() {
        return note;
    }

    /**
     * The GUI action JSON is applied to the program. The program is replaced and the note is cleared for an accepted
     * action. The program is unchanged and the note is set to the reason for a rejected action. Invalid actions are
     * rejected without throwing an exception.
     *
     * @return the outcome
     */
    public USSProgramSync.Outcome applyAction(String actionJson) {
        USSProgramSync.Outcome outcome = USSProgramSync.handle(program, actionJson, caps);
        if (!outcome.ok) {
            note = outcome.message;
            return outcome;
        }
        program = outcome.program;
        note = "";
        return outcome;
    }
}
