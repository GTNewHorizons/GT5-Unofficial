package tectech.voidcraft.uss;

import net.minecraft.nbt.NBTTagCompound;

/**
 * {@link USSValue} is one string value in a Voidcraft program. A value has one of four kinds:
 * <ul>
 * <li>{@link Kind#LITERAL} is a fixed string of at most {@link USSProgram#MAX_LITERAL_LENGTH} characters.</li>
 * <li>{@link Kind#VAR} is a slot from 0 to 255 in the USS global variable space. The slot is used as an external input
 * and output channel.</li>
 * <li>{@link Kind#STAT} is a ship stat id from the executor stat registry.</li>
 * <li>{@link Kind#LOCATION} is the current position of the ship. The position is resolved at execution time to a
 * coordinate string for the Current location value.</li>
 * </ul>
 *
 * <p>
 * Values are immutable and have NBT round trips. Corrupt NBT is replaced by a safe literal, and reads are null-safe.
 * The value class is pure and bare-JVM safe and does not depend on the Minecraft runtime. {@code USSValueTest} covers
 * the value class.
 */
public final class USSValue {

    /** The value kind (persisted as a stable id). */
    public enum Kind {

        /** A fixed string value. */
        LITERAL(0),
        /** A USS variable slot from 0 to 255. */
        VAR(1),
        /** A ship stat id from the executor registry. */
        STAT(2),
        /**
         * The current position of the ship is resolved at execution time to the coordinate string from
         * {@link USSPosition#coordString()}.
         */
        LOCATION(3);

        private final int id;

        Kind(int id) {
            this.id = id;
        }

        public int getId() {
            return id;
        }

        public static Kind byId(int id) {
            for (Kind kind : values()) {
                if (kind.id == id) return kind;
            }
            return null;
        }
    }

    private final Kind kind;
    private final String literal;
    private final int slot;
    private final int statId;

    private USSValue(Kind kind, String literal, int slot, int statId) {
        this.kind = kind;
        this.literal = literal;
        this.slot = slot;
        this.statId = statId;
    }

    /**
     * @param value the literal string, or an empty string for null. Long strings are truncated to
     *              {@link USSProgram#MAX_LITERAL_LENGTH}
     */
    public static USSValue literal(String value) {
        String s = value == null ? "" : value;
        if (s.length() > USSProgram.MAX_LITERAL_LENGTH) {
            s = s.substring(0, USSProgram.MAX_LITERAL_LENGTH);
        }
        return new USSValue(Kind.LITERAL, s, 0, 0);
    }

    /**
     * @param slot the USS variable slot (clamped to 0..255)
     */
    public static USSValue variable(int slot) {
        return new USSValue(Kind.VAR, "", clampSlot(slot), 0);
    }

    /**
     * @param statId the ship stat id (clamped to ≥ 0)
     */
    public static USSValue stat(int statId) {
        return new USSValue(Kind.STAT, "", 0, Math.max(0, statId));
    }

    /**
     * Returns the location value. The location is resolved at execution time to the current position coordinate string
     * of the ship from {@link USSPosition#coordString()}.
     */
    public static USSValue location() {
        return new USSValue(Kind.LOCATION, "", 0, 0);
    }

    public Kind kind() {
        return kind;
    }

    public String literal() {
        return literal;
    }

    public int slot() {
        return slot;
    }

    public int statId() {
        return statId;
    }

    static int clampSlot(int slot) {
        return Math.max(0, Math.min(USSVariableSpace.SLOT_COUNT - 1, slot));
    }

    // region NBT

    public NBTTagCompound writeToNBT() {
        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setInteger("k", kind.getId());
        nbt.setString("s", literal);
        nbt.setInteger("v", slot);
        nbt.setInteger("st", statId);
        return nbt;
    }

    /**
     * Returns the value read from an NBT compound. The result is never null. The empty literal is returned for a
     * missing kind or corrupt NBT.
     *
     * @param nbt the compound as written by {@link #writeToNBT()}, or null
     * @return the value
     */
    public static USSValue readFromNBT(NBTTagCompound nbt) {
        if (nbt == null) {
            return literal("");
        }
        Kind kind = Kind.byId(nbt.getInteger("k"));
        if (kind == null) {
            return literal(nbt.getString("s")); // The stored string is used as a literal for an unknown kind
        }
        switch (kind) {
            case VAR:
                return variable(nbt.getInteger("v"));
            case STAT:
                return stat(nbt.getInteger("st"));
            case LOCATION:
                return location();
            case LITERAL:
            default:
                return literal(nbt.getString("s"));
        }
    }

    // endregion

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof USSValue)) return false;
        USSValue other = (USSValue) o;
        return slot == other.slot && statId == other.statId && kind == other.kind && literal.equals(other.literal);
    }

    @Override
    public int hashCode() {
        int h = kind.hashCode();
        h = 31 * h + literal.hashCode();
        h = 31 * h + slot;
        h = 31 * h + statId;
        return h;
    }

    @Override
    public String toString() {
        switch (kind) {
            case VAR:
                return "VAR" + slot;
            case STAT:
                return "STAT" + statId;
            case LOCATION:
                return "LOC";
            case LITERAL:
            default:
                return '"' + literal + '"';
        }
    }
}
