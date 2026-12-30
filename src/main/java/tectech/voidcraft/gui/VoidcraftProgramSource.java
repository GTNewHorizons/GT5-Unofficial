package tectech.voidcraft.gui;

import java.util.List;

import tectech.voidcraft.uss.USSCapabilities;
import tectech.voidcraft.uss.USSCommand;

/**
 * The source provides program rows, actions, command capabilities, and stat lines for the programming GUI.
 */
public interface VoidcraftProgramSource {

    /**
     * The program as flat row wire strings for the GUI list sync (see
     * {@link tectech.voidcraft.uss.USSProgramView#rowsJsonList}).
     */
    List<String> getProgramRows();

    String getNote();

    void applyAction(String actionJson);

    /** Returns the command capabilities supported by the underlying ship or base. */
    USSCapabilities getCommandCaps();

    /**
     * Returns the stat line for a command row tooltip.
     *
     * @param commandId command id from 0 to {@link USSCommand#MAX_ID}
     * @return the stat line, or an empty string when the stat is unavailable
     */
    String getCommandStatLine(int commandId);

    /** Returns the editor title, with "Voidcraft program" as the default. */
    default String getTitle() {
        return "Voidcraft program";
    }
}
