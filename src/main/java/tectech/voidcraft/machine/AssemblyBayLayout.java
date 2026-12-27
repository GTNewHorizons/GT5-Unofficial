package tectech.voidcraft.machine;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The assembly bay structure shared by the Voidcraft and Voidbase assemblers — pure data (bare-JVM testable), one
 * generator for every kind and tier, so the in-world structure, its hint preview and the tests all come from the
 * same cells.
 *
 * <p>
 * Local frame: x across, y up, z along the build axis; the controller sits at (0, 0, 0) facing +z.
 * <ul>
 * <li><b>Build volume</b> (free cells): {@code |x|, |y| <= h} and {@code 1 <= z <= D}, h = (interior - 1) / 2 — the
 * volume the assembler scans, centred on the controller and in front of it.</li>
 * <li><b>Bay</b> (per tier — it grows outward around the build volume): a hull at Chebyshev distance {@code s = h +
 * 1} from the axis with black edge beams, Quantum Glass walls and a glass skylight, a dashed light-blue runway on
 * the deck, white arches standing proud at {@code s + 1} every three blocks with light-blue tips, and an open
 * mouth framed by a glowing portal at {@code z = D + 1}.</li>
 * <li><b>Control room</b> (fixed per kind — identical at every tier): behind the controller ({@code z <= 0}), with a
 * glass window into the bay around the controller, a raised 3x3 hologram table (the projector at its centre)
 * under a glass skylight, chamfered top edges, a light-blue band, one row of hatch slots in the back wall and an
 * open doorway in the side wall.</li>
 * </ul>
 */
public final class AssemblyBayLayout {

    /** White hull plating. */
    public static final char HULL = 'H';
    /** Deck plating (the floors). */
    public static final char DECK = 'D';
    /** Black frame (edges, beams, ribs, the table rim). */
    public static final char FRAME = 'K';
    /** Light-blue light strip. */
    public static final char LIGHT = 'L';
    /** Quantum Glass (windows, skylights). */
    public static final char GLASS = 'G';
    /** The hologram projector (the table's centre). */
    public static final char PROJECTOR = 'P';
    /** A hatch slot (any assembler hatch, or white hull). */
    public static final char HATCH = 'C';
    /** The controller. */
    public static final char CONTROLLER = '~';

    /** The control room's floor and ceiling heights, relative to the controller. */
    public static final int ROOM_Y_MIN = -2;
    public static final int ROOM_Y_MAX = 3;

    /** The hologram table's height (one block above the room floor) — the projector's y. */
    public static final int TABLE_Y = ROOM_Y_MIN + 1;

    /** Arch spacing along the bay. */
    public static final int RIB_SPACING = 3;

    /** The two assembler kinds: their tiered build volumes and their (fixed) control room size. */
    public enum Kind {

        VOIDCRAFT(new int[] { 1, 3, 5 }, new int[] { 3, 6, 10 }, 5, 7),
        VOIDBASE(new int[] { 7, 11, 15 }, new int[] { 7, 11, 15 }, 7, 8);

        private final int[] interior;
        private final int[] depth;
        /** The control room's half width (its walls at x = ±roomHalfWidth). */
        public final int roomHalfWidth;
        /** The control room's depth (its back wall at z = -roomDepth). */
        public final int roomDepth;

        Kind(int[] interior, int[] depth, int roomHalfWidth, int roomDepth) {
            this.interior = interior;
            this.depth = depth;
            this.roomHalfWidth = roomHalfWidth;
            this.roomDepth = roomDepth;
        }

        /** @return the build volume's width and height at the tier (1..{@link #TIERS}) */
        public int interior(int tier) {
            return interior[checkTier(tier) - 1];
        }

        /** @return the build volume's depth at the tier (1..{@link #TIERS}) */
        public int depth(int tier) {
            return depth[checkTier(tier) - 1];
        }

        /** @return the z of the hologram table's centre (the middle of the room). */
        public int tableZ() {
            return -(roomDepth / 2);
        }
    }

    /** The number of bay tiers. */
    public static final int TIERS = 3;

    /** One structure piece as StructureLib wants it: the shape plus the controller's offset inside it. */
    public static final class Piece {

        /** {@code shape[b][c]}: b = layer from the top, c = row from the front (the bay mouth), chars along a = x. */
        public final String[][] shape;
        /** The controller's offsets in the shape (horizontal a, vertical b, depth c — StructureLib's checkPiece). */
        public final int offsetA;
        public final int offsetB;
        public final int offsetC;

