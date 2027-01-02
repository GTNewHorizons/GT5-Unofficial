package tectech.voidcraft.uss;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.nbt.NBTTagCompound;

/**
 * The pure program editor is the immutable program edit validator.
 *
 * <p>
 * Each edit returns either the new program or a rejection with a human-readable reason. The input program is not
 * mutated. Validation covers node and depth caps, literal lengths, repeat counts, command parameter schemas, and
 * structural paths. The same rules are used by GUI actions, presets, and remote writes.
 *
 * <p>
 * A node path is an {@code int[]} of zero-based indices, starting at a root node and descending through bodies. A list
 * path has the owner of the list, with an empty path for the root list.
 *
 * <p>
 * The editor uses only NBT and JDK types and is testable in a bare JVM.
 */
public final class USSProgramEditor {

    /**
     * The outcome of one edit is either the accepted program or a rejection with a user-visible reason.
     */
    public static final class Result {

        private final USSProgram program;
        private final String error;

        private Result(USSProgram program, String error) {
            this.program = program;
            this.error = error;
        }

        static Result accept(USSProgram program) {
            return new Result(program, null);
        }

        static Result reject(String message) {
            return new Result(null, message);
        }

        /** The method returns true when the edit was accepted and the new program is available. */
        public boolean accepted() {
            return error == null;
        }

        /** The new program is returned for accepted edits, or null when rejected. */
        public USSProgram program() {
            return program;
        }

        /** The rejection reason is returned for rejected edits, or null when accepted. */
        public String error() {
            return error;
        }
    }

    private static final Set<String> KNOWN_TARGETS = Collections.unmodifiableSet(
        new HashSet<String>(
            Arrays.asList(
                USSProgramDefaults.TARGET_STAR,
                USSProgramDefaults.TARGET_PLANET,
                USSProgramDefaults.TARGET_NEAREST_PLANET,
                USSProgramDefaults.TARGET_RANDOM_PLANET,
                USSProgramDefaults.TARGET_RIPPLE,
                USSProgramDefaults.TARGET_RIPPLE_UNSCANNED,
                USSProgramDefaults.TARGET_SHIP,
                USSProgramDefaults.TARGET_HOME)));

    private static boolean isKnownTarget(String target) {
        return target != null && KNOWN_TARGETS.contains(target);
    }

    private USSProgramEditor() {}

    /**
     * A node is inserted into the list at {@code listPath} before {@code index}.
     *
     * @param program  the program, or null for rejection
     * @param listPath the list owner address, with an empty path for the root list
     * @param index    the insert position from 0 through the list size
     * @param node     the node to insert, or null for rejection
     * @return the new program, or a rejection for null inputs, an invalid index, a node without a body, or a cap breach
     */
    public static Result insert(USSProgram program, int[] listPath, int index, USSNode node) {
        return insert(program, listPath, index, node, null);
    }

    /**
     * A node is inserted into the list at {@code listPath} before {@code index} with a capability check.
     *
     * @param program  the program, or null for rejection
     * @param listPath the list owner address, with an empty path for the root list
     * @param index    the insert position from 0 through the list size
     * @param node     the node to insert, or null for rejection
     * @param caps     the craft capability set, or null to skip the capability check
     * @return the new program, or a rejection for a capability breach, null inputs, an invalid index, a node without a
     *         body, or a cap breach
     */
    public static Result insert(USSProgram program, int[] listPath, int index, USSNode node, USSCapabilities caps) {
        if (program == null) {
            return Result.reject("no program");
        }
        if (node == null) {
            return Result.reject("no node to insert");
        }
        if (caps != null && node.isCommand() && !caps.allowsCommand(node.cmdId())) {
            return Result.reject("this ship cannot " + USSCommand.label(node.cmdId()));
        }
        List<USSNode> list = resolveList(program, listPath);
        if (list == null) {
            if (listPath == null || listPath.length == 0) {
                return Result.reject("no program");
            }
            return (nodeAt(program, listPath) == null) ? Result.reject("node not found")
                : Result.reject("target has no body");
        }
        if (index < 0 || index > list.size()) {
            return Result.reject("insert position out of range");
        }
        List<USSNode> newList = new ArrayList<USSNode>(list);
        newList.add(index, node);
        USSProgram next = USSProgram.of(rebuildRoots(program, listPath, newList));
        return checkCaps(next);
    }

