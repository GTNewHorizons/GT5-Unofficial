package tectech.voidcraft;

import org.apache.logging.log4j.Logger;

/**
 * Voidcraft's runtime diagnostics (ship legs, missions, launches, star lifecycle): logged at INFO only when the
 * {@code debug_logging} config option is on, so a normal game log stays quiet. Warnings and errors are logged
 * directly, always.
 */
public final class VoidcraftLog {

    private VoidcraftLog() {}

    /** Log at INFO when debug logging is enabled (a no-op otherwise; the arguments are not formatted). */
    public static void info(Logger logger, String message, Object... args) {
        if (VoidcraftConfig.debugLogging && logger != null) {
            logger.info(message, args);
        }
    }
}
