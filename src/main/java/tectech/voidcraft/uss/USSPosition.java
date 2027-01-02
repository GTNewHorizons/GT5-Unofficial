package tectech.voidcraft.uss;

import net.minecraft.nbt.NBTTagCompound;

/**
 * The 3D position of a star, planet, or ship is stored in a USS position.
 *
 * <p>
 * <strong>Coordinate system.</strong> Fleet-anchor coordinates are used through {@link USSFleetOrbit}, matching the EoH
 * renderer and ship-tracked orbit math. The star center is at {@code (0, STAR_CENTER_Y, 0)}, which is
 * {@code (0, -2, 0)}. All components are in blocks, so Euclidean distance is the physical separation flown by ships.
 *
 * <p>
 * <strong>Bare-JVM safe.</strong> The position has three {@code double} components and is bare-JVM safe. Vector math,
 * distance, and travel-time math are unit-testable without a world or live renderer. NBT read and write are provided
 * for persistence on the ship.
 *
 * <p>
 * The position is immutable. Every operation returns a new instance, and the state machine hands out a fresh position
 * each tick.
 */
public final class USSPosition {

    private static final String TAG_X = "vc_pos_x";
    private static final String TAG_Y = "vc_pos_y";
    private static final String TAG_Z = "vc_pos_z";

    private final double x;
    private final double y;
    private final double z;

    public USSPosition(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    /**
     * @param x the X coordinate (anchor blocks)
     * @param y the Y coordinate (anchor blocks)
     * @param z the Z coordinate (anchor blocks)
     * @return a new position
     */
    public static USSPosition of(double x, double y, double z) {
        return new USSPosition(x, y, z);
    }

    /**
     * @return the origin at {@code (0, 0, 0)} in anchor coordinates
     */
    public static USSPosition zero() {
        return new USSPosition(0.0, 0.0, 0.0);
    }

    /**
     * @return the star center in anchor coordinates through {@link USSFleetOrbit#STAR_CENTER_Y}
     */
    public static USSPosition starCenter() {
        return new USSPosition(0.0, USSFleetOrbit.STAR_CENTER_Y, 0.0);
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public double z() {
        return z;
    }

    /**
     * The coordinate string is {@code "x;y;z"}, with one {@link Double#toString} result per component and semicolon
     * separators. The LOCATION value through {@link USSValue#location()} resolves to this string. The position is
     * broadcast by a ship through a USS variable slot.
     *
     * @return e.g. {@code "1.5;-2.0;0.25"}
     */
    public String coordString() {
        return Double.toString(x) + ";" + Double.toString(y) + ";" + Double.toString(z);
    }

    // region vector math

    /**
     * The straight-line Euclidean distance to another position is measured in blocks.
     *
     * @param other the other position, with null producing 0
     * @return {@code sqrt((x-ox)² + (y-oy)² + (z-oz)²)} (always at least 0)
     */
    public double distanceTo(USSPosition other) {
        if (other == null) {
            return 0.0;
        }
        double dx = this.x - other.x;
        double dy = this.y - other.y;
        double dz = this.z - other.z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /**
     * The distance from the origin at {@code (0, 0, 0)} is measured in anchor blocks.
     *
     * @return {@code sqrt(x² + y² + z²)} (always at least 0)
     */
    public double length() {
        return Math.sqrt(x * x + y * y + z * z);
    }

    /**
     * Linear interpolation toward another position is performed.
     *
     * @param other the target position
     * @param t     the blend factor from 0.0 to 1.0, with overshoot allowed
     * @return {@code this + (other - this) · t}
     */
    public USSPosition lerp(USSPosition other, double t) {
        if (other == null) {
            return this;
        }
        return new USSPosition(
            this.x + (other.x - this.x) * t,
            this.y + (other.y - this.y) * t,
            this.z + (other.z - this.z) * t);
    }

    /**
     * Translate by a delta.
     *
     * @param dx the X delta
     * @param dy the Y delta
     * @param dz the Z delta
     * @return {@code (x + dx, y + dy, z + dz)}
     */
    public USSPosition add(double dx, double dy, double dz) {
        return new USSPosition(this.x + dx, this.y + dy, this.z + dz);
    }

    /**
     * Translate by another position's components (treated as a delta).
     *
     * @param delta the delta (null → this)
     * @return {@code this + delta}
     */
    public USSPosition add(USSPosition delta) {
        if (delta == null) {
            return this;
        }
        return new USSPosition(this.x + delta.x, this.y + delta.y, this.z + delta.z);
    }

    /**
     * Subtract another position (component-wise).
     *
     * @param other the position to subtract (null → this)
     * @return {@code (x - ox, y - oy, z - oz)}
     */
    public USSPosition subtract(USSPosition other) {
        if (other == null) {
            return this;
        }
        return new USSPosition(this.x - other.x, this.y - other.y, this.z - other.z);
    }

    /**
     * Scale (multiply) every component.
     *
     * @param s the scale factor
     * @return {@code (x·s, y·s, z·s)}
     */
    public USSPosition scale(double s) {
        return new USSPosition(this.x * s, this.y * s, this.z * s);
    }

    /**
     * The dot product with another position treated as a vector is returned.
     *
     * @param other the other vector, with null producing 0
     * @return {@code x·ox + y·oy + z·oz}
     */
    public double dot(USSPosition other) {
        if (other == null) {
            return 0.0;
        }
        return this.x * other.x + this.y * other.y + this.z * other.z;
    }

    /**
     * The cross product with another position treated as a vector is a perpendicular vector.
     *
     * @param other the other vector, with null producing zero
     * @return {@code (y·oz - z·oy, z·ox - x·oz, x·oy - y·ox)}
     */
    public USSPosition cross(USSPosition other) {
        if (other == null) {
            return USSPosition.zero();
        }
        return new USSPosition(
            this.y * other.z - this.z * other.y,
            this.z * other.x - this.x * other.z,
            this.x * other.y - this.y * other.x);
    }

    /**
     * A unit-length copy is returned for the position, with a zero vector returned unchanged.
     *
     * @return the normalized position, or the same position for a zero vector
     */
    public USSPosition normalize() {
        double len = length();
        if (len <= 1.0e-9) {
            return this;
        }
        return scale(1.0 / len);
    }

    // endregion

    // region NBT

    /**
     * Serialize the position.
     *
     * @param nbt the compound to write into (null → no-op)
     */
    public void writeToNBT(NBTTagCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.setDouble(TAG_X, x);
        nbt.setDouble(TAG_Y, y);
        nbt.setDouble(TAG_Z, z);
    }

    /**
     * Restore a position from NBT.
     *
     * @param nbt the tag written by {@link #writeToNBT(NBTTagCompound)} (null → the origin)
     * @return the restored position (never null)
     */
    public static USSPosition readFromNBT(NBTTagCompound nbt) {
        if (nbt == null) {
            return USSPosition.zero();
        }
        return new USSPosition(nbt.getDouble(TAG_X), nbt.getDouble(TAG_Y), nbt.getDouble(TAG_Z));
    }

    // endregion

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof USSPosition)) {
            return false;
        }
        USSPosition that = (USSPosition) other;
        return Double.compare(this.x, that.x) == 0 && Double.compare(this.y, that.y) == 0
            && Double.compare(this.z, that.z) == 0;
    }

    @Override
    public int hashCode() {
        int h = Double.hashCode(x);
        h = 31 * h + Double.hashCode(y);
        h = 31 * h + Double.hashCode(z);
        return h;
    }

    @Override
    public String toString() {
        return "USSPosition[" + x + ", " + y + ", " + z + "]";
    }
}