    /**
     * The node at {@code path} and the node subtree are removed.
     *
     * @param program the program
     * @param path    the node address, which is nonempty
     * @return the new program, or a rejection when the node is not found
     */
    public static Result remove(USSProgram program, int[] path) {
        if (program == null || path == null || path.length == 0) {
            return Result.reject("no node selected");
        }
        USSNode node = nodeAt(program, path);
        if (node == null) {
            return Result.reject("node not found");
        }
        int[] ownerPath = Arrays.copyOf(path, path.length - 1);
        List<USSNode> list = resolveList(program, ownerPath);
        if (list == null) {
            return Result.reject("target has no body");
        }
        int index = path[path.length - 1];
        if (index < 0 || index >= list.size()) {
            return Result.reject("node not found");
        }
        List<USSNode> newList = new ArrayList<USSNode>(list);
        newList.remove(index);
        return Result.accept(USSProgram.of(rebuildRoots(program, ownerPath, newList)));
    }

    /**
     * The node at {@code path} is moved one position up or down in the list.
     *
     * @param program the program
     * @param path    the node address, which is nonempty
     * @param up      true to swap with the previous node, or false to swap with the next node
     * @return the new program, or a rejection when the node is not found or is already first or last
     */
    public static Result move(USSProgram program, int[] path, boolean up) {
        if (program == null || path == null || path.length == 0) {
            return Result.reject("no node selected");
        }
        USSNode node = nodeAt(program, path);
        if (node == null) {
            return Result.reject("node not found");
        }
        int[] ownerPath = Arrays.copyOf(path, path.length - 1);
        List<USSNode> list = resolveList(program, ownerPath);
        if (list == null) {
            return Result.reject("target has no body");
        }
        int i = path[path.length - 1];
        int j = up ? i - 1 : i + 1;
        if (j < 0) {
            return Result.reject("already first in its list");
        }
        if (j >= list.size()) {
            return Result.reject("already last in its list");
        }
        List<USSNode> newList = new ArrayList<USSNode>(list);
        USSNode tmp = newList.get(i);
        newList.set(i, newList.get(j));
        newList.set(j, tmp);
        return Result.accept(USSProgram.of(rebuildRoots(program, ownerPath, newList)));
    }

    /**
     * The node at {@code path} is deep-copied and inserted immediately after the original.
     *
     * @param program the program
     * @param path    the node address, which is nonempty
     * @return the new program, or a rejection for a missing node or a node cap breach
     */
    public static Result copy(USSProgram program, int[] path) {
        return copy(program, path, null);
    }

    /**
     * The node at {@code path} is deep-copied and inserted immediately after the original with a capability check.
     *
     * @param program the program
     * @param path    the node address, which is nonempty
     * @param caps    the craft capability set, or null to skip the capability check
     * @return the new program, or a rejection for a capability breach, a missing node, or a node cap breach
     */
    public static Result copy(USSProgram program, int[] path, USSCapabilities caps) {
        if (program == null || path == null || path.length == 0) {
            return Result.reject("no node selected");
        }
        USSNode node = nodeAt(program, path);
        if (node == null) {
            return Result.reject("node not found");
        }
        if (caps != null && node.isCommand() && !caps.allowsCommand(node.cmdId())) {
            return Result.reject("this ship cannot " + USSCommand.label(node.cmdId()));
        }
        int[] ownerPath = Arrays.copyOf(path, path.length - 1);
        List<USSNode> list = resolveList(program, ownerPath);
        if (list == null) {
            return Result.reject("target has no body");
        }
        int i = path[path.length - 1];
        if (i < 0 || i >= list.size()) {
            return Result.reject("node not found");
        }
        List<USSNode> newList = new ArrayList<USSNode>(list);
        newList.add(i + 1, copyNode(node));
        return checkCaps(USSProgram.of(rebuildRoots(program, ownerPath, newList)));
    }

    /** A deep copy of one node is returned, with params copied defensively and immutable condition values shared. */
    private static USSNode copyNode(USSNode node) {
        switch (node.type()) {
            case IF:
                return USSNode.ifNode(node.condition(), copyBody(node));
            case WHILE:
                return USSNode.whileNode(node.condition(), copyBody(node));
            case REPEAT:
                return USSNode.repeat(node.count(), copyBody(node));
            case COMMAND:
            default:
                return USSNode.command(node.cmdId(), node.params());
        }
    }

