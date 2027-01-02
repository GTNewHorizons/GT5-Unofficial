package tectech.voidcraft.render;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;

import tectech.thing.block.TileEntityEyeOfHarmony;
import tectech.voidcraft.ship.VoidcraftBlueprint;
import tectech.voidcraft.ship.VoidcraftNbt;

/**
 * One invisible, non-collidable ship fleet anchor block exists per Unstable Solar System for the in-flight fleet. The
 * fleet has up to {@code USSConstants.MAX_SHIPS_PER_USS} ships and is stored as a list of entries. The ship payload,
 * state, mission target, and anchor-relative gateway are included in each entry for the client renderer. The system
 * planet specs and star size are also included for target resolution.
 *
 * <p>
 * One ship per block was stored in earlier passes. This pass scales to dozens or hundreds of ships with a single fleet
 * block. A 100-ship fleet requires 100 small draw calls rather than 100 world blocks or NBT blobs.
 *
 * <p>
 * The pattern mirrors the legacy EoH render block through a description packet and {@code onDataPacket} sync. This is a
 * new tile entity, and the legacy render classes are untouched.
 *
 * <p>
 * Client animation for OUTBOUND, MINING, and RETURNING is driven locally from each entry state and the ship speed and
 * mining power in the payload NBT. The same {@code USSConstants} leg durations are used by server and client. The entry
 * state is updated by the server on each transition. Each ship animation phase and swarm spread are keyed client-side
 * on the per-launch seed through {@code tectech.voidcraft.uss.USSFleetOrbit} and {@link #TAG_ENTRY_SEED}.
 *
 * <p>
 * The system planet specs and star size are also available through {@link #setSystem}. Mission targets are resolved by
 * the client against these values to hover above the live rendered planet position, or 2.5 blocks above the star center
 * for Starlifters.
 */
public class TileEntityVoidcraftShip extends TileEntity {

    private static final String TAG_FLEET = "vc_fleet";

    /** Entry tags are written by the USS MTE and read by the client renderer. */
    public static final String TAG_ENTRY_PAYLOAD = "vc_payload";
    public static final String TAG_ENTRY_STATE = "vc_state";
    public static final String TAG_ENTRY_GW_REL = "vc_gw_rel";

    /**
     * The entry target is a planet index into {@link #getSystemPlanets()} for a hover 0.5 blocks above the rendered
     * planet, a RIPPLE-POINT index from 0 to 342 for Explorers, or -1 for the star itself. Starlifters hover 2.5 blocks
     * above the star center. The destination is resolved client-side against the system data.
     */
    public static final String TAG_ENTRY_TARGET = "vc_target";

    /**
     * The entry destination is the resolved destination in fleet-anchor blocks, including the planet shell point, star
     * center, or ripple point position. The server resolves the destination at launch. The client uses the resolved
     * destination directly because the ripple point index in {@link #TAG_ENTRY_TARGET} requires a resolved value and
     * {@code targetBody} handles planet indices only. Legacy entries use {@code targetBody(target)} as the fallback.
     */
    public static final String TAG_ENTRY_DEST = "vc_dest";

    /**
     * The entry travel distance is the server {@code VoidcraftActiveShip.travelDistance} in fleet-anchor blocks,
     * measured between the launch origin and destination. The USS MTE writes this value, and the client leg-progress
     * math reads the value. The actual distance rides in the entry, and each leg animates for the true leg length.
     */
    public static final String TAG_ENTRY_TDIST = "vc_tdist";
    /** The ship speed in the system is the payload stat speed, scaled by starlight for the Light Sail. */
    public static final String TAG_ENTRY_SPEED = "vc_espeed";

    /**
     * The system planet specs and star size are the data used by the client to render planets and dynamic hover
     * targets. The same specs are used by the star render tile entity.
     */
    public static final String TAG_SYSTEM_PLANETS = "vc_system_planets";
    public static final String TAG_STAR_SIZE = "vc_star_size";

    /**
     * The revealed spacetime-ripple positions include one entry per scanned ripple point that is an actual ripple. Each
     * entry is {@code [x, y, z]} in fleet-anchor blocks, using the same coordinate frame as the ships and star. The
     * client renders each as a pulsating dark-blue transparent triangle. Hidden ripples and revealed non-ripples are
     * excluded, so only revealed ripples render.
     */
    public static final String TAG_RIPPLES = "vc_ripples";

