package tectech.voidcraft.uss;

import java.util.Arrays;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/**
 * The USS global variable space stores strings in fixed slots.
 *
 * <p>
 * An unwritten slot reads as the empty string. An explicit empty write is recorded, so written and unwritten slots
 * differ through {@link #isWritten(int)}.
 *
 * <p>
 * The space is immutable and copy-on-write. {@link #set(int, String)} returns a new instance. NBT round-trip is sparse
 * and serializes only written slots. The space is null-safe, pure, and testable in a bare JVM. Ships, external
 * machines, and the UI share one space on the USS.
 */
public final class USSVariableSpace {

    public static final int SLOT_COUNT = 256;

    private final String[] slots;

    private USSVariableSpace(String[] slots) {
        this.slots = slots;
    }

    /** A fresh space has all slots unwritten. */
    public static USSVariableSpace fresh() {
        return new USSVariableSpace(new String[SLOT_COUNT]);
    }

    /**
     * @param slot the slot from 0 through 255
     * @return the slot string, or the empty string when the slot is unwritten or out of range
     */
    public String get(int slot) {
        if (slot < 0 || slot >= SLOT_COUNT) {
            return "";
        }
        String value = slots[slot];
        return value == null ? "" : value;
    }

    /**
     * @param slot the slot from 0 through 255. Out-of-range slots return false.
     */
    public boolean isWritten(int slot) {
        return slot >= 0 && slot < SLOT_COUNT && slots[slot] != null;
    }

    /**
     * The method writes a slot using copy-on-write.
     *
     * @param slot  the slot from 0 through 255. An out-of-range slot returns this instance unchanged.
     * @param value the string, or null for the empty string
     * @return a new space with the slot written, or this instance when the slot is out of range
     */
    public USSVariableSpace set(int slot, String value) {
        if (slot < 0 || slot >= SLOT_COUNT) {
            return this;
        }
        String[] copy = slots.clone();
        copy[slot] = value == null ? "" : value;
        return new USSVariableSpace(copy);
    }

    /** The method returns the number of written slots. */
    public int writtenCount() {
        int n = 0;
        for (String value : slots) {
            if (value != null) {
                n++;
            }
        }
        return n;
    }

    // region NBT

    /** @return a sparse NBT list of slot and value compounds for written slots only */
    public NBTTagList writeToNBT() {
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (slots[i] != null) {
                NBTTagCompound tag = new NBTTagCompound();
                tag.setInteger("i", i);
                tag.setString("s", slots[i]);
                list.appendTag(tag);
            }
        }
        return list;
    }

    /**
     * @param list the list written by {@link #writeToNBT()}, or null
     * @return the space, which is never null. Out-of-range slots and non-compound entries are dropped.
     */
    public static USSVariableSpace readFromNBT(NBTTagList list) {
        String[] slots = new String[SLOT_COUNT];
        if (list != null) {
            for (int i = 0; i < list.tagCount(); i++) {
                Object tag = list.tagList.get(i); // raw element because NBTTagList in 1.7.10 does not have an untyped
                                                  // get(int)
                if (!(tag instanceof NBTTagCompound)) {
                    continue;
                }
                NBTTagCompound compound = (NBTTagCompound) tag;
                int slot = compound.getInteger("i");
                if (slot < 0 || slot >= SLOT_COUNT) {
                    continue;
                }
                slots[slot] = compound.getString("s");
            }
        }
        return new USSVariableSpace(slots);
    }

    // endregion

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof USSVariableSpace)) return false;
        return Arrays.equals(slots, ((USSVariableSpace) o).slots);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(slots);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("USSVariableSpace[");
        boolean first = true;
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (slots[i] != null) {
                if (!first) sb.append(", ");
                first = false;
                sb.append(i)
                    .append('=')
                    .append(slots[i]);
            }
        }
        return sb.append(']')
            .toString();
    }
}