    private static List<USSNode> copyBody(USSNode node) {
        List<USSNode> out = new ArrayList<USSNode>(
            node.body()
                .size());
        for (USSNode child : node.body()) {
            out.add(copyNode(child));
        }
        return out;
    }

    /**
     * One COMMAND parameter at {@code path} is set from raw text.
     *
     * <p>
     * The text is parsed into the NBT type expected by the command parameter.
     *
     * @param program  the program
     * @param path     the node address, which is a COMMAND node
     * @param key      the parameter key, which is one of the command known keys
     * @param rawValue the value as text, or null where the schema accepts empty
     * @return the new program, or a rejection for an unknown parameter, bad value, or non-command node
     */
    public static Result setParam(USSProgram program, int[] path, String key, String rawValue) {
        if (program == null || key == null || key.isEmpty()) {
            return Result.reject("no parameter selected");
        }
        USSNode node = nodeAt(program, path);
        if (node == null) {
            return Result.reject("node not found");
        }
        if (!node.isCommand()) {
            return Result.reject("only commands take parameters");
        }
        String schemaError = paramSchemaError(node.cmdId(), key);
        if (schemaError != null) {
            return Result.reject(schemaError);
        }
        String valueError = paramValueError(node.cmdId(), key, rawValue);
        if (valueError != null) {
            return Result.reject(valueError);
        }
        NBTTagCompound params = (NBTTagCompound) node.params()
            .copy();
        writeParam(params, node.cmdId(), key, rawValue);
        USSNode newNode = USSNode.command(node.cmdId(), params);
        return Result.accept(USSProgram.of(replaceAt(program, path, newNode)));
    }

    /**
     * A USS value reference is set for a WRITE value parameter at {@code path}.
     *
     * @param program the program
     * @param path    the node address, which is a COMMAND node
     * @param key     the parameter key, which must be the WRITE value key
     * @param value   the USS value reference
     * @return the new program, or a rejection for a non-command node, non-WRITE command, or non-value key
     */
    public static Result setParam(USSProgram program, int[] path, String key, USSValue value) {
        if (program == null || key == null || key.isEmpty()) {
            return Result.reject("no parameter selected");
        }
        if (value == null) {
            return Result.reject("no value selected");
        }
        USSNode node = nodeAt(program, path);
        if (node == null) {
            return Result.reject("node not found");
        }
        if (!node.isCommand()) {
            return Result.reject("only commands take parameters");
        }
        if (node.cmdId() != USSCommand.WRITE || !USSCommandWrite.PARAM_VALUE.equals(key)) {
            return Result.reject("only a WRITE value takes a USS reference");
        }
        NBTTagCompound params = (NBTTagCompound) node.params()
            .copy();
        params.removeTag(USSCommandWrite.PARAM_VALUE);
        params.setTag(USSCommandWrite.PARAM_VALUE, value.writeToNBT());
        USSNode newNode = USSNode.command(node.cmdId(), params);
        return Result.accept(USSProgram.of(replaceAt(program, path, newNode)));
    }

    /**
     * The iteration count of the REPEAT node at {@code path} is set.
     *
     * @param program the program
     * @param path    the node address, which is a REPEAT node
     * @param count   the iteration count from 0 through {@link USSNode#MAX_REPEAT_COUNT}
     * @return the new program, or a rejection for a non-REPEAT node or an out-of-range count
     */
    public static Result setCount(USSProgram program, int[] path, int count) {
        if (program == null) {
            return Result.reject("no program");
        }
        USSNode node = nodeAt(program, path);
        if (node == null) {
            return Result.reject("node not found");
        }
        if (node.type() != USSNodeType.REPEAT) {
            return Result.reject("not a REPEAT block");
        }
        if (count < 0 || count > USSNode.MAX_REPEAT_COUNT) {
            return Result.reject("repeat count must be 0.." + USSNode.MAX_REPEAT_COUNT);
        }
        USSNode newNode = USSNode.repeat(count, node.body());
        return Result.accept(USSProgram.of(replaceAt(program, path, newNode)));
    }