    /**
     * The ripple-scale infrastructure shells include one entry per revealed spacetime ripple with a built Stabilizer
     * shell. Each entry is {@code [x, y, z, count, capacity]} in fleet-anchor blocks, using the same frame as the
     * revealed ripples. The client renders each as a small gray or dark-purple triangle shell at a fill of
     * count/capacity. Only revealed ripples with built shells are included.
     */
    public static final String TAG_RIPPLE_INFRA = "vc_ripple_infra";

    /**
     * The system gateway positions include one entry per gateway machine locked onto this USS, registered by the MTE
     * during the launch-target scan. Each entry is {@code [x, y, z]} in fleet-anchor blocks. The client renders each as
     * the space-dome gateway with a gray tube and cyan event plane. The gateways are a permanent part of the system
     * view and render with the system data even when the fleet is empty.
     */
    public static final String TAG_GATEWAYS = "vc_gateways";

    /**
     * The per-launch identity seed is unique per flight, including duplicated ship items that share the item
     * {@code vc_uuid}. The ship animation phase and swarm spread are keyed client-side on this seed, with an item-UUID
     * fallback for legacy entries.
     */
    public static final String TAG_ENTRY_SEED = "vc_seed";

    /**
     * The fleet entity per-flight identity is the key used by the server transfer endpoints
     * {@link #TAG_TRANSFER_SOURCE} and {@link #TAG_TRANSFER_TARGET}. The identity is unique even for duplicated ship
     * items.
     */
    public static final String TAG_ENTRY_FLIGHT_ID = "vc_flight";

    /**
     * The entry current position is in fleet-anchor coordinates, starting at the launch gateway and then using the last
     * leg endpoint. A ship in state {@code HOVERING}, and a fresh ship at launch, renders exactly here with swarm
     * spread. The body position is irrelevant for a stationary ship. The USS MTE writes this value, and the client
     * renderer reads the position.
     */
    public static final String TAG_ENTRY_POS = "vc_pos";

    /**
     * The entry static-hover flag is true when the hover body is a fixed point, such as a ripple point or ship
     * rendezvous, and the client must hover the resolved destination exactly. A false value uses the live body position
     * for tracking, such as an orbiting planet. The star is static either way.
     */
    public static final String TAG_ENTRY_STATIC = "vc_static";

    /**
     * The entry leg identity is the ship monotonic leg counter. The leg-progress phase is reset by the client when this
     * value changes, so consecutive legs of the same state animate from the leg start instead of continuing the
     * previous leg progress.
     */
    public static final String TAG_ENTRY_LEG_ID = "vc_leg_id";

    /**
     * The entry current leg work kind is defined by {@code USSWorkKind}: 0 travel, 1 mine, 2 scan, or 3 siphon. A work
     * leg duration depends on the kind, which is the work command that started the leg. A ship with both mining and
     * scan power mines at mining power and scans at scan power. The same duration is derived from this value for the
     * client and server tick tables. The travel table applies for a value of 0 or an absent value.
     */
    public static final String TAG_ENTRY_WORK_KIND = "vc_work_kind";

    // Voidbase Phase D construction sites and standing bases render from this same fleet anchor. Each entry includes
    // the anchor target through the ship-entry protocol, with TAG_ENTRY_TARGET for star or planet and TAG_ENTRY_STATIC
    // plus TAG_ENTRY_DEST for a resolved fixed point, plus the tags below.
    public static final String TAG_SITES = "vc_sites";
    public static final String TAG_BASES = "vc_bases";
    public static final String TAG_SITE_PROGRESS = "vc_site_progress";
    public static final String TAG_SITE_DIMS = "vc_site_dims";
    public static final String TAG_BASE_INTEGRITY = "vc_base_integrity";
    public static final String TAG_BASE_INTEGRITY_MAX = "vc_base_integrity_max";
    /** The base seed is the client per-base animation-phase key. */
    public static final String TAG_BASE_SEED = "vc_base_seed";
    /**
     * The active mining-leg id is 0 for no mining leg and greater than 0 for an active base mining leg, with the beam
     * drawn by the client.
     */
    public static final String TAG_BASE_MINING_LEG = "vc_base_mining_leg";

