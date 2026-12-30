package tectech.voidcraft.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;

import tectech.voidcraft.ship.VoidcraftBlueprint;

/**
 * The live state of an assembler build volume is stored in an assembler readout for the controller screen. The readout
 * is plain Java for bare JVM tests.
 *
 * <p>
 * The server builds the readout from a volume scan through {@code MTEAssemblerBase#readout}. Status, build problems,
 * warnings, a trimmed build for the hologram and stats, and digitizing cost are synced as NBT. The client computes
 * stats from the trimmed build.
 */
public final class AssemblerReadout {

    /** The assembler state is ordered for screen ranking. */
    public enum Status {

        /** The assembly bay is unformed. */
        UNFORMED,
        /** The build volume is empty. */
        EMPTY,
        /** The build has problems and is invalid for digitization. */
        INVALID,
        /** The build is valid and is digitized when the assembler next starts. */
        READY,
        /** The assembler is digitizing the build. */
        DIGITIZING;

        static Status byOrdinal(int ordinal) {
            Status[] values = values();
            return ordinal >= 0 && ordinal < values.length ? values[ordinal] : UNFORMED;
        }
    }

    /**
     * A problem or warning is described by a lang key through {@code GT5U.gui.text.recipe_result.<key>} and plain-text
     * formatting arguments.
     */
    public static final class Problem {

        public final String key;
        private final String[] args;

        public Problem(String key, String... args) {
            this.key = Objects.requireNonNull(key);
            this.args = args == null ? new String[0] : args.clone();
        }

        public String[] args() {
            return args.clone();
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Problem other && key.equals(other.key) && Arrays.equals(args, other.args);
        }

        @Override
        public int hashCode() {
            return 31 * key.hashCode() + Arrays.hashCode(args);
        }

        @Override
        public String toString() {
            return args.length == 0 ? key : key + Arrays.toString(args);
        }
    }

    /** The error key is used for a foreign block in the volume with name, x, y, and z arguments. */
    public static final String FOREIGN_BLOCK = "voidcraft_foreign_block";
    /** The error key is used when more foreign blocks than listed are present. */
    public static final String FOREIGN_MORE = "voidcraft_foreign_more";
    /** The warning key is used when the ship controller has an empty program and the ship remains at the origin. */
    public static final String NO_PROGRAM = "voidcraft_no_program";

    private static final String TAG_STATUS = "s";
    private static final String TAG_BASE = "b";
    private static final String TAG_BAY_TIER = "bt";
    private static final String TAG_MAX_TIER = "mt";
    private static final String TAG_TICKS = "dt";
    private static final String TAG_EU = "de";
    private static final String TAG_ERRORS = "e";
    private static final String TAG_WARNINGS = "w";
    private static final String TAG_BUILD = "g";

    public final Status status;
    /** The flag is true for the Voidbase Assembler with immobile station rules. */
    public final boolean base;
    /** The formed assembly-bay tier is returned, with 0 for an unformed bay. */
    public final int bayTier;
    /** The highest part tier is returned for bay digitization. */
    public final int maxTier;
    /** The digitizing cost is returned as ticks and total EU, with 0 for an empty build. */
    public final int digitizeTicks;
    public final long digitizeEU;
    private final List<Problem> errors;
    private final List<Problem> warnings;
    /** The trimmed build is returned, or null when the volume is empty. */
    private final @Nullable VoidcraftBlueprint build;

    public AssemblerReadout(Status status, boolean base, int bayTier, int maxTier, int digitizeTicks, long digitizeEU,
        List<Problem> errors, List<Problem> warnings, @Nullable VoidcraftBlueprint build) {
        this.status = Objects.requireNonNull(status);
        this.base = base;
        this.bayTier = bayTier;
        this.maxTier = maxTier;
        this.digitizeTicks = digitizeTicks;
        this.digitizeEU = digitizeEU;
        this.errors = Collections.unmodifiableList(new ArrayList<>(errors));
        this.warnings = Collections.unmodifiableList(new ArrayList<>(warnings));
        this.build = build;
    }

    /** An empty readout is returned for a screen that has not received server data. */
    public static AssemblerReadout empty() {
        return new AssemblerReadout(
            Status.UNFORMED,
            false,
            0,
            0,
            0,
            0L,
            Collections.emptyList(),
            Collections.emptyList(),
            null);
    }