        Piece(String[][] shape, int offsetA, int offsetB, int offsetC) {
            this.shape = shape;
            this.offsetA = offsetA;
            this.offsetB = offsetB;
            this.offsetC = offsetC;
        }
    }

    private AssemblyBayLayout() {}

    private static int checkTier(int tier) {
        if (tier < 1 || tier > TIERS) {
            throw new IllegalArgumentException("tier must be 1.." + TIERS + ", got " + tier);
        }
        return tier;
    }

    /** Pack a local (x, y, z) cell into a map key (each axis offset into 16 bits). */
    public static long key(int x, int y, int z) {
        return ((long) (x + 32768) << 32) | ((long) (y + 32768) << 16) | (z + 32768);
    }

    public static int keyX(long key) {
        return (int) ((key >>> 32) & 0xFFFF) - 32768;
    }

    public static int keyY(long key) {
        return (int) ((key >>> 16) & 0xFFFF) - 32768;
    }

    public static int keyZ(long key) {
        return (int) (key & 0xFFFF) - 32768;
    }

    // region cells

    /** The control room's cells (identical at every tier), keyed by {@link #key}. */
    public static Map<Long, Character> roomCells(Kind kind) {
        final Map<Long, Character> cells = new LinkedHashMap<>();
        final int r = kind.roomHalfWidth;
        final int back = -kind.roomDepth;
        final int tz = kind.tableZ();
        for (int x = -r; x <= r; x++) {
            for (int y = ROOM_Y_MIN; y <= ROOM_Y_MAX; y++) {
                for (int z = back; z <= 0; z++) {
                    final boolean side = Math.abs(x) == r;
                    final boolean floor = y == ROOM_Y_MIN;
                    final boolean roof = y == ROOM_Y_MAX;
                    final boolean front = z == 0;
                    final boolean rear = z == back;
                    final int faces = (side ? 1 : 0) + (floor || roof ? 1 : 0) + (front ? 1 : 0) + (rear ? 1 : 0);
                    final char c;
                    if (faces == 0) {
                        // The interior: free, except the raised hologram table (projector centre, frame rim).
                        if (y == TABLE_Y && Math.abs(x) <= 1 && Math.abs(z - tz) <= 1) {
                            c = x == 0 && z == tz ? PROJECTOR : FRAME;
                        } else {
                            continue;
                        }
                    } else if (side && roof) {
                        continue; // chamfered top edges
                    } else if (faces >= 2) {
                        c = FRAME;
                    } else if (front) {
                        if (x == 0 && y == 0) {
                            c = CONTROLLER;
                        } else {
                            c = Math.abs(x) <= r - 1 && Math.abs(y) <= 1 ? GLASS : HULL;
                        }
                    } else if (rear) {
                        if (Math.abs(x) <= r - 2 && y == TABLE_Y) {
                            c = HATCH;
                        } else {
                            c = y == ROOM_Y_MAX - 1 ? LIGHT : HULL;
                        }
                    } else if (floor) {
                        c = DECK;
                    } else if (roof) {
                        if (Math.abs(x) <= 1 && Math.abs(z - tz) <= 1) {
                            c = GLASS; // the skylight over the hologram table
                        } else {
                            c = x == 0 ? LIGHT : HULL;
                        }
                    } else { // side walls
                        if (x == -r && (y == TABLE_Y || y == TABLE_Y + 1) && z == tz) {
                            continue; // the doorway
                        }
                        c = y == ROOM_Y_MAX - 1 ? LIGHT : HULL;
                    }
                    cells.put(key(x, y, z), c);
                }
            }
        }
        return cells;
    }

