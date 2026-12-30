package tectech.voidcraft.uss;

/**
 * Condition operators for a Voidcraft program.
 *
 * <p>
 * EQ and NEQ compare strings exactly and case-sensitively. LT and GT compare trimmed numeric values parsed as doubles.
 * If either side cannot be parsed as a number, the condition is false. See
 * {@link USSCondition#evaluate(String, String)}.
 */
public enum USSConditionOp {

    /** EQ compares strings exactly and case-sensitively. */
    EQ(0),
    /** NEQ compares strings for inequality. */
    NEQ(1),
    /** LT compares numeric values and returns false when a side cannot be parsed. */
    LT(2),
    /** GT compares numeric values and returns false when a side cannot be parsed. */
    GT(3);

    private final int id;

    USSConditionOp(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public static USSConditionOp byId(int id) {
        for (USSConditionOp op : values()) {
            if (op.id == id) return op;
        }
        return null;
    }
}
