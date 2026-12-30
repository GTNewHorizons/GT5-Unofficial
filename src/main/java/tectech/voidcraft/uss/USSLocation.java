package tectech.voidcraft.uss;

import java.util.List;
import java.util.Objects;

/**
 * The ship location is represented as a coarse zone in the solar system.
 *
 * <ul>
 * <li>{@link Kind#ORBIT} is a planet orbit. The ship is at that planet orbit.</li>
 * <li>{@link Kind#STAR} is the star location when the effective point is at the star.</li>
 * <li>{@link Kind#RIPPLE} is a ripple site. The ship is at that ripple site.</li>
 * <li>{@link Kind#SHIP} is the fleet ship position in the rendezvous.</li>
 * <li>{@link Kind#NONE} is a non-body point. A fresh ship at the launch gateway has this location. A rendezvous point
 * whose anchor ship has left also has this location. Ships share this location when another ship is physically at the
 * same point.</li>
 * </ul>
 *
 * <p>
 * SEND and TAKE are allowed when the ships share a location or are within {@code USSConstants.SHIP_LOCATION_RADIUS} of
 * each other. The shared location is the orbit, star, ripple, or anchor ship when those locations match.
 *
 * <p>
 * The rules use positions, flags, and a fleet snapshot list so they can be tested without Forge. The {@code point}
 * argument is the effective ship point. The effective point is the ship position, or the leg destination while a WORK
 * leg runs.
 */
public final class USSLocation {

    /** The kind of zone a location is. */
    public enum Kind {
        /** The ship is at a planet orbit. */
        ORBIT,
        /** The ship is at the star. */
        STAR,
        /** The ship is at a ripple site. */
        RIPPLE,
        /** The ship is at a fleet ship in the rendezvous. */
        SHIP,
        /** The ship is at a non-body point. */
        NONE
    }

    /** The entry has a fleet ship identity and position for the rendezvous scan. */
    public static final class Entry {

        public final String uuid;
        public final USSPosition position;

        public Entry(String uuid, USSPosition position) {
            this.uuid = uuid;
            this.position = position;
        }
    }

    private final Kind kind;
    /** The index is the planet index for ORBIT and the ripple index for RIPPLE. */
    private final int index;
    /** The anchor ship UUID is set for SHIP locations. */
    private final String shipUuid;

    private USSLocation(Kind kind, int index, String shipUuid) {
        this.kind = kind;
        this.index = index;
        this.shipUuid = shipUuid;
    }

    /**
     * Returns an orbit location for a planet index.
     *
     * @param planetIndex the planet fleet index
     */
    public static USSLocation orbit(int planetIndex) {
        return new USSLocation(Kind.ORBIT, Math.max(0, planetIndex), null);
    }

    /** Returns the star location. */
    public static USSLocation star() {
        return new USSLocation(Kind.STAR, -1, null);
    }

    /**
     * Returns a ripple location for a ripple point index.
     *
     * @param rippleIndex the ripple point index
     */
    public static USSLocation ripple(int rippleIndex) {
        return new USSLocation(Kind.RIPPLE, Math.max(0, rippleIndex), null);
    }

    /**
     * Returns the location of an anchor ship.
     *
     * @param anchorUuid the anchor ship UUID
     * @return the anchor ship location
     */
    public static USSLocation ship(String anchorUuid) {
        return new USSLocation(Kind.SHIP, -1, anchorUuid);
    }

    /** Returns a non-body location. */
    public static USSLocation none() {
        return new USSLocation(Kind.NONE, -1, null);
    }

    /**
     * The current location is derived from the ship state and fleet snapshot.
     *
     * @param bodyStatic whether the ship is at a ripple point or rendezvous
     * @param targetBody the hover body descriptor, with -1 for the star or a non-body point
     * @param point      the effective ship point, or the leg destination during a WORK leg
     * @param fleet      the fleet snapshot used for the rendezvous scan
     * @param selfUuid   the UUID of the ship being located
     * @return the derived location
     */
    public static USSLocation of(boolean bodyStatic, int targetBody, USSPosition point, List<Entry> fleet,
        String selfUuid) {
        if (bodyStatic && targetBody >= 0) {
            return ripple(targetBody);
        }
        if (!bodyStatic) {
            if (targetBody >= 0) {
                return orbit(targetBody);
            }
            // the gateway anchor is outside the star location tolerance
            USSPosition p = (point == null) ? USSPosition.zero() : point;
            if (p.distanceTo(USSPosition.starCenter()) <= USSConstants.STAR_LOCATION_TOLERANCE) {
                return star();
            }
            return none();
        }
        // a rendezvous uses the nearest fleet ship within the ship location radius
        if (point == null) {
            return none();
        }
        Entry anchor = null;
        double best = USSConstants.SHIP_LOCATION_RADIUS;
        if (fleet != null) {
            for (Entry e : fleet) {
                if (e == null || e.position == null || e.uuid == null || e.uuid.equals(selfUuid)) {
                    continue;
                }
                double d = point.distanceTo(e.position);
                if (d <= best) {
                    best = d;
                    anchor = e;
                }
            }
        }
        return (anchor != null) ? ship(anchor.uuid) : none();
    }

    /**
     * Checks whether two ships can transfer cargo.
     *
     * @param posA the first ship position
     * @param locA the first ship location
     * @param posB the second ship position
     * @param locB the second ship location
     * @return true when the ships share a location or are within the ship location radius
     */
    public static boolean shared(USSPosition posA, USSLocation locA, USSPosition posB, USSLocation locB) {
        if (locA == null || locB == null) {
            return false;
        }
        if (locA.kind != Kind.NONE && locA.equals(locB)) {
            return true;
        }
        if (posA == null || posB == null) {
            return false;
        }
        return posA.distanceTo(posB) <= USSConstants.SHIP_LOCATION_RADIUS;
    }

    public Kind getKind() {
        return kind;
    }

    /** Returns the planet or ripple index, or -1 for other location kinds. */
    public int getIndex() {
        return index;
    }

    /** Returns the anchor ship UUID for SHIP locations, or null for other location kinds. */
    public String getShipUuid() {
        return shipUuid;
    }

    public boolean isNone() {
        return kind == Kind.NONE;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof USSLocation)) {
            return false;
        }
        USSLocation o = (USSLocation) other;
        return kind == o.kind && index == o.index && Objects.equals(shipUuid, o.shipUuid);
    }

    @Override
    public int hashCode() {
        int h = kind.hashCode();
        h = 31 * h + index;
        h = 31 * h + Objects.hashCode(shipUuid);
        return h;
    }

    @Override
    public String toString() {
        switch (kind) {
            case ORBIT:
                return "USSLocation[orbit:" + index + "]";
            case STAR:
                return "USSLocation[star]";
            case RIPPLE:
                return "USSLocation[ripple:" + index + "]";
            case SHIP:
                return "USSLocation[ship:" + shipUuid + "]";
            default:
                return "USSLocation[none]";
        }
    }
}
