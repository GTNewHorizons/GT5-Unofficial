package tectech.voidcraft.uss;

import java.util.HashMap;
import java.util.Map;

/**
 * Maps command ids to handler instances.
 *
 * <p>
 * Built-in commands register statically. Additional commands can register through {@link #register}. Handlers are
 * stateless singletons because per-ship state belongs to the executor cursor.
 */
public final class USSCommandRegistry {

    private static final Map<Integer, USSCommandHandler> HANDLERS = new HashMap<Integer, USSCommandHandler>();

    static {
        register(new USSCommandMove());
        register(new USSCommandMine());
        register(new USSCommandWrite());
        register(new USSCommandRead());
        register(new USSCommandWait());
        register(new USSCommandStop());
        register(new USSCommandConstruct());
        register(new USSCommandRepair());
        register(new USSCommandScan());
        register(new USSCommandSiphon());
        register(new USSCommandSend());
        register(new USSCommandTake());
        register(new USSCommandStabilize());
    }

    private USSCommandRegistry() {}

    /** Registers or replaces the handler for a command id. */
    public static synchronized void register(USSCommandHandler handler) {
        if (handler != null) {
            HANDLERS.put(handler.commandId(), handler);
        }
    }

    /**
     * Returns the handler for a command id, or null for an unregistered id.
     *
     * @param id the command id
     */
    public static synchronized USSCommandHandler handler(int id) {
        return HANDLERS.get(id);
    }

    public static synchronized boolean has(int id) {
        return HANDLERS.containsKey(id);
    }
}