    /**
     * One side of the condition of the IF or WHILE node at {@code path} is set.
     *
     * @param program the program
     * @param path    the node address, which is an IF or WHILE node
     * @param left    true to replace the left side, or false to replace the right side
     * @param value   the new value, which is a literal, VAR slot, or STAT. Null becomes the empty literal.
     * @return the new program, or a rejection for a non-IF/WHILE node
     */
    public static Result setConditionSide(USSProgram program, int[] path, boolean left, USSValue value) {
        if (program == null) {
            return Result.reject("no program");
        }
        USSNode node = nodeAt(program, path);
        if (node == null) {
            return Result.reject("node not found");
        }
        if (node.type() != USSNodeType.IF && node.type() != USSNodeType.WHILE) {
            return Result.reject("not an IF/WHILE block");
        }
        USSCondition c = node.condition() == null ? USSCondition.of(null, null, null) : node.condition();
        USSCondition next = USSCondition.of(left ? value : c.left(), c.op(), left ? c.right() : value);
        USSNode newNode = (node.type() == USSNodeType.IF) ? USSNode.ifNode(next, node.body())
            : USSNode.whileNode(next, node.body());
        return Result.accept(USSProgram.of(replaceAt(program, path, newNode)));
    }

    /**
     * The operator of the condition of the IF or WHILE node at {@code path} is set.
     *
     * @param program the program
     * @param path    the node address, which is an IF or WHILE node
     * @param op      the condition operator
     * @return the new program, or a rejection for a non-IF/WHILE node or a null operator
     */
    public static Result setOp(USSProgram program, int[] path, USSConditionOp op) {
        if (program == null) {
            return Result.reject("no program");
        }
        if (op == null) {
            return Result.reject("no operator selected");
        }
        USSNode node = nodeAt(program, path);
        if (node == null) {
            return Result.reject("node not found");
        }
        if (node.type() != USSNodeType.IF && node.type() != USSNodeType.WHILE) {
            return Result.reject("not an IF/WHILE block");
        }
        USSCondition c = node.condition() == null ? USSCondition.of(null, null, null) : node.condition();
        USSCondition next = USSCondition.of(c.left(), op, c.right());
        USSNode newNode = (node.type() == USSNodeType.IF) ? USSNode.ifNode(next, node.body())
            : USSNode.whileNode(next, node.body());
        return Result.accept(USSProgram.of(replaceAt(program, path, newNode)));
    }

    /**
     * A whole replacement program is validated and accepted unchanged.
     *
     * <p>
     * Validation covers caps, command parameter schemas, and literal lengths. This is the gate for programs stored
     * outside the single-edit API.
     *
     * @param replacement the candidate program, or null for rejection
     * @return the accepted program, which is the same immutable instance, or a rejection with the first problem found
     */
    public static Result apply(USSProgram replacement) {
        return apply(replacement, null);
    }

    /**
     * A whole replacement program is validated with a capability check and accepted unchanged.
     *
     * @param replacement the candidate program, or null for rejection
     * @param caps        the craft capability set, or null to skip the capability check
     * @return the accepted program, which is the same immutable instance, or a rejection with the first problem found
     */
    public static Result apply(USSProgram replacement, USSCapabilities caps) {
        if (replacement == null) {
            return Result.reject("no program");
        }
        if (caps != null) {
            for (USSNode root : replacement.nodes()) {
                String error = forbiddenCommand(root, caps);
                if (error != null) {
                    return Result.reject(error);
                }
            }
        }
        if (replacement.nodeCount() > USSProgram.MAX_NODES) {
            return Result.reject("program exceeds the " + USSProgram.MAX_NODES + "-node cap");
        }
        if (replacement.depth() > USSProgram.MAX_DEPTH) {
            return Result.reject("program exceeds the " + USSProgram.MAX_DEPTH + "-level nesting cap");
        }
        for (USSNode root : replacement.nodes()) {
            String error = validateNode(root);
            if (error != null) {
                return Result.reject(error);
            }
        }
        return Result.accept(replacement);
    }

