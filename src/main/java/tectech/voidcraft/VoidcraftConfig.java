package tectech.voidcraft;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

import cpw.mods.fml.relauncher.FMLInjectionData;
import tectech.TecTech;

/**
 * Voidcraft rework configuration.
 *
 * <p>
 * {@code config/voidcraft.cfg}:
 * <ul>
 * <li>{@code enabled} — master switch. When false the whole voidcraft module (components, covers, assembler,
 * Unstable Solar System, controller item) is unregistered. Default true.</li>
 * <li>{@code Assembler visuals/preview_enabled} — whether the assemblers draw the rotating preview hologram
 * of the build in their scan volume. Default true.</li>
 * <li>{@code Assembler visuals/preview_distance} — blocks behind the machine's back face where the preview
 * hologram floats. Default 1.5.</li>
 * <li>{@code Assembler visuals/preview_height} — blocks above the machine's top where the preview hologram
 * floats. Default 1.5.</li>
 * </ul>
 *
 * @see docs/Voidcraft_Implementation_Plan.md
 */
public final class VoidcraftConfig {

    /** Master switch: when false the whole voidcraft module is unregistered. */
    public static boolean enabled = true;

    /** Whether the assemblers draw the rotating preview hologram of the build in their scan volume. */
    public static boolean assemblerPreviewEnabled = true;

    /**
     * Whether the Unstable Solar System stars render with the shader pipeline (procedural surface, corona, shock
     * front) instead of the legacy textured layers. Client-side only.
     */
    public static boolean shadedStars = true;

    /**
     * Whether the runtime diagnostics (ship legs, missions, launches, star lifecycle) are written to the game log —
     * see {@link VoidcraftLog}. Off by default.
     */
    public static boolean debugLogging = false;

    private static boolean initialized = false;

    private VoidcraftConfig() {
        throw new AssertionError("Configuration holder");
    }

    /**
     * Load {@code config/voidcraft.cfg} exactly once. Called at the very start of the voidcraft preLoad.
     */
    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        // Game dir via injection data (same pattern as goodgenerator.GGConfigLoader — works pre-init, no event needed).
        File gameDir = (File) FMLInjectionData.data()[6];
        Configuration config = new Configuration(new File(new File(gameDir, "config"), "voidcraft.cfg"));
        config.load();
        enabled = config
            .get(
                Configuration.CATEGORY_GENERAL,
                "enabled",
                true,
                "Master switch for the Voidcraft rework (components, covers, assembler, Unstable Solar System). "
                    + "Set to false to unregister the whole module.")
            .getBoolean();
        assemblerPreviewEnabled = config
            .get(
                "Assembler visuals",
                "preview_enabled",
                true,
                "Whether the assemblers draw the rotating preview hologram of the build in their scan volume.")
            .getBoolean();
        shadedStars = config
            .get(
                "Star visuals",
                "shaded_stars",
                true,
                "Render the Unstable Solar System stars with the shader pipeline (corona glow, supernova shock "
                    + "front, procedural surface for halo stars and the supernova show). Set to false for the "
                    + "legacy look everywhere.")
            .getBoolean();
        debugLogging = config
            .get(
                Configuration.CATEGORY_GENERAL,
                "debug_logging",
                false,
                "Write the Voidcraft runtime diagnostics (ship legs, missions, launches, star lifecycle) to the game "
                    + "log. Useful for bug reports; noisy with a large fleet.")
            .getBoolean();
        if (config.hasChanged()) {
            config.save();
        }
        TecTech.LOGGER.info("Voidcraft rework " + (enabled ? "enabled" : "DISABLED (whole module unregistered)"));
    }
}
