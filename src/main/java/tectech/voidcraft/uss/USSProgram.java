package tectech.voidcraft.uss;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/**
 * {@link USSProgram} is an ordered root list of {@link USSNode} objects. The controller program is digitized into the
 * ship item NBT tag {@code vc_program} and executed by the per-ship executor.
 *
 * <p>
 * The NBT read path has limits from {@link #MAX_NODES} and {@link #MAX_DEPTH}. A program that exceeds either cap is
 * replaced by the empty program. The empty program is returned instead of a partial program or migration for corrupt or
 * oversized NBT. The in-code path {@link #of(List)} does not enforce these caps.
 *
 * <p>
 * The program is immutable and is backed only by NBT and JDK classes. {@code USSProgramTest} covers the program in a
 * bare JVM.
 */
public final class USSProgram {

    /** The maximum total number of nodes across all nesting levels. */
    public static final int MAX_NODES = 255;
    /**
     * The maximum nesting depth is enforced for all nodes. A root node is depth 1, and each leaf descendant is one
     * level deeper.
     */
    public static final int MAX_DEPTH = 8;
    /** The maximum length of a string literal in a program. */
    public static final int MAX_LITERAL_LENGTH = 255;

    private final List<USSNode> nodes;

    private USSProgram(List<USSNode> nodes) {
        this.nodes = nodes;
    }

    public static USSProgram empty() {
        return new USSProgram(Collections.<USSNode>emptyList());
    }

    /**
     * @param nodes the root nodes, or null for an empty program. Null entries are dropped
     */
    public static USSProgram of(List<USSNode> nodes) {
        if (nodes == null) {
            return empty();
        }
        List<USSNode> safe = new ArrayList<USSNode>(nodes.size());
        for (USSNode node : nodes) {
            if (node != null) {
                safe.add(node);
            }
        }
        return new USSProgram(Collections.unmodifiableList(safe));
    }

    public List<USSNode> nodes() {
        return nodes;
    }

    public int size() {
        return nodes.size();
    }

    public boolean isEmpty() {
        return nodes.isEmpty();
    }

    /** Returns the maximum depth of any root node, or 0 for an empty program. */
    public int depth() {
        int d = 0;
        for (USSNode node : nodes) {
            d = Math.max(d, node.depth());
        }
        return d;
    }

    /** Returns the total number of nodes across all nesting levels. */
    public int nodeCount() {
        int n = 0;
        for (USSNode node : nodes) {
            n += node.subtreeSize();
        }
        return n;
    }

    // region NBT

    /**
     * Returns the program as an NBT list of node compounds stored under the ship {@code vc_program} tag.
     */
    public NBTTagList writeToNBT() {
        NBTTagList list = new NBTTagList();
        for (USSNode node : nodes) {
            list.appendTag(node.writeToNBT());
        }
        return list;
    }

    /**
     * Returns the program read from an NBT list. The result is never null. The empty program is returned for a missing
     * or corrupt list, a non-compound entry, an unknown node type, or a program over the caps.
     *
     * @param list the tag list as written by {@link #writeToNBT()}, or null
     * @return the program
     */
    public static USSProgram readFromNBT(NBTTagList list) {
        if (list == null) {
            return empty();
        }
        int[] used = { 0 };
        List<USSNode> nodes = new ArrayList<USSNode>();
        for (int i = 0; i < list.tagCount(); i++) {
            Object tag = list.tagList.get(i); // An untyped get method is absent from the 1.7.10 NBTTagList
                                              // representation, so the raw element is read
            if (!(tag instanceof NBTTagCompound)) {
                return empty();
            }
            USSNode node = USSNode.readFromNBT((NBTTagCompound) tag, 1, used);
            if (node == null) {
                return empty();
            }
            nodes.add(node);
        }
        return new USSProgram(Collections.unmodifiableList(nodes));
    }

    // endregion

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof USSProgram)) return false;
        return nodes.equals(((USSProgram) o).nodes);
    }

    @Override
    public int hashCode() {
        return nodes.hashCode();
    }

    @Override
    public String toString() {
        return "USSProgram" + nodes;
    }
}