    // The active CONSTRUCT leg on a construction site drives the constructor-beam animation. The leg id is 0 when the
    // beam fades out, and the full leg duration in ticks is the client fade denominator. The executing Constructor seed
    // pairs the beam ship endpoint.
    public static final String TAG_SITE_CONSTRUCT_LEG = "vc_site_construct_leg";
    public static final String TAG_SITE_CONSTRUCT_TOTAL = "vc_site_construct_total";
    public static final String TAG_SITE_CONSTRUCT_SEED = "vc_site_construct_seed";

    /**
     * Fleet tag for ship-to-ship cargo transfer: the in-flight SEND and TAKE transfers, with a gray beam drawn for each
     * by the client. Each entry is a compound with the executing ship uuid through {@link #TAG_TRANSFER_SOURCE} and the
     * target ship uuid through {@link #TAG_TRANSFER_TARGET}. The client pairs each entry to the rendered ship with that
     * uuid, using the first match and the same identity resolved by the server.
     */
    public static final String TAG_TRANSFERS = "vc_transfers";
    public static final String TAG_TRANSFER_SOURCE = "vc_tr_src";
    public static final String TAG_TRANSFER_TARGET = "vc_tr_tgt";

    /**
     * The transfer target is the STAR Stellar Injector cargo buffer. The beam endpoint is drawn by the client at the
     * star center.
     */
    public static final String TAG_TRANSFER_STAR = "vc_tr_star";

    /**
     * The USS virtual orbit clock and the world tick at which the clock was sampled are stored here. A value of 0
     * selects the legacy world-time clock.
     */
    public static final String TAG_ORBIT_TIME = "vc_orbit_time";
    public static final String TAG_ORBIT_SYNC = "vc_orbit_sync";

    /**
     * The render bounding-box half-extent covers the flight path from gateway to hover point plus swarm spread. The
     * gateway scan range and anchor offset define the worst case, and the radius includes margin. The fleet tile entity
     * remains in the render list while the player stands at the gateway because of the radius.
     */
    private static final double RENDER_RADIUS = 64;

    private final List<NBTTagCompound> ships = new ArrayList<NBTTagCompound>();

    /** Parsed ship blueprints are keyed by entry object from the current fleet packet. */
    private final Map<NBTTagCompound, VoidcraftBlueprint> shipBlueprintCache = new IdentityHashMap<>();
    private final Map<NBTTagCompound, VoidcraftBlueprint> baseBlueprintCache = new IdentityHashMap<>();

    // Pass 7 system planets use specs in star-block coordinates and star size. The client uses these values to resolve
    // each ship mission target through TAG_ENTRY_TARGET and hover above the rendered planet position.
    private final List<TileEntityEyeOfHarmony.PlanetSpec> systemPlanets = new ArrayList<TileEntityEyeOfHarmony.PlanetSpec>();
    private float starSize = 0.4f;

    /**
     * The USS virtual orbit clock in machine ticks and the world tick at which the clock was sampled are stored here. A
     * value of 0 selects the world clock as the fallback. The same pair is used by the star render tile entity, so ship
     * hover math and planet orbits run on one clock.
     */
    private long ussOrbitTime = 0;
    private long ussSyncedWorldTime = 0;

    // Revealed ripple positions from the Explorer pass are [x, y, z] in fleet-anchor blocks. The client renders each as
    // a pulsating dark-blue transparent triangle. Only revealed ripples are included.
    private final List<float[]> revealedRipples = new ArrayList<float[]>();

    // The infrastructure-builder pass ripple-scale shells are [x, y, z, count, capacity] in fleet-anchor blocks. The
    // client renders each as a small gray or dark-purple triangle shell at a fill of count/capacity. Only revealed
    // ripples with built shells are included.
    private final List<float[]> rippleInfraShells = new ArrayList<float[]>();

    // The system gateways are [x, y, z] in fleet-anchor blocks, one per locked-on gateway machine. The client renders
    // each as the space-dome gateway, always, even with an empty fleet.
    private final List<int[]> gateways = new ArrayList<int[]>();

    // Voidbase Phase D construction sites and standing bases are rendered from this same anchor.
    private final List<NBTTagCompound> baseSites = new ArrayList<NBTTagCompound>();
    private final List<NBTTagCompound> bases = new ArrayList<NBTTagCompound>();

    // Ship-to-ship cargo transfers use SEND and TAKE. Each entry pairs the executing and target ship uuids for the
    // client gray transfer beams.
    private final List<NBTTagCompound> transfers = new ArrayList<NBTTagCompound>();

    private AxisAlignedBB boundingBox;

    @Override
    public double getMaxRenderDistanceSquared() {
        return Double.MAX_VALUE;
    }

