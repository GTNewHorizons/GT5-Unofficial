package gregtech.api.logic.spec;

/** The energy lines of a recipe on the NEI page of a spec catalyst. */
public enum EnergyLines {
    /** The EU/t and the total EU of the recipe. */
    EU,
    /** The steam use per second and the total steam of the recipe. A machine uses 2 L of steam per EU. */
    STEAM,
    /** A machine without energy, such as the windmill. */
    NONE
}
