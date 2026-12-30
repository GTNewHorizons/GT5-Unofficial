package tectech.voidcraft;

import org.apache.logging.log4j.Logger;

/**
 * Runtime diagnostics for Voidcraft ship legs, missions, launches, and star lifecycle are logged at INFO when the
 * {@code debug_logging} config option is enabled. A normal game log remains quiet. Warnings and errors are logged
 * directly.
 */
public final class VoidcraftLog {

    private VoidcraftLog() {}

    /**
     * INFO logging is used when debug logging is enabled. Other cases are a no-op, and argument formatting is skipped.
     */
    public static void info(Logger logger, String message, Object... args) {
        if (VoidcraftConfig.debugLogging && logger != null) {
            logger.info(message, args);
        }
    }
}
