package tectech.voidcraft.uss;

import java.util.Arrays;

import net.minecraft.nbt.NBTTagCompound;

/**
 * Creates default programs for common controller tasks.
 *
 * <p>
 * Each basic program moves to a work target, runs one work command, and moves home. The available programs are:
 * <ul>
 * <li>Miner programs use {@link #TARGET_NEAREST_PLANET} and {@link USSCommand#MINE}.</li>
 * <li>Starlifter programs use {@link #TARGET_STAR} and {@link USSCommand#SIPHON}.</li>
 * <li>Explorer programs use {@link #TARGET_RIPPLE_UNSCANNED} and {@link USSCommand#SCAN}.</li>
 * </ul>
 *
 * <p>
 * These objects contain program data and NBT. The right-click wiring is outside this class.
 */
public final class USSProgramDefaults {

    /** Target key for the MOVE parameter. */
    public static final String PARAM_TARGET = "target";
    /** Target index key for PLANET, RIPPLE, or SHIP. */
    public static final String PARAM_INDEX = "index";
    /** Amount key for SEND and TAKE. The value -1 selects all. */
    public static final String PARAM_AMOUNT = "amount";
    /** Material filter key for SEND and TAKE. */
    public static final String PARAM_FILTER = "filter";

    /** Selects the star as the work target. */
    public static final String TARGET_STAR = "STAR";
    /** Selects a specific planet by index. */
    public static final String TARGET_PLANET = "PLANET";
    /** Selects the planet nearest to the ship. */
    public static final String TARGET_NEAREST_PLANET = "NEAREST_PLANET";
    /**
     * Selects one random planet at resolution time. The selected index is the work target.
     */
    public static final String TARGET_RANDOM_PLANET = "RANDOM_PLANET";
    /** Selects a specific ripple point by index. */
    public static final String TARGET_RIPPLE = "RIPPLE";
    /** Selects a random unscanned ripple point for the Explorer program. */
    public static final String TARGET_RIPPLE_UNSCANNED = "RIPPLE_UNSCANNED";
    /** Selects a specific in-flight ship by index. */
    public static final String TARGET_SHIP = "SHIP";
    /** Selects the launch origin as the home target. */
    public static final String TARGET_HOME = "HOME";

    /**
     * Selects a nearby fleet ship at the same location that is not in transit.
     *
     * <p>
     * The ship has cargo for {@code TAKE} or free capacity for {@code SEND}.
     */
    public static final String TARGET_NEARBY = "NEARBY";

    /** Creates the miner program. */
    public static USSProgram miner() {
        return basic(TARGET_NEAREST_PLANET, USSCommand.MINE);
    }

    /** Creates a program that moves to the build site, constructs, and returns home. */
    public static USSProgram constructor() {
        NBTTagCompound to = new NBTTagCompound();
        to.setString(PARAM_TARGET, TARGET_NEAREST_PLANET);
        NBTTagCompound home = new NBTTagCompound();
        home.setString(PARAM_TARGET, TARGET_HOME);
        return USSProgram.of(
            Arrays.asList(
                USSNode.command(USSCommand.MOVE, to),
                USSNode.command(USSCommand.CONSTRUCT, new NBTTagCompound()),
                USSNode.command(USSCommand.MOVE, home)));
    }

    /** Creates the starlifter program. */
    public static USSProgram starlifter() {
        return basic(TARGET_STAR, USSCommand.SIPHON);
    }

    /** Creates the explorer program. */
    public static USSProgram explorer() {
        return basic(TARGET_RIPPLE_UNSCANNED, USSCommand.SCAN);
    }

    /** Creates a program that stabilizes at the anchor for the default duration. */
    public static USSProgram stabilizer() {
        NBTTagCompound p = new NBTTagCompound();
        p.setLong(USSCommandStabilize.PARAM_TICKS, USSConstants.STABILIZE_DEFAULT_TICKS);
        return USSProgram.of(Arrays.asList(USSNode.command(USSCommand.STABILIZE, p)));
    }

    /**
     * Selects a default program from controller covers.
     *
     * <ul>
     * <li>The Explorer program is selected by a {@code SCANNER_DISH} cover.</li>
     * <li>The Starlifter program is selected by a {@code STAR_SIPHON} cover.</li>
     * <li>The Miner program is selected by a {@code MINING_ARRAY} cover or no recognizable cover.</li>
     * </ul>
     *
     * <p>
     * Explorer takes priority over Starlifter. Starlifter takes priority over Miner.
     *
     * @param scannerDish true when the controller has a {@code SCANNER_DISH} cover
     * @param starSiphon  true when the controller has a {@code STAR_SIPHON} cover
     * @param miningArray true when the controller has a {@code MINING_ARRAY} cover
     * @return the selected program
     */
    public static USSProgram chip(boolean scannerDish, boolean starSiphon, boolean miningArray) {
        if (scannerDish) {
            return explorer();
        }
        if (starSiphon) {
            return starlifter();
        }
        return miner();
    }

    private static USSProgram basic(String target, int workCommand) {
        NBTTagCompound to = new NBTTagCompound();
        to.setString(PARAM_TARGET, target);
        NBTTagCompound home = new NBTTagCompound();
        home.setString(PARAM_TARGET, TARGET_HOME);
        return USSProgram.of(
            Arrays.asList(
                USSNode.command(USSCommand.MOVE, to),
                USSNode.command(workCommand, new NBTTagCompound()),
                USSNode.command(USSCommand.MOVE, home)));
    }

    private USSProgramDefaults() {}
}
