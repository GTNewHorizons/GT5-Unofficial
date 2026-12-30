package tectech.voidcraft.uss;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/**
 * A {@link USSProgram} is run over the ship lifetime by a per-ship program executor.
 *
 * <p>
 * One node step occurs per second through {@link #STEP_TICKS}. Long-running commands run in real time, and their
 * handlers are polled every tick. A {@code WHILE(true){…}} body is bounded by the node-step interval, so a busy loop
 * has a bounded tick cost.
 *
 * <p>
 * A failed instruction is logged, and the next node is processed. Completion is represented by {@link State#COMPLETED}
 * for STOP, an empty program, or a corrupt-cursor fail-safe. Completion is limited to those cases.
 *
 * <p>
 * The root scope is restarted from the first node when the root scope exhausts. An IF, WHILE, or REPEAT body is run as
 * a new scope, and exactly one node transition occurs per step. The cursor state includes the scope stack, active
 * instruction, and step timer. These fields serialize to NBT under {@code vc_exec} for save and reload.
 */
public final class USSProgramExecutor {

    /** The node-step interval is one second. */
    public static final int STEP_TICKS = 20;

    /** The executor state is stored for cursor serialization. */
    public enum State {

        /** The program is running with instructions pending or in flight. */
        RUNNING(0),
        /** Program completion follows STOP or an empty program. The ship or base remains in place. */
        COMPLETED(1);

        private final int id;

        State(int id) {
            this.id = id;
        }

        public int getId() {
            return id;
        }

        public static State byId(int id) {
            for (State state : values()) {
                if (state.id == id) return state;
            }
            return null;
        }
    }

    /** Cursor scope kinds are the root and IF, WHILE, and REPEAT bodies. */
    private enum ScopeKind {

        ROOT(0),
        IF(1),
        WHILE(2),
        REPEAT(3);

        private final int id;

        ScopeKind(int id) {
            this.id = id;
        }

        public int getId() {
            return id;
        }

        public static ScopeKind byId(int id) {
            for (ScopeKind kind : values()) {
                if (kind.id == id) return kind;
            }
            return null;
        }
    }

    /** A cursor scope has a node list, an index, and a REPEAT counter. */
    private static final class Scope {

        private final ScopeKind kind;
        private final List<USSNode> nodes;
        private int index;
        private int counter;

        private Scope(ScopeKind kind, List<USSNode> nodes, int index, int counter) {
            this.kind = kind;
            this.nodes = nodes;
            this.index = index;
            this.counter = counter;
        }

        private NBTTagCompound writeToNBT() {
            NBTTagCompound nbt = new NBTTagCompound();
            nbt.setInteger(TAG_KIND, kind.getId());
            nbt.setInteger(TAG_INDEX, index);
            nbt.setInteger(TAG_COUNTER, counter);
            NBTTagList body = new NBTTagList();
            for (USSNode node : nodes) {
                body.appendTag(node.writeToNBT());
            }
            nbt.setTag(TAG_BODY, body);
            return nbt;
        }
    }

    /** The active instruction and private handler state are stored for in-flight commands. */
    private static final class Active {

        private final int cmdId;
        private final USSNode node;
        private final NBTTagCompound state;

        private Active(int cmdId, USSNode node, NBTTagCompound state) {
            this.cmdId = cmdId;
            this.node = node;
            this.state = state;
        }

        private NBTTagCompound writeToNBT() {
            NBTTagCompound nbt = new NBTTagCompound();
            nbt.setInteger(TAG_CMD, cmdId);
            nbt.setTag(TAG_NODE, node.writeToNBT());
            nbt.setTag(TAG_STATE, state);
            return nbt;
        }

        private static Active readFromNBT(NBTTagCompound nbt) {
            Integer cmdId = nbt.hasKey(TAG_CMD) ? nbt.getInteger(TAG_CMD) : null;
            USSNode node = USSNode.readFromNBT(nbt.getCompoundTag(TAG_NODE), 1, new int[] { 0 });
            if (cmdId == null || node == null) {
                return null;
            }
            NBTTagCompound state = nbt.getCompoundTag(TAG_STATE);
            return new Active(cmdId, node, state);
        }
    }

    private State state = State.COMPLETED;
    private final Deque<Scope> scopes = new ArrayDeque<Scope>();
    private Active active;
    private int timer = STEP_TICKS;

    private USSProgramExecutor() {}

