package tectech.voidcraft.uss;

/** A Voidcraft program uses command and loop nodes. */
public enum USSNodeType {

    COMMAND(0),
    IF(1),
    WHILE(2),
    REPEAT(3);

    private final int id;

    USSNodeType(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public static USSNodeType byId(int id) {
        for (USSNodeType type : values()) {
            if (type.id == id) return type;
        }
        return null;
    }
}