    /**
     * @param program the program, or null for null
     * @param path    the node address, or null or empty for null
     * @return the node, or null when the address does not exist
     */
    private static USSNode nodeAt(USSProgram program, int[] path) {
        if (program == null || path == null || path.length == 0) {
            return null;
        }
        if (path[0] < 0 || path[0] >= program.nodes()
            .size()) {
            return null;
        }
        USSNode node = program.nodes()
            .get(path[0]);
        for (int d = 1; d < path.length; d++) {
            int i = path[d];
            if (i < 0 || !node.hasBody()
                || i >= node.body()
                    .size()) {
                return null;
            }
            node = node.body()
                .get(i);
        }
        return node;
    }

    /**
     * The list at {@code listPath} is returned as a fresh mutable copy.
     *
     * @param program  the program
     * @param listPath the list owner address, with an empty path for the root list
     * @return the list, or null when the owner does not exist or is not a flow node
     */
    private static List<USSNode> resolveList(USSProgram program, int[] listPath) {
        if (program == null) {
            return null;
        }
        if (listPath == null || listPath.length == 0) {
            return new ArrayList<USSNode>(program.nodes());
        }
        USSNode owner = nodeAt(program, listPath);
        if (owner == null || !owner.hasBody()) {
            return null;
        }
        return new ArrayList<USSNode>(owner.body());
    }

    /** The root list is rebuilt with {@code newList} installed at {@code listPath}. */
    private static List<USSNode> rebuildRoots(USSProgram program, int[] listPath, List<USSNode> newList) {
        if (listPath == null || listPath.length == 0) {
            return newList;
        }
        List<USSNode> roots = new ArrayList<USSNode>(program.nodes());
        USSNode owner = roots.get(listPath[0]);
        USSNode newOwner = (listPath.length == 1) ? withBody(owner, newList)
            : replaceInBody(owner, subPath(listPath, 1), newList);
        roots.set(listPath[0], newOwner);
        return roots;
    }

    /** The node subtree is rebuilt with {@code newList} installed in the body of the child at {@code path[0]}. */
    private static USSNode replaceInBody(USSNode node, int[] path, List<USSNode> newList) {
        List<USSNode> body = new ArrayList<USSNode>(node.body());
        USSNode child = body.get(path[0]);
        USSNode newChild = (path.length == 1) ? withBody(child, newList)
            : replaceInBody(child, subPath(path, 1), newList);
        body.set(path[0], newChild);
        return withBody(node, body);
    }

    /** The root list is rebuilt with {@code replacement} installed at the node address {@code path}. */
    private static List<USSNode> replaceAt(USSProgram program, int[] path, USSNode replacement) {
        List<USSNode> roots = new ArrayList<USSNode>(program.nodes());
        USSNode owner = roots.get(path[0]);
        roots.set(path[0], (path.length == 1) ? replacement : replaceChildInBody(owner, subPath(path, 1), replacement));
        return roots;
    }

    private static USSNode replaceChildInBody(USSNode node, int[] path, USSNode replacement) {
        List<USSNode> body = new ArrayList<USSNode>(node.body());
        USSNode child = body.get(path[0]);
        USSNode newChild = (path.length == 1) ? replacement : replaceChildInBody(child, subPath(path, 1), replacement);
        body.set(path[0], newChild);
        return withBody(node, body);
    }

    private static int[] subPath(int[] path, int from) {
        return Arrays.copyOfRange(path, from, path.length);
    }

    /** A flow node is rebuilt with a new body. A command body is empty, so the node is returned unchanged. */
    private static USSNode withBody(USSNode node, List<USSNode> body) {
        switch (node.type()) {
            case IF:
                return USSNode.ifNode(node.condition(), body);
            case WHILE:
                return USSNode.whileNode(node.condition(), body);
            case REPEAT:
                return USSNode.repeat(node.count(), body);
            default:
                return node;
        }
    }

    /** The caps are checked for a program that grew by insertion. */
    private static Result checkCaps(USSProgram next) {
        if (next.nodeCount() > USSProgram.MAX_NODES) {
            return Result.reject("program exceeds the " + USSProgram.MAX_NODES + "-node cap");
        }
        if (next.depth() > USSProgram.MAX_DEPTH) {
            return Result.reject("program exceeds the " + USSProgram.MAX_DEPTH + "-level nesting cap");
        }
        return Result.accept(next);
    }