    /**
     * A fresh cursor is started at the first node. An empty or null program produces a COMPLETED executor immediately.
     *
     * @param program the program, with null accepted
     * @return a RUNNING executor, or COMPLETED when the program is empty
     */
    public static USSProgramExecutor start(USSProgram program) {
        USSProgramExecutor executor = new USSProgramExecutor();
        if (program != null && !program.isEmpty()) {
            executor.state = State.RUNNING;
            executor.scopes.addLast(new Scope(ScopeKind.ROOT, program.nodes(), 0, 0));
        } else {
            executor.state = State.COMPLETED;
        }
        executor.timer = STEP_TICKS;
        return executor;
    }

    /**
     * One tick is processed while the ship exists. The cost is a countdown decrement and, for an in-flight instruction,
     * one handler poll.
     *
     * @param ctx the execution context, with null producing a no-op
     */
    public void tick(USSExecutionContext ctx) {
        if (ctx == null || state != State.RUNNING) {
            return;
        }
        if (active != null) {
            USSCommandHandler handler = USSCommandRegistry.handler(active.cmdId);
            if (handler == null) {
                ctx.log("executor: unknown command " + active.cmdId + " in flight — skipping");
                active = null;
                advanceTop();
                timer = STEP_TICKS;
                return;
            }
            USSCommandStatus status = handler.tick(ctx, active.node, active.state);
            if (status == USSCommandStatus.RUNNING) {
                return; // the instruction remains in flight, and the next tick polls again
            }
            if (status == USSCommandStatus.FAILED) {
                ctx.log("executor: command " + active.cmdId + " failed — skipping");
            }
            active = null;
            if (status == USSCommandStatus.STOP) {
                state = State.COMPLETED;
                return;
            }
            advanceTop();
            timer = STEP_TICKS; // restart the rhythm on the next node step
            return;
        }
        timer--;
        if (timer > 0) {
            return;
        }
        timer = STEP_TICKS;
        step(ctx);
    }

    /** One node transition is processed on the node-step boundary. */
    private void step(USSExecutionContext ctx) {
        if (scopes.isEmpty()) {
            state = State.COMPLETED;
            return;
        }
        Scope top = scopes.peekLast();
        if (top.index >= top.nodes.size()) {
            handleExhausted(top, ctx);
            return;
        }
        processNode(top, top.nodes.get(top.index), ctx);
    }

    /** An exhausted scope is popped, and the owning IF, WHILE, or REPEAT node is resolved. */
    private void handleExhausted(Scope top, USSExecutionContext ctx) {
        scopes.removeLast();
        if (scopes.isEmpty()) {
            if (top.nodes.isEmpty()) {
                state = State.COMPLETED; // an empty root scope completes
            } else {
                scopes.addLast(new Scope(ScopeKind.ROOT, top.nodes, 0, 0)); // invisible while: the program starts over
            }
            return;
        }
        Scope parent = scopes.peekLast();
        USSNode owner = parent.nodes.get(parent.index);
        switch (owner.type()) {
            case IF:
                advanceParent(parent); // the body is complete, and processing continues after the IF
                break;
            case WHILE:
                if (evaluate(owner, ctx)) {
                    top.index = 0;
                    scopes.addLast(top); // another iteration is started
                }
                // a false condition leaves the parent at the WHILE for re-evaluation on the next step
                break;
            case REPEAT:
                if (top.counter < owner.count()) {
                    top.counter++;
                    top.index = 0;
                    scopes.addLast(top); // the next iteration is started
                } else {
                    advanceParent(parent); // the count is exhausted, and processing continues after the REPEAT
                }
                break;
            default:
                advanceParent(parent); // a defensive fallback for a body that belongs to IF, WHILE, or REPEAT
                break;
        }
    }

    /** Exactly one node transition is processed for each node. */
    private void processNode(Scope scope, USSNode node, USSExecutionContext ctx) {
        switch (node.type()) {
            case COMMAND:
                command(scope, node, ctx);
                return;
            case IF:
                if (evaluate(node, ctx)) {
                    pushBody(scope, node);
                } else {
                    advanceParent(scope);
                }
                return;
            case WHILE:
                if (evaluate(node, ctx)) {
                    pushBody(scope, node);
                    // an empty body exhausts on the next step, and re-evaluation occurs after the node-step interval
                } else {
                    advanceParent(scope);
                }
                return;
            case REPEAT:
                if (node.count() == 0) {
                    advanceParent(scope); // a zero count skips the body under the Phase A contract
                } else {
                    pushBodyCounter(scope, node, 1); // the counter starts at 1, and the first iteration begins
                }
                return;
            default:
                advanceParent(scope); // defensive
                return;
        }
    }

