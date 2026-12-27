package tectech.voidcraft.ship;

/**
 * What a power cover's generation depends on.
 *
 * <p>
 * A cover's {@code energyGen} is its output at a factor of 1. The flat sources (the reactors) always produce it; the
 * others are scaled at runtime by the system the ship is in:
 *
 * <ul>
 * <li>{@link #STARLIGHT} (Solar Panel, Stellar Concentrator): the star class's brightness — strong at blue giants
 * and supernovae, nothing at black holes.</li>
 * <li>{@link #DYSON} (Dyson Receiver): how full the star's Dyson Swarm is (0 without a swarm, 1 when saturated).</li>
 * <li>{@link #REMNANT} (Hawking Collector): the star class's compact-remnant factor — the reverse of starlight, strong
 * only at black holes, neutron stars and their kin.</li>
 * </ul>
 */
public enum VoidcraftPowerSource {
    FLAT,
    STARLIGHT,
    DYSON,
    REMNANT
}