    /** @return null when {@code key} is a known parameter of the command, or the rejection reason */
    private static String paramSchemaError(int cmdId, String key) {
        switch (cmdId) {
            case USSCommand.MOVE:
                if (USSProgramDefaults.PARAM_TARGET.equals(key) || USSProgramDefaults.PARAM_INDEX.equals(key)) {
                    return null;
                }
                return "unknown MOVE parameter '" + key + "'";
            case USSCommand.WRITE:
                if (USSCommandWrite.PARAM_VALUE.equals(key) || USSCommandWrite.PARAM_SLOT.equals(key)) {
                    return null;
                }
                return "unknown WRITE parameter '" + key + "'";
            case USSCommand.READ:
                if (USSCommandRead.PARAM_FROM.equals(key) || USSCommandRead.PARAM_TO.equals(key)) {
                    return null;
                }
                return "unknown READ parameter '" + key + "'";
            case USSCommand.WAIT:
                if (USSCommandWait.PARAM_TICKS.equals(key)) {
                    return null;
                }
                return "unknown WAIT parameter '" + key + "'";
            case USSCommand.STABILIZE:
                if (USSCommandStabilize.PARAM_TICKS.equals(key)) {
                    return null;
                }
                return "unknown STABILIZE parameter '" + key + "'";
            case USSCommand.REPAIR:
                if (USSProgramDefaults.PARAM_TARGET.equals(key)) {
                    return null;
                }
                return "unknown REPAIR parameter '" + key + "'";
            case USSCommand.SEND:
            case USSCommand.TAKE:
                if (USSProgramDefaults.PARAM_AMOUNT.equals(key) || USSProgramDefaults.PARAM_FILTER.equals(key)
                    || USSProgramDefaults.PARAM_TARGET.equals(key)) {
                    return null;
                }
                return "unknown " + USSCommand.label(cmdId) + " parameter '" + key + "'";
            default:
                return "this command takes no parameters";
        }
    }

    /** @return null when the value is valid for the command and parameter, or the rejection reason */
    private static String paramValueError(int cmdId, String key, String raw) {
        if (cmdId == USSCommand.MOVE && USSProgramDefaults.PARAM_TARGET.equals(key)) {
            return isKnownTarget(raw) ? null : "unknown target '" + raw + "'";
        }
        if (cmdId == USSCommand.MOVE && USSProgramDefaults.PARAM_INDEX.equals(key)) {
            Long v = parseLong(raw);
            return (v != null && v >= 0L) ? null : "index must be a number ≥ 0";
        }
        if (cmdId == USSCommand.WRITE && USSCommandWrite.PARAM_VALUE.equals(key)) {
            String s = (raw == null) ? "" : raw;
            return s.length() <= USSProgram.MAX_LITERAL_LENGTH ? null
                : "value exceeds " + USSProgram.MAX_LITERAL_LENGTH + " characters";
        }
        if ((cmdId == USSCommand.WRITE && USSCommandWrite.PARAM_SLOT.equals(key)) || (cmdId == USSCommand.READ
            && (USSCommandRead.PARAM_FROM.equals(key) || USSCommandRead.PARAM_TO.equals(key)))) {
            Long v = parseLong(raw);
            return (v != null && v >= 0L && v <= USSVariableSpace.SLOT_COUNT - 1) ? null
                : "slot must be 0.." + (USSVariableSpace.SLOT_COUNT - 1);
        }
        if (cmdId == USSCommand.WAIT && USSCommandWait.PARAM_TICKS.equals(key)) {
            Long v = parseLong(raw);
            return (v != null && v >= 0L && v <= USSCommandWait.MAX_WAIT_TICKS) ? null
                : "ticks must be 0.." + USSCommandWait.MAX_WAIT_TICKS;
        }
        if (cmdId == USSCommand.STABILIZE && USSCommandStabilize.PARAM_TICKS.equals(key)) {
            Long v = parseLong(raw);
            return (v != null && v >= 0L && v <= USSCommandStabilize.MAX_STABILIZE_TICKS) ? null
                : "ticks must be 0.." + USSCommandStabilize.MAX_STABILIZE_TICKS;
        }
        if ((cmdId == USSCommand.SEND || cmdId == USSCommand.TAKE) && USSProgramDefaults.PARAM_AMOUNT.equals(key)) {
            Long v = parseLong(raw);
            return (v != null && v >= -1L) ? null : "amount must be a number ≥ -1 (-1 = ALL)";
        }
        if ((cmdId == USSCommand.SEND || cmdId == USSCommand.TAKE) && USSProgramDefaults.PARAM_FILTER.equals(key)) {
            String s = (raw == null) ? "" : raw.trim();
            return s.length() <= 32 ? null : "too long (max 32 characters)";
        }
        if ((cmdId == USSCommand.SEND || cmdId == USSCommand.TAKE || cmdId == USSCommand.REPAIR)
            && USSProgramDefaults.PARAM_TARGET.equals(key)) {
            String s = (raw == null) ? "" : raw.trim();
            return s.length() <= 32 ? null : "too long (max 32 characters)";
        }
        return "bad parameter value";
    }