    private void command(Scope scope, USSNode node, USSExecutionContext ctx) {
        USSCommandHandler handler = USSCommandRegistry.handler(node.cmdId());
        if (handler == null) {
            ctx.log("executor: unknown command " + node.cmdId() + " — skipping");
            advanceParent(scope);
            return;
        }
        NBTTagCompound handlerState = new NBTTagCompound();
        USSCommandStatus status = handler.begin(ctx, node, handlerState);
        if (status == USSCommandStatus.RUNNING) {
            active = new Active(node.cmdId(), node, handlerState);
            return; // the instruction is in flight, and tick polls from here on
        }
        if (status == USSCommandStatus.FAILED) {
            ctx.log("executor: command " + node.cmdId() + " failed — skipping");
        }
        if (status == USSCommandStatus.STOP) {
            state = State.COMPLETED; // STOP completes a non-empty program
            return;
        }
        advanceParent(scope); // processing continues with the next node
    }

    private void pushBody(Scope scope, USSNode owner) {
        scopes.addLast(new Scope(kindOf(owner), owner.body(), 0, 0));
        // the parent remains at the owner, and handleExhausted resolves the owner when the body finishes
    }

    private void pushBodyCounter(Scope scope, USSNode owner, int counter) {
        scopes.addLast(new Scope(ScopeKind.REPEAT, owner.body(), 0, counter));
    }

    private static ScopeKind kindOf(USSNode owner) {
        switch (owner.type()) {
            case IF:
                return ScopeKind.IF;
            case WHILE:
                return ScopeKind.WHILE;
            case REPEAT:
                return ScopeKind.REPEAT;
            default:
                return ScopeKind.ROOT;
        }
    }

    /** The top scope is advanced past the current node, with a root-exhaustion check for completion. */
    private void advanceParent(Scope scope) {
        scope.index++;
        checkRootDone(scope);
    }

    private void advanceTop() {
        Scope top = scopes.peekLast();
        top.index++;
        checkRootDone(top);
    }

    /**
     * The invisible-while check restarts the program at the first node when the ROOT scope exhausts. A lone command is
     * repeated indefinitely. Completion follows STOP or an empty program.
     */
    private void checkRootDone(Scope scope) {
        if (scopes.size() == 1 && scope == scopes.peekLast() && scope.index >= scope.nodes.size()) {
            if (scope.nodes.isEmpty()) {
                scopes.clear();
                state = State.COMPLETED; // an empty root scope completes
            } else {
                scope.index = 0; // restart the program
            }
        }
    }

    /**
     * @return the condition verdict, with both sides resolved through the context and a missing side read as {@code ""}
     */
    private boolean evaluate(USSNode node, USSExecutionContext ctx) {
        USSCondition condition = node.condition();
        if (condition == null) {
            return false; // a corrupt node is treated as not taken, and the body is skipped
        }
        String left = resolveValue(condition.left(), ctx);
        String right = resolveValue(condition.right(), ctx);
        return condition.evaluate(left, right);
    }

    private String resolveValue(USSValue value, USSExecutionContext ctx) {
        String resolved = ctx.resolve(value);
        return resolved == null ? "" : resolved;
    }

    public State state() {
        return state;
    }

    public boolean isCompleted() {
        return state == State.COMPLETED;
    }

    /** Whether an instruction is in flight is returned for MOVE, WORK, or WAIT. */
    public boolean isActive() {
        return active != null;
    }

    /**
     * The cursor is serialized with scopes, active instruction, and step timer. The program is stored separately by the
     * game pilot. A body is included in each scope, so {@link #readFromNBT} can restore the cursor without the program.
     */
    public NBTTagCompound writeToNBT() {
        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setInteger(TAG_STATUS, state.getId());
        nbt.setInteger(TAG_TIMER, timer);
        NBTTagList scopeList = new NBTTagList();
        for (Scope scope : scopes) {
            scopeList.appendTag(scope.writeToNBT());
        }
        nbt.setTag(TAG_SCOPES, scopeList);
        if (active != null) {
            nbt.setTag(TAG_ACTIVE, active.writeToNBT());
        }
        return nbt;
    }