    /**
     * The scan status is returned from the formation, part, digitizing, and error states.
     *
     * @param formed      whether the assembly bay is formed
     * @param hasParts    whether the volume has at least one part
     * @param digitizing  whether the assembler is digitizing
     * @param errorsFound whether the build has problems
     */
    public static Status statusOf(boolean formed, boolean hasParts, boolean digitizing, boolean errorsFound) {
        if (!formed) {
            return Status.UNFORMED;
        }
        if (digitizing) {
            return Status.DIGITIZING;
        }
        if (!hasParts) {
            return Status.EMPTY;
        }
        return errorsFound ? Status.INVALID : Status.READY;
    }

    public List<Problem> errors() {
        return errors;
    }

    public List<Problem> warnings() {
        return warnings;
    }

    public @Nullable VoidcraftBlueprint build() {
        return build;
    }

    // region NBT

    public NBTTagCompound writeToNBT() {
        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setByte(TAG_STATUS, (byte) status.ordinal());
        nbt.setBoolean(TAG_BASE, base);
        nbt.setByte(TAG_BAY_TIER, (byte) bayTier);
        nbt.setByte(TAG_MAX_TIER, (byte) maxTier);
        nbt.setInteger(TAG_TICKS, digitizeTicks);
        nbt.setLong(TAG_EU, digitizeEU);
        nbt.setTag(TAG_ERRORS, writeProblems(errors));
        nbt.setTag(TAG_WARNINGS, writeProblems(warnings));
        if (build != null) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setByte("w", (byte) build.width);
            tag.setByte("h", (byte) build.height);
            tag.setByte("d", (byte) build.depth);
            tag.setByteArray("grid", build.copyGrid());
            tag.setByteArray("facing", build.copyFacingGrid());
            tag.setByteArray("covers", build.copyCoverGrid());
            nbt.setTag(TAG_BUILD, tag);
        }
        return nbt;
    }

    public static AssemblerReadout readFromNBT(NBTTagCompound nbt) {
        if (nbt == null) {
            return empty();
        }
        boolean base = nbt.getBoolean(TAG_BASE);
        VoidcraftBlueprint build = null;
        if (nbt.hasKey(TAG_BUILD)) {
            NBTTagCompound tag = nbt.getCompoundTag(TAG_BUILD);
            try {
                build = base
                    ? VoidcraftBlueprint.ofBase(
                        tag.getByte("w"),
                        tag.getByte("h"),
                        tag.getByte("d"),
                        tag.getByteArray("grid"),
                        tag.getByteArray("facing"),
                        tag.getByteArray("covers"))
                    : VoidcraftBlueprint.of(
                        tag.getByte("w"),
                        tag.getByte("h"),
                        tag.getByte("d"),
                        tag.getByteArray("grid"),
                        tag.getByteArray("facing"),
                        tag.getByteArray("covers"));
            } catch (IllegalArgumentException e) {
                build = null;
            }
        }
        return new AssemblerReadout(
            Status.byOrdinal(nbt.getByte(TAG_STATUS)),
            base,
            nbt.getByte(TAG_BAY_TIER),
            nbt.getByte(TAG_MAX_TIER),
            nbt.getInteger(TAG_TICKS),
            nbt.getLong(TAG_EU),
            readProblems(nbt.getTagList(TAG_ERRORS, 10)),
            readProblems(nbt.getTagList(TAG_WARNINGS, 10)),
            build);
    }

    private static NBTTagList writeProblems(List<Problem> problems) {
        NBTTagList list = new NBTTagList();
        for (Problem problem : problems) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setString("k", problem.key);
            NBTTagList args = new NBTTagList();
            for (String arg : problem.args) {
                args.appendTag(new NBTTagString(arg));
            }
            tag.setTag("a", args);
            list.appendTag(tag);
        }
        return list;
    }

    private static List<Problem> readProblems(NBTTagList list) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            NBTTagList args = tag.getTagList("a", 8);
            String[] values = new String[args.tagCount()];
            for (int j = 0; j < values.length; j++) {
                values[j] = args.getStringTagAt(j);
            }
            problems.add(new Problem(tag.getString("k"), values));
        }
        return problems;
    }

    // endregion

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof AssemblerReadout other)) {
            return false;
        }
        return status == other.status && base == other.base
            && bayTier == other.bayTier
            && maxTier == other.maxTier
            && digitizeTicks == other.digitizeTicks
            && digitizeEU == other.digitizeEU
            && errors.equals(other.errors)
            && warnings.equals(other.warnings)
            && Objects.equals(build, other.build);
    }

    @Override
    public int hashCode() {
        return Objects.hash(status, base, bayTier, maxTier, errors, warnings, build);
    }
}