    /** The parameter is written with the NBT type expected by the executor. */
    private static void writeParam(NBTTagCompound params, int cmdId, String key, String raw) {
        if (cmdId == USSCommand.MOVE && USSProgramDefaults.PARAM_TARGET.equals(key)) {
            params.setString(USSProgramDefaults.PARAM_TARGET, raw.trim());
        } else if (cmdId == USSCommand.MOVE && USSProgramDefaults.PARAM_INDEX.equals(key)) {
            params.setInteger(USSProgramDefaults.PARAM_INDEX, parseLong(raw).intValue());
        } else if (cmdId == USSCommand.WRITE && USSCommandWrite.PARAM_VALUE.equals(key)) {
            params.setString(USSCommandWrite.PARAM_VALUE, raw == null ? "" : raw);
        } else if (cmdId == USSCommand.WRITE && USSCommandWrite.PARAM_SLOT.equals(key)) {
            params.setInteger(USSCommandWrite.PARAM_SLOT, parseLong(raw).intValue());
        } else if (cmdId == USSCommand.READ && USSCommandRead.PARAM_FROM.equals(key)) {
            params.setInteger(USSCommandRead.PARAM_FROM, parseLong(raw).intValue());
        } else if (cmdId == USSCommand.READ && USSCommandRead.PARAM_TO.equals(key)) {
            params.setInteger(USSCommandRead.PARAM_TO, parseLong(raw).intValue());
        } else if (cmdId == USSCommand.WAIT && USSCommandWait.PARAM_TICKS.equals(key)) {
            params.setLong(USSCommandWait.PARAM_TICKS, parseLong(raw).longValue());
        } else if (cmdId == USSCommand.STABILIZE && USSCommandStabilize.PARAM_TICKS.equals(key)) {
            params.setLong(USSCommandStabilize.PARAM_TICKS, parseLong(raw).longValue());
        } else
            if ((cmdId == USSCommand.SEND || cmdId == USSCommand.TAKE) && USSProgramDefaults.PARAM_AMOUNT.equals(key)) {
                params.setLong(USSProgramDefaults.PARAM_AMOUNT, parseLong(raw).longValue());
            } else if ((cmdId == USSCommand.SEND || cmdId == USSCommand.TAKE)
                && USSProgramDefaults.PARAM_FILTER.equals(key)) {
                    params.setString(USSProgramDefaults.PARAM_FILTER, raw == null ? "" : raw.trim());
                } else if ((cmdId == USSCommand.SEND || cmdId == USSCommand.TAKE || cmdId == USSCommand.REPAIR)
                    && USSProgramDefaults.PARAM_TARGET.equals(key)) {
                        params.setString(USSProgramDefaults.PARAM_TARGET, raw == null ? "" : raw.trim());
                    }
    }