    /**
     * A cursor is restored from NBT during save and reload. Corrupt input is fail-safe and produces a COMPLETED
     * executor with a stationary ship.
     *
     * @param nbt the cursor NBT, with null producing a COMPLETED executor
     * @return the restored executor
     */
    public static USSProgramExecutor readFromNBT(NBTTagCompound nbt) {
        USSProgramExecutor executor = new USSProgramExecutor();
        if (nbt == null) {
            executor.state = State.COMPLETED;
            return executor;
        }
        State state = State.byId(nbt.hasKey(TAG_STATUS) ? nbt.getInteger(TAG_STATUS) : 1);
        if (state == null) {
            state = State.COMPLETED;
        }
        executor.timer = Math
            .max(1, Math.min(STEP_TICKS, nbt.hasKey(TAG_TIMER) ? nbt.getInteger(TAG_TIMER) : STEP_TICKS));

        NBTTagList scopeList = null;
        Object raw = nbt.getTag(TAG_SCOPES);
        if (raw instanceof NBTTagList) {
            scopeList = (NBTTagList) raw;
        }
        if (scopeList == null && state == State.RUNNING) {
            // a RUNNING state with an empty scope list completes
            state = State.COMPLETED;
        }
        if (state == State.RUNNING && scopeList != null) {
            List<Scope> scopes = new ArrayList<Scope>();
            for (int i = 0; i < scopeList.tagCount(); i++) {
                Object tag = scopeList.tagList.get(i);
                if (!(tag instanceof NBTTagCompound)) {
                    state = State.COMPLETED; // a corrupt cursor produces a COMPLETED state
                    scopes = null;
                    break;
                }
                NBTTagCompound scopeNbt = (NBTTagCompound) tag;
                ScopeKind kind = ScopeKind.byId(scopeNbt.hasKey(TAG_KIND) ? scopeNbt.getInteger(TAG_KIND) : 0);
                if (kind == null) {
                    state = State.COMPLETED;
                    scopes = null;
                    break;
                }
                List<USSNode> body = new ArrayList<USSNode>();
                Object bodyRaw = scopeNbt.getTag(TAG_BODY);
                if (bodyRaw instanceof NBTTagList) {
                    NBTTagList bodyList = (NBTTagList) bodyRaw;
                    int[] budget = new int[] { 0 };
                    for (int j = 0; j < bodyList.tagCount(); j++) {
                        Object bodyTag = bodyList.tagList.get(j);
                        if (!(bodyTag instanceof NBTTagCompound)) {
                            state = State.COMPLETED; // a corrupt cursor produces a COMPLETED state
                            scopes = null;
                            break;
                        }
                        if (budget[0] >= USSProgram.MAX_NODES) {
                            state = State.COMPLETED; // a corrupt cursor produces a COMPLETED state
                            scopes = null;
                            break;
                        }
                        USSNode node = USSNode.readFromNBT((NBTTagCompound) bodyTag, 1, budget);
                        if (node == null) {
                            state = State.COMPLETED; // a corrupt cursor produces a COMPLETED state
                            scopes = null;
                            break;
                        }
                        body.add(node);
                    }
                    if (scopes == null) {
                        break;
                    }
                }
                int index = scopeNbt.hasKey(TAG_INDEX) ? scopeNbt.getInteger(TAG_INDEX) : 0;
                if (index < 0) {
                    index = 0;
                }
                if (index > body.size()) {
                    index = body.size();
                }
                int counter = Math.max(0, scopeNbt.hasKey(TAG_COUNTER) ? scopeNbt.getInteger(TAG_COUNTER) : 0);
                scopes.add(new Scope(kind, body, index, counter));
            }
            if (scopes != null) {
                executor.scopes.addAll(scopes);
            }
        }
        if (state == State.RUNNING && executor.scopes.isEmpty()) {
            state = State.COMPLETED; // an empty cursor completes
        }
        if (state == State.RUNNING && nbt.hasKey(TAG_ACTIVE)) {
            Object activeRaw = nbt.getTag(TAG_ACTIVE);
            if (activeRaw instanceof NBTTagCompound) {
                executor.active = Active.readFromNBT((NBTTagCompound) activeRaw);
                if (executor.active == null) {
                    state = State.COMPLETED; // a corrupt cursor produces a COMPLETED state
                }
            } else {
                state = State.COMPLETED;
            }
        }
        executor.state = state;
        return executor;
    }

    // NBT keys
    private static final String TAG_STATUS = "st";
    private static final String TAG_TIMER = "timer";
    private static final String TAG_SCOPES = "sc";
    private static final String TAG_ACTIVE = "act";
    private static final String TAG_KIND = "k";
    private static final String TAG_INDEX = "i";
    private static final String TAG_COUNTER = "c";
    private static final String TAG_BODY = "b";
    private static final String TAG_CMD = "c";
    private static final String TAG_NODE = "n";
    private static final String TAG_STATE = "s";
}