    /** The bay's cells at the tier (1..{@link #TIERS}), keyed by {@link #key}. */
    public static Map<Long, Character> bayCells(Kind kind, int tier) {
        final Map<Long, Character> cells = new LinkedHashMap<>();
        final int h = (kind.interior(tier) - 1) / 2;
        final int s = h + 1;
        final int d = kind.depth(tier);
        for (int z = 1; z <= d + 1; z++) {
            final boolean mouth = z == d + 1;
            final boolean rib = mouth || (z - 1) % RIB_SPACING == 0;
            for (int x = -s - 1; x <= s + 1; x++) {
                for (int y = -s - 1; y <= s + 1; y++) {
                    final int ax = Math.abs(x);
                    final int ay = Math.abs(y);
                    final int m = Math.max(ax, ay);
                    final char c;
                    if (m == s + 1) { // the arch flange
                        if (!rib || (ax == s + 1 && ay == s + 1)) {
                            continue; // only at the ribs, with chamfered corners
                        }
                        c = x == 0 || y == 0 ? LIGHT : (mouth ? FRAME : HULL);
                    } else if (m != s) {
                        continue; // the build volume (and the open mouth): free
                    } else if (mouth) {
                        c = ax == ay ? FRAME : LIGHT; // the glowing portal ring
                    } else if (rib || (ax == s && ay == s)) {
                        c = FRAME;
                    } else if (y == -s) {
                        c = x == 0 && z % 2 == 0 ? LIGHT : DECK; // the dashed runway
                    } else if (y == s) {
                        c = h == 0 ? LIGHT : (ax <= h - 1 ? GLASS : HULL); // the skylight
                    } else {
                        c = h == 0 || ay <= h - 1 ? GLASS : HULL;
                    }
                    cells.put(key(x, y, z), c);
                }
            }
        }
        return cells;
    }

    /** @return how many cells of the given kind the whole structure (room + bay) has at the tier. */
    public static int count(Kind kind, int tier, char c) {
        int n = 0;
        for (char v : roomCells(kind).values()) {
            n += v == c ? 1 : 0;
        }
        for (char v : bayCells(kind, tier).values()) {
            n += v == c ? 1 : 0;
        }
        return n;
    }

    /** @return the whole structure's bounding size at the tier: {x (width), y (height), z (length)}. */
    public static int[] size(Kind kind, int tier) {
        final Map<Long, Character> all = new LinkedHashMap<>(roomCells(kind));
        all.putAll(bayCells(kind, tier));
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (long k : all.keySet()) {
            minX = Math.min(minX, keyX(k));
            maxX = Math.max(maxX, keyX(k));
            minY = Math.min(minY, keyY(k));
            maxY = Math.max(maxY, keyY(k));
            minZ = Math.min(minZ, keyZ(k));
            maxZ = Math.max(maxZ, keyZ(k));
        }
        return new int[] { maxX - minX + 1, maxY - minY + 1, maxZ - minZ + 1 };
    }

    // endregion

    // region StructureLib pieces

    /** The control room as a StructureLib piece (it holds the controller and the hatch slots). */
    public static Piece roomPiece(Kind kind) {
        return toPiece(roomCells(kind));
    }

    /** The bay at the tier as a StructureLib piece (no controller, no hatches). */
    public static Piece bayPiece(Kind kind, int tier) {
        return toPiece(bayCells(kind, tier));
    }

    /**
     * Lay cells out as a StructureLib shape: {@code shape[b][c]} with b = layer from the top, c = row from the front
     * (the most +z row first), chars along x from the most -x column; unlisted cells are {@code ' '} (any block).
     * The offsets are the controller's (0, 0, 0) position in that grid — it may lie outside the piece.
     */
    static Piece toPiece(Map<Long, Character> cells) {
        int minX = 0, maxX = 0, minY = 0, maxY = 0, minZ = 0, maxZ = 0;
        boolean first = true;
        for (long k : cells.keySet()) {
            final int x = keyX(k), y = keyY(k), z = keyZ(k);
            if (first) {
                minX = maxX = x;
                minY = maxY = y;
                minZ = maxZ = z;
                first = false;
            } else {
                minX = Math.min(minX, x);
                maxX = Math.max(maxX, x);
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);
                minZ = Math.min(minZ, z);
                maxZ = Math.max(maxZ, z);
            }
        }
        final int width = maxX - minX + 1;
        final char[][][] grid = new char[maxY - minY + 1][maxZ - minZ + 1][width];
        for (char[][] layer : grid) {
            for (char[] row : layer) {
                java.util.Arrays.fill(row, ' ');
            }
        }
        for (Map.Entry<Long, Character> e : cells.entrySet()) {
            final long k = e.getKey();
            grid[maxY - keyY(k)][maxZ - keyZ(k)][keyX(k) - minX] = e.getValue();
        }
        final String[][] shape = new String[grid.length][];
        for (int b = 0; b < grid.length; b++) {
            shape[b] = new String[grid[b].length];
            for (int c = 0; c < grid[b].length; c++) {
                shape[b][c] = new String(grid[b][c]);
            }
        }
        return new Piece(shape, -minX, maxY, maxZ);
    }

    // endregion
}