    /** The hologram remains active when the anchor block is off-screen because the ships render elsewhere. */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        if (boundingBox == null) {
            boundingBox = AxisAlignedBB.getBoundingBox(
                xCoord - RENDER_RADIUS,
                yCoord - RENDER_RADIUS,
                zCoord - RENDER_RADIUS,
                xCoord + RENDER_RADIUS + 1,
                yCoord + RENDER_RADIUS + 1,
                zCoord + RENDER_RADIUS + 1);
        }
        return boundingBox;
    }

    /**
     * @return the fleet entries in slot order, each with payload, state, and gateway or hover relative data
     */
    public List<NBTTagCompound> getShips() {
        return Collections.unmodifiableList(ships);
    }

    /**
     * The ship blueprint is read from the entry and cached for the current fleet packet.
     *
     * @return the blueprint
     */
    public VoidcraftBlueprint getShipBlueprint(NBTTagCompound entry) {
        return blueprint(entry, shipBlueprintCache, false);
    }

    /**
     * The base blueprint is read from the entry and cached for the current fleet packet.
     *
     * @return the base blueprint
     */
    public VoidcraftBlueprint getBaseBlueprint(NBTTagCompound entry) {
        return blueprint(entry, baseBlueprintCache, true);
    }

    private static VoidcraftBlueprint blueprint(NBTTagCompound entry, Map<NBTTagCompound, VoidcraftBlueprint> cache,
        boolean base) {
        if (entry == null) {
            return null;
        }
        if (cache.containsKey(entry)) {
            return cache.get(entry);
        }
        NBTTagCompound payload = entry.getCompoundTag(TAG_ENTRY_PAYLOAD);
        if (payload == null) {
            cache.put(entry, null);
            return null;
        }
        VoidcraftBlueprint blueprint = base ? VoidcraftNbt.readBase(payload) : VoidcraftNbt.read(payload);
        cache.put(entry, blueprint);
        return blueprint;
    }

    /**
     * The whole fleet is replaced when the MTE rebuilds the entry list on every launch, completion, or state change.
     */
    public void setShips(List<NBTTagCompound> entries) {
        ships.clear();
        shipBlueprintCache.clear();
        if (entries != null) {
            for (NBTTagCompound entry : entries) {
                ships.add(entry);
            }
        }
    }

    public int getShipCount() {
        return ships.size();
    }

    /**
     * The system is installed for the fleet through pass 7, with planet specs in star-block coordinates and the
     * rendered star size. The same specs are used by the star render tile entity. The client uses both to resolve
     * mission targets to live planet positions, so ships hover exactly above the rendered bodies.
     */
    public void setSystem(List<TileEntityEyeOfHarmony.PlanetSpec> specs, float starSize) {
        systemPlanets.clear();
        if (specs != null) {
            for (TileEntityEyeOfHarmony.PlanetSpec spec : specs) {
                if (spec != null) {
                    systemPlanets.add(spec);
                }
            }
        }
        this.starSize = starSize > 0 ? starSize : 0.4f;
    }

    /** @return the system planet specs in star-block coordinates, in system order */
    public List<TileEntityEyeOfHarmony.PlanetSpec> getSystemPlanets() {
        return Collections.unmodifiableList(systemPlanets);
    }

    /** @return the star size in render coordinates, with the same orbit radius formula as the star tile entity */
    public float getStarSize() {
        return starSize;
    }

    /**
     * The USS orbit clock uses the world clock as a fallback at 0.
     *
     * @return the orbit clock
     */
    public long getUssOrbitTime() {
        return ussOrbitTime;
    }

    /** @return the world tick at which the virtual orbit clock was last sampled, or 0 when unset */
    public long getUssSyncedWorldTime() {
        return ussSyncedWorldTime;
    }

    /**
     * The USS virtual orbit clock pair is installed here. A 0/0 pair clears the clock and restores the legacy
     * world-time
     * clock.
     */
    public void setUssOrbitTime(long orbitTime, long syncedWorldTime) {
        this.ussOrbitTime = orbitTime;
        this.ussSyncedWorldTime = syncedWorldTime;
    }

    /**
     * Install the revealed spacetime-ripple positions (the Explorer pass). Each entry is {@code [x, y, z]} in
     * fleet-anchor blocks. The client renders each as a pulsating dark-blue transparent triangle.
     */
    public void setRevealedRipples(List<float[]> ripples) {
        revealedRipples.clear();
        if (ripples != null) {
            for (float[] r : ripples) {
                if (r != null && r.length == 3) {
                    revealedRipples.add(r);
                }
            }
        }
    }

    /**
     * @return the revealed ripple positions in fleet-anchor blocks, in reveal order
     */
    public List<float[]> getRevealedRipples() {
        return Collections.unmodifiableList(revealedRipples);
    }

    /**
     * Install the ripple-scale infrastructure shells (the infrastructure-builder pass). Each entry is
     * {@code [x, y, z, count, capacity]} in fleet-anchor blocks. The client renders each as a small triangle shell at a
     * fill of count/capacity.
     */
    public void setRippleInfraShells(List<float[]> shells) {
        rippleInfraShells.clear();
        if (shells != null) {
            for (float[] s : shells) {
                if (s != null && s.length == 5) {
                    rippleInfraShells.add(s);
                }
            }
        }
    }

    /**
     * @return the ripple-scale infrastructure shells in fleet-anchor blocks, in field order
     */
    public List<float[]> getRippleInfraShells() {
        return Collections.unmodifiableList(rippleInfraShells);
    }

    /**
     * Replace the whole system-gateway list (the MTE re-registers on every launch-target scan and prunes destroyed
     * gateways). Each entry: {@code [x, y, z]} in fleet-anchor blocks.
     */
    public void setGateways(List<int[]> rels) {
        gateways.clear();
        if (rels != null) {
            for (int[] rel : rels) {
                if (rel != null && rel.length == 3) {
                    gateways.add(rel);
                }
            }
        }
    }

    /** @return the system gateway positions in fleet-anchor blocks */
    public List<int[]> getGateways() {
        return Collections.unmodifiableList(gateways);
    }

    /**
     * Replace the whole construction-site list (the MTE rebuilds the entries on every site create/fill/complete). Each
     * entry: the anchor target (ship-entry protocol) + {@link #TAG_SITE_PROGRESS} + {@link #TAG_SITE_DIMS}.
     */
    public void setBaseSites(List<NBTTagCompound> entries) {
        baseSites.clear();
        if (entries != null) {
            for (NBTTagCompound entry : entries) {
                if (entry != null) {
                    baseSites.add(entry);
                }
            }
        }
    }

    /** @return the entries for construction sites */
    public List<NBTTagCompound> getBaseSites() {
        return Collections.unmodifiableList(baseSites);
    }

    /**
     * Replace the whole standing-base list (the MTE rebuilds the entries on every spawn/discard/integrity change and on
     * a mining-leg start/end). Each entry: the anchor target (ship-entry protocol) + {@link #TAG_ENTRY_PAYLOAD} + the
     * integrity pair ({@link #TAG_BASE_INTEGRITY} / {@link #TAG_BASE_INTEGRITY_MAX}) + the seed ({@link
     * #TAG_BASE_SEED}) + the mining-leg id ({@link #TAG_BASE_MINING_LEG}).
     */
    public void setBases(List<NBTTagCompound> entries) {
        bases.clear();
        baseBlueprintCache.clear();
        if (entries != null) {
            for (NBTTagCompound entry : entries) {
                if (entry != null) {
                    bases.add(entry);
                }
            }
        }
    }

    /** @return the standing bases as entries */
    public List<NBTTagCompound> getBases() {
        return Collections.unmodifiableList(bases);
    }

    /**
     * The whole transfer list is replaced when the MTE rebuilds the list on every transfer start or end. Each entry has
     * a source ship uuid through {@link #TAG_TRANSFER_SOURCE} and a target ship uuid through
     * {@link #TAG_TRANSFER_TARGET}.
     */
    public void setTransfers(List<NBTTagCompound> entries) {
        transfers.clear();
        if (entries != null) {
            for (NBTTagCompound entry : entries) {
                if (entry != null) {
                    transfers.add(entry);
                }
            }
        }
    }

    /** @return the entries for in-flight transfers, with source and target uuids */
    public List<NBTTagCompound> getTransfers() {
        return Collections.unmodifiableList(transfers);
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        NBTTagList list = new NBTTagList();
        for (NBTTagCompound entry : ships) {
            list.appendTag(entry);
        }
        compound.setTag(TAG_FLEET, list);
        // The system uses pass 7 with the same spec format persisted by the star render tile entity.
        NBTTagList planets = new NBTTagList();
        for (TileEntityEyeOfHarmony.PlanetSpec spec : systemPlanets) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setString("tex", spec.texture);
            tag.setFloat("distance", spec.distance);
            tag.setFloat("scale", spec.scale);
            tag.setFloat("orbitSpeed", spec.orbitSpeed);
            tag.setFloat("rotationSpeed", spec.rotationSpeed);
            tag.setFloat("xAngle", spec.xAngle);
            tag.setFloat("zAngle", spec.zAngle);
            if (spec.color != 0) {
                tag.setInteger("color", spec.color);
            }
            if (spec.ringTexture != null && !spec.ringTexture.isEmpty()) {
                tag.setString("ring", spec.ringTexture);
            }
            planets.appendTag(tag);
        }
        compound.setTag(TAG_SYSTEM_PLANETS, planets);
        compound.setFloat(TAG_STAR_SIZE, starSize);
        // The USS virtual orbit clock uses the legacy world-time clock when the value is unset.
        if (ussOrbitTime > 0) {
            compound.setLong(TAG_ORBIT_TIME, ussOrbitTime);
            compound.setLong(TAG_ORBIT_SYNC, ussSyncedWorldTime);
        }
        // Revealed ripple positions are stored by the Explorer pass as one compound per [x, y, z].
        if (!revealedRipples.isEmpty()) {
            NBTTagList rippleList = new NBTTagList();
            for (float[] r : revealedRipples) {
                NBTTagCompound entry = new NBTTagCompound();
                entry.setFloat("x", r[0]);
                entry.setFloat("y", r[1]);
                entry.setFloat("z", r[2]);
                rippleList.appendTag(entry);
            }
            compound.setTag(TAG_RIPPLES, rippleList);
        }
        // The infrastructure-builder pass stores ripple-scale shells as one compound per [x, y, z, count, capacity].
        if (!rippleInfraShells.isEmpty()) {
            NBTTagList infraList = new NBTTagList();
            for (float[] s : rippleInfraShells) {
                NBTTagCompound entry = new NBTTagCompound();
                entry.setFloat("x", s[0]);
                entry.setFloat("y", s[1]);
                entry.setFloat("z", s[2]);
                entry.setLong("count", (long) s[3]);
                entry.setLong("cap", (long) s[4]);
                infraList.appendTag(entry);
            }
            compound.setTag(TAG_RIPPLE_INFRA, infraList);
        }
        // The system gateways use one compound per [x, y, z] in fleet-anchor blocks and always ride with the system
        // data so the gateways render even with an empty fleet.
        if (!gateways.isEmpty()) {
            NBTTagList gwList = new NBTTagList();
            for (int[] gw : gateways) {
                NBTTagCompound entry = new NBTTagCompound();
                entry.setInteger("x", gw[0]);
                entry.setInteger("y", gw[1]);
                entry.setInteger("z", gw[2]);
                gwList.appendTag(entry);
            }
            compound.setTag(TAG_GATEWAYS, gwList);
        }
        // Voidbase Phase D stores construction sites and standing bases when entries are present.
        if (!baseSites.isEmpty()) {
            NBTTagList siteList = new NBTTagList();
            for (NBTTagCompound entry : baseSites) {
                siteList.appendTag(entry);
            }
            compound.setTag(TAG_SITES, siteList);
        }
        if (!bases.isEmpty()) {
            NBTTagList baseList = new NBTTagList();
            for (NBTTagCompound entry : bases) {
                baseList.appendTag(entry);
            }
            compound.setTag(TAG_BASES, baseList);
        }
        if (!transfers.isEmpty()) {
            NBTTagList transferList = new NBTTagList();
            for (NBTTagCompound entry : transfers) {
                transferList.appendTag(entry);
            }
            compound.setTag(TAG_TRANSFERS, transferList);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        shipBlueprintCache.clear();
        baseBlueprintCache.clear();
        ships.clear();
        NBTTagList list = compound.getTagList(TAG_FLEET, 10);
        for (int i = 0; i < list.tagCount(); i++) {
            ships.add(list.getCompoundTagAt(i));
        }
        systemPlanets.clear();
        NBTTagList planets = compound.getTagList(TAG_SYSTEM_PLANETS, 10);
        for (int i = 0; i < planets.tagCount(); i++) {
            NBTTagCompound tag = planets.getCompoundTagAt(i);
            if (tag == null) {
                continue;
            }
            systemPlanets.add(
                new TileEntityEyeOfHarmony.PlanetSpec(
                    tag.getString("tex"),
                    tag.getFloat("distance"),
                    tag.getFloat("scale"),
                    tag.getFloat("orbitSpeed"),
                    tag.getFloat("rotationSpeed"),
                    tag.getFloat("xAngle"),
                    tag.getFloat("zAngle"),
                    tag.hasKey("color") ? tag.getInteger("color") : 0,
                    tag.hasKey("ring") ? tag.getString("ring") : ""));
        }
        starSize = compound.hasKey(TAG_STAR_SIZE) ? compound.getFloat(TAG_STAR_SIZE) : 0.4f;
        if (starSize <= 0) {
            starSize = 0.4f;
        }
        // The USS virtual orbit clock is restored when present and cleared when a stale value arrives with legacy or
        // cold-USS NBT over the description-packet wire.
        if (compound.hasKey(TAG_ORBIT_TIME)) {
            setUssOrbitTime(compound.getLong(TAG_ORBIT_TIME), compound.getLong(TAG_ORBIT_SYNC));
        } else if (ussOrbitTime > 0) {
            setUssOrbitTime(0, 0);
        }
        // The Explorer pass: the revealed ripple positions.
        revealedRipples.clear();
        NBTTagList ripples = compound.getTagList(TAG_RIPPLES, 10);
        for (int i = 0; i < ripples.tagCount(); i++) {
            NBTTagCompound tag = ripples.getCompoundTagAt(i);
            if (tag == null) {
                continue;
            }
            revealedRipples.add(new float[] { tag.getFloat("x"), tag.getFloat("y"), tag.getFloat("z") });
        }
        // The infrastructure-builder pass clears the ripple-scale shell list when a legacy or no-shell NBT arrives over
        // the description-packet wire.
        rippleInfraShells.clear();
        NBTTagList infra = compound.getTagList(TAG_RIPPLE_INFRA, 10);
        for (int i = 0; i < infra.tagCount(); i++) {
            NBTTagCompound tag = infra.getCompoundTagAt(i);
            if (tag == null) {
                continue;
            }
            rippleInfraShells.add(
                new float[] { tag.getFloat("x"), tag.getFloat("y"), tag.getFloat("z"), (float) tag.getLong("count"),
                    (float) tag.getLong("cap") });
        }
        // The system gateways are cleared when the tag is absent.
        gateways.clear();
        NBTTagList gwList = compound.getTagList(TAG_GATEWAYS, 10);
        for (int i = 0; i < gwList.tagCount(); i++) {
            NBTTagCompound tag = gwList.getCompoundTagAt(i);
            if (tag == null) {
                continue;
            }
            gateways.add(new int[] { tag.getInteger("x"), tag.getInteger("y"), tag.getInteger("z") });
        }
        // Voidbase Phase D construction sites and standing bases are cleared when tags are absent.
        baseSites.clear();
        NBTTagList siteList = compound.getTagList(TAG_SITES, 10);
        for (int i = 0; i < siteList.tagCount(); i++) {
            baseSites.add(siteList.getCompoundTagAt(i));
        }
        bases.clear();
        NBTTagList baseList = compound.getTagList(TAG_BASES, 10);
        for (int i = 0; i < baseList.tagCount(); i++) {
            bases.add(baseList.getCompoundTagAt(i));
        }
        transfers.clear();
        NBTTagList transferList = compound.getTagList(TAG_TRANSFERS, 10);
        for (int i = 0; i < transferList.tagCount(); i++) {
            transfers.add(transferList.getCompoundTagAt(i));
        }
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound nbt = new NBTTagCompound();
        writeToNBT(nbt);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 1, nbt);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        readFromNBT(pkt.func_148857_g());
    }

    /**
     * The current fleet is pushed to nearby players.
     *
     * <p>
     * Minecraft 1.7.10 uses {@link TileEntity#updateEntity()} as the per-tick hook. GT uses the same hook as the
     * machine tick through {@code CommonBaseMetaTileEntity#updateEntity}. The sync entry point is
     * {@link net.minecraft.world.World#markBlockForUpdate}. The description packet is sent by this method to players
     * around the position through the same recipe as GT {@code issueTileUpdate}. Calling {@code updateEntity()} here
     * would leave the client tile entity unchanged until chunk reload.
     */
    public void syncToClient() {
        if (worldObj != null && !worldObj.isRemote) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }
}