    private static Long parseLong(String s) {
        if (s == null) {
            return null;
        }
        try {
            return Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * The first command node the craft cannot run is returned as a rejection message.
     *
     * @return the rejection message, or null when every command node is allowed
     */
    private static String forbiddenCommand(USSNode node, USSCapabilities caps) {
        if (node == null) {
            return null;
        }
        if (node.isCommand() && !caps.allowsCommand(node.cmdId())) {
            return "this ship cannot " + USSCommand.label(node.cmdId());
        }
        for (USSNode child : node.body()) {
            String error = forbiddenCommand(child, caps);
            if (error != null) {
                return error;
            }
        }
        return null;
    }

    /**
     * One node command parameters are validated, and flow-node bodies are validated recursively.
     *
     * @return null when the node is valid, or the first problem found
     */
    private static String validateNode(USSNode node) {
        if (node == null) {
            return "corrupt node";
        }
        if (node.isCommand()) {
            NBTTagCompound p = node.params();
            switch (node.cmdId()) {
                case USSCommand.MOVE: {
                    String target = p.getString(USSProgramDefaults.PARAM_TARGET);
                    if (target.isEmpty()) {
                        return "a MOVE has no target";
                    }
                    if (!isKnownTarget(target)) {
                        return "a MOVE has an unknown target '" + target + "'";
                    }
                    if (p.hasKey(USSProgramDefaults.PARAM_INDEX) && p.getInteger(USSProgramDefaults.PARAM_INDEX) < 0) {
                        return "a MOVE index must be ≥ 0";
                    }
                    return null;
                }
                case USSCommand.WRITE: {
                    if (p.hasKey(USSCommandWrite.PARAM_SLOT) && (p.getInteger(USSCommandWrite.PARAM_SLOT) < 0
                        || p.getInteger(USSCommandWrite.PARAM_SLOT) > USSVariableSpace.SLOT_COUNT - 1)) {
                        return "a WRITE slot must be 0.." + (USSVariableSpace.SLOT_COUNT - 1);
                    }
                    if (p.getString(USSCommandWrite.PARAM_VALUE)
                        .length() > USSProgram.MAX_LITERAL_LENGTH) {
                        return "a WRITE value exceeds " + USSProgram.MAX_LITERAL_LENGTH + " characters";
                    }
                    return null;
                }
                case USSCommand.READ: {
                    if (p.hasKey(USSCommandRead.PARAM_FROM) && (p.getInteger(USSCommandRead.PARAM_FROM) < 0
                        || p.getInteger(USSCommandRead.PARAM_FROM) > USSVariableSpace.SLOT_COUNT - 1)) {
                        return "a READ from-slot must be 0.." + (USSVariableSpace.SLOT_COUNT - 1);
                    }
                    if (p.hasKey(USSCommandRead.PARAM_TO) && (p.getInteger(USSCommandRead.PARAM_TO) < 0
                        || p.getInteger(USSCommandRead.PARAM_TO) > USSVariableSpace.SLOT_COUNT - 1)) {
                        return "a READ to-slot must be 0.." + (USSVariableSpace.SLOT_COUNT - 1);
                    }
                    return null;
                }
                case USSCommand.WAIT:
                    if (p.hasKey(USSCommandWait.PARAM_TICKS) && p.getLong(USSCommandWait.PARAM_TICKS) < 0L) {
                        return "a WAIT ticks value must be ≥ 0";
                    }
                    return null;
                case USSCommand.STABILIZE:
                    if (p.hasKey(USSCommandStabilize.PARAM_TICKS) && p.getLong(USSCommandStabilize.PARAM_TICKS) < 0L) {
                        return "a STABILIZE ticks value must be ≥ 0";
                    }
                    return null;
                case USSCommand.REPAIR: {
                    String target = p.getString(USSProgramDefaults.PARAM_TARGET);
                    return target.length() <= 32 ? null : "a REPAIR target is too long (max 32 characters)";
                }
                case USSCommand.SEND:
                case USSCommand.TAKE: {
                    if (p.hasKey(USSProgramDefaults.PARAM_AMOUNT, 3)
                        && p.getInteger(USSProgramDefaults.PARAM_AMOUNT) < -1) {
                        return "a " + USSCommand.label(node.cmdId()) + " amount must be ≥ -1 (-1 = ALL)";
                    }
                    if (p.hasKey(USSProgramDefaults.PARAM_AMOUNT, 4)
                        && p.getLong(USSProgramDefaults.PARAM_AMOUNT) < -1L) {
                        return "a " + USSCommand.label(node.cmdId()) + " amount must be ≥ -1 (-1 = ALL)";
                    }
                    return null;
                }
                default:
                    return null;
            }
        }
        for (USSNode child : node.body()) {
            String error = validateNode(child);
            if (error != null) {
                return error;
            }
        }
        return null;
    }

}
