package tectech.voidcraft.uss;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.util.GTUtility;
import tectech.voidcraft.VoidcraftLog;
import tectech.voidcraft.item.ItemVoidcraft;
import tectech.voidcraft.machine.MTEVoidcraftGateway;
import tectech.voidcraft.machine.MTEVoidcraftStorageBay;
import tectech.voidcraft.ship.VoidcraftBlueprint;
import tectech.voidcraft.ship.VoidcraftNbt;

/**
 * The fleet in the system: launching ships, the per-tick ship loop (integrity, pilots, state pushes), the pilots'
 * game seams (targets, leg times, work yields, shared variables), mission completion and losses, and the Voidbase
 * construction sites and stations.
 *
 * <p>
 * Split out of {@link MTEUnstableSolarSystem} (it owns the machine state; this class holds the behaviour and reads and
 * writes that state through {@link #m}).
 */
final class USSFleet {

    /** The machine this belongs to. */
    final MTEUnstableSolarSystem m;

    USSFleet(MTEUnstableSolarSystem m) {
        this.m = m;
    }

    /** @return the construction site at the given anchor, or null when there is no site there yet. */
    public USSBaseSite getBaseSite(USSBaseAnchor anchor) {
        if (anchor == null) {
            return null;
        }
        for (USSBaseSite site : m.baseSites) {
            if (site.anchor()
                .equals(anchor)) {
                return site;
            }
        }
        return null;
    }

    /**
     * Create (or reuse) the construction site at the anchor from the mission blueprint's parts needs (one site
     * per anchor). The site carries the FULL requirement — the CONSTRUCT leg credits it part by part from the
     * constructor's hold.
     *
     * @return the site (freshly created, or the existing one)
     */
    public USSBaseSite createOrGetBaseSite(USSBaseAnchor anchor, VoidcraftBlueprint blueprint, String name) {
        USSBaseSite site = getBaseSite(anchor);
        if (site != null) {
            return site;
        }
        site = USSBaseSite.create(anchor, name, blueprint, System.currentTimeMillis());
        m.baseSites.add(site);
        m.renderSync.syncFleetRenderBlock();
        return site;
    }

    /** Remove a completed site (the base spawned in its place). */
    public void completeBaseSite(USSBaseAnchor anchor) {
        m.baseSites.removeIf(
            site -> site.anchor()
                .equals(anchor));
        m.renderSync.syncFleetRenderBlock();
    }

    /** @return the base standing at the given anchor (one base per anchor), or null. */
    public VoidcraftActiveShip getBase(USSBaseAnchor anchor) {
        if (anchor == null) {
            return null;
        }
        for (VoidcraftActiveShip entity : m.activeShips) {
            if (entity.getAnchor() != null && entity.getAnchor()
                .equals(anchor)) {
                return entity;
            }
        }
        return null;
    }

    /**
     * Join a completed Voidbase to the fleet at its anchor: the unified entity (anchor set, speed 0) enters
     * {@link #activeShips} — the fleet cap counts it — with a pilot running its station program (the digitized
     * controller program), and its construction site is removed. No-op when a base already stands there or the
     * fleet is full.
     *
     * @param entity the base entity (created via {@link VoidcraftActiveShip#spawnBase})
     */
    public void spawnBase(VoidcraftActiveShip entity) {
        if (entity == null || entity.getAnchor() == null
            || getBase(entity.getAnchor()) != null
            || m.activeShips.size() >= USSConstants.MAX_SHIPS_PER_USS) {
            return;
        }
        int slot = m.activeShips.size();
        m.activeShips.add(entity);
        NBTTagCompound payload = entity.getPayload();
        NBTTagList list = (payload != null && payload.hasKey(VoidcraftNbt.TAG_PROGRAM))
            ? payload.getTagList(VoidcraftNbt.TAG_PROGRAM, 10)
            : null;
        m.pilots.add(USSShipPilot.create(entity, USSProgram.readFromNBT(list), m, entity.getSeed()));
        m.lastPushedShipStates[slot] = -1;
        m.lastPushedLegIds[slot] = -1;
        // The site's infrastructure cargo (the Dyson Swarm pass) moves into the finished base's hold (clamped by
        // the hold's capacity) before the site is completed away.
        injectSiteCargo(entity);
        completeBaseSite(entity.getAnchor());
        try {
            VoidcraftLog.info(
                MTEUnstableSolarSystem.LOGGER,
                "[Voidcraft] VOIDBASE {} commissioned at {} — station joined the fleet",
                entity.getName(),
                entity.getAnchor());
        } catch (Throwable ignored) {}
        m.renderSync.syncFleetRenderBlock();
    }

    /**
     * Launch a mission with the given ship payload (called by the {@code MTEVoidcraftGateway} after validating the
     * ship).
     *
     * <p>
     * Programming framework (Phase C): the ship no longer gets a mission TARGET at launch — it gets a PILOT that
     * runs the ship's PROGRAM (the controller's instruction list, carried in the payload's
     * {@code vc_program} tag). The ship starts HOLDING at its launch origin (the gateway, in fleet-anchor
     * coordinates) and moves only when its program tells it to. A ship without a program holds forever (the
     * program UI is the next pass).
     *
     * @param payload    the ship payload — the item's tag compound (blueprint + denormalized stats, vc_* keys at its
     *                   top level, + the optional vc_program), as written by the Assembler and read back by
     *                   {@code VoidcraftNbt}
     * @param gatewayPos gateway world position (the OUTBOUND/RETURNING endpoint + the surviving ship's
     *                   re-emission target) — carried by the SHIP, so each mission routes back to its own launcher
     * @param bayPos     storage-bay world position (the cargo delivery target) — carried by the SHIP
     * @return true when the ship is in flight; false when the USS rejects the launch (cold star, full, or invalid
     *         payload)
     */
    public boolean launchShip(NBTTagCompound payload, int[] gatewayPos, int[] bayPos) {
        return launchShip(payload, gatewayPos, bayPos, 1);
    }

    /**
     * Launch a ship through a gateway that gives it a transit boost (a ship with room to spare in the gateway's
     * opening enters and leaves the system faster, see {@code GatewayLayout.transitBoost}).
     *
     * @param transitBoost the speed multiplier of the legs entering and leaving the system (&gt;= 1)
     */
    public boolean launchShip(NBTTagCompound payload, int[] gatewayPos, int[] bayPos, int transitBoost) {
        if (!m.canAcceptLaunch()) {
            return false;
        }
        if (payload == null || VoidcraftNbt.read(payload) == null) {
            return false;
        }
        String uuid = payload.hasKey(VoidcraftNbt.TAG_UUID) ? payload.getString(VoidcraftNbt.TAG_UUID) : "voidcraft";
        String name = payload.hasKey(VoidcraftNbt.TAG_NAME) ? payload.getString(VoidcraftNbt.TAG_NAME) : uuid;
        // The Light Sail's speed scales with the star's brightness (fixed for the system's life).
        double speed = USSConstants.effectiveSpeed(
            VoidcraftNbt.readDouble(payload, VoidcraftNbt.TAG_SPEED),
            VoidcraftNbt.readInt(payload, VoidcraftNbt.TAG_ENGINE),
            m.uss.getStarType());
        long mining = VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_MINING);
        // The integrity time limit (user design): the ship enters the USS at its MAXIMUM (the blueprint's total)
        // and it counts down 1 per second until it is either gone (lost) or back (survived).
        long integrity = VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_INTEGRITY);
        int slot = m.activeShips.size();
        // Pass 5.1: a fresh per-launch identity seed — duplicated ship items share the item UUID, so the client's
        // per-ship animation phases + swarm spread must be keyed on m (unique per flight), not the UUID.
        int seed = new Random().nextInt();
        // Phase C: the launch origin — the gateway in fleet-anchor coordinates (the same rel() the client's
        // TAG_ENTRY_GW_REL uses, so the client draws the fresh ship exactly where the server has it). A null
        // gateway (defensive) degrades to the anchor itself.
        IGregTechTileEntity base = m.getBaseMetaTileEntity();
        int[] anchor = (base != null) ? m.shipAnchorPos(base) : new int[] { 0, 0, 0 };
        int[] gatewayWorld = (gatewayPos != null) ? gatewayPos : anchor;
        int[] gwRel = MTEUnstableSolarSystem.rel(anchor, gatewayWorld);
        USSPosition origin = USSPosition.of(gwRel[0], gwRel[1], gwRel[2]);
        VoidcraftActiveShip ship = VoidcraftActiveShip
            .launch(uuid, name, speed, mining, payload, gatewayPos, bayPos, seed, origin);
        ship.setTransitBoost(transitBoost);
        // Phase C: the ship's program (the controller's instruction list) + the pilot that runs it. A corrupt
        // program degrades to an empty one (the ship HOLDS at the origin — never a half-run).
        NBTTagList programTag = payload.hasKey(VoidcraftNbt.TAG_PROGRAM)
            ? payload.getTagList(VoidcraftNbt.TAG_PROGRAM, 10)
            : null;
        USSProgram program = USSProgram.readFromNBT(programTag);
        USSShipPilot pilot = USSShipPilot.create(ship, program, m, seed);
        m.activeShips.add(ship);
        m.pilots.add(pilot);
        // Pass 26 (user: "add logging for the different missions and movements, that displays the calculated times
        // and progress"): one line at launch with the ship's identity and its program — the leg durations are
        // calculated per leg by the pilot (the legs no longer exist at launch; they are the program's).
        try {
            int instructions = program == null ? 0 : program.nodeCount();
            VoidcraftLog.info(
                MTEUnstableSolarSystem.LOGGER,
                "[Voidcraft] LAUNCH {} — origin={} blocks, speed={}, program={} instruction(s), "
                    + "integrity time limit={}s",
                name,
                String.format("%.3f", origin.x()) + ","
                    + String.format("%.3f", origin.y())
                    + ","
                    + String.format("%.3f", origin.z()),
                String.format("%.3f", speed),
                instructions,
                integrity);
        } catch (Throwable ignored) {}
        m.lastPushedShipStates[slot] = -1;
        m.lastPushedLegIds[slot] = -1;
        m.renderSync.syncFleetRenderBlock(); // Phase 4 pass 5: the whole fleet (now including m ship) goes into ONE
                                             // anchor block
        return true;
    }

    /**
     * Advance every fleet entity one tick (called from {@link #onPostTick} while the star is ignited): the
     * in-flight ships AND the anchored Voidbases (one loop — the base's pilot runs its station program, its
     * position is re-derived from the live anchor). Entities that end this tick — COMPLETED (a ship's program
     * HOME leg just finished; a base never completes) or LOST (integrity reached 0) — are finished AFTER the
     * tick loop, in one index-safe reverse pass (completed → {@link #completeShip}, lost → {@link #loseShip}).
     *
     * <p>
     * Programming framework (Phase C): the loop is a PILOT loop — each pilot ticks its entity (the energy
     * buffer, the leg countdown, the program executor) and reports when a HOME leg completes (the mission is
     * over — {@link #completeShip} delivers). The work leg's yield (cargo / the Explorer reveal) is applied by
     * the pilot exactly once, through {@link #onWorkComplete}.
     *
     * <p>
     * Integrity time limit (user design): every entity's integrity drops per second
     * ({@link VoidcraftActiveShip#tickIntegrity(int)}) — at the base rate of 1/s, or the star-type-tuned rate
     * while the entity's hover body is the star (the star-proximity penalty,
     * {@link USSConstants#starIntegrityLossPerSecond(USSStarType)}) — an entity that hits 0 is removed
     * immediately and its cargo is discarded (a base is decommissioned).
     *
     * @param ship the fleet entity
     * @return true when the entity's hover body is the star: a base anchored to the star, or a ship whose
     *         resolved MOVE target is the star (the pilot's hover-body descriptor {@code -1}) and that has left
     *         the launch origin (a leg has started).
     */
    boolean hoverBodyIsStar(VoidcraftActiveShip ship) {
        if (ship.isBase()) {
            return ship.getAnchor() != null && ship.getAnchor()
                .isStar();
        }
        return ship.getTargetPlanet() == -1 && ship.getLegId() > 0;
    }

    void tickShips() {
        if (!m.activeShips.isEmpty()) {
            // Progress heartbeat pace: the counter advances once per machine tick and the heartbeat is the tick
            // on which it reaches PROGRESS_LOG_INTERVAL (deterministic — no world-clock dependency).
            m.progressLogTicks++;
            boolean progressTick = m.progressLogTicks >= MTEUnstableSolarSystem.PROGRESS_LOG_INTERVAL;
            if (progressTick) {
                m.progressLogTicks = 0L;
            }
            List<Integer> completed = new ArrayList<>();
            List<Integer> lost = new ArrayList<>();
            // The power environment every ship's generation scales with: the star's brightness (solar), the Dyson
            // Swarm's fill (receivers) and the star's compact-remnant factor (Hawking collectors).
            double starlight = USSConstants.starlightFactor(m.uss.getStarType());
            double remnant = USSConstants.remnantFactor(m.uss.getStarType());
            long swarmCapacity = m.starSatelliteCapacity();
            double dysonFill = swarmCapacity > 0L ? (double) m.starSatelliteCount() / (double) swarmCapacity : 0.0;
            for (int slot = 0; slot < m.activeShips.size(); slot++) {
                VoidcraftActiveShip ship = m.activeShips.get(slot);
                ship.setPowerEnvironment(starlight, dysonFill, remnant);
                // The integrity time limit: 1 per second while the entity's hover body is NOT the star, and the
                // star-type-tuned rate (USSConstants.starIntegrityLossPerSecond) while it IS — hovering around the
                // star corrodes the hull faster (the entity counts its own ticks — even while HOLDING). At 0 the
                // entity is LOST: removed below, its cargo discarded (no delivery, no drop, no re-emission).
                int integrityLoss = hoverBodyIsStar(ship) ? USSConstants.starIntegrityLossPerSecond(m.uss.getStarType())
                    : 1;
                if (ship.tickIntegrity(integrityLoss)) {
                    lost.add(slot);
                    continue;
                }
                // An anchored Voidbase stands at its anchor's hover point, re-derived from the live anchor each
                // tick (on a planet anchor the station orbits the planet, which itself orbits the star).
                if (ship.isBase()) {
                    USSPosition hover = anchorHoverPoint(ship.getAnchor());
                    if (hover != null) {
                        ship.setPosition(hover);
                    }
                    // A station anchored to the star runs its Satellite Rail Launchers: Power Satellites leave the
                    // base's hold for the star's Dyson Swarm (the infrastructure pass). A station anchored to
                    // the star OR a ripple runs its infrastructure builders: the base's builder components
                    // join structure units of their type on the anchor target (the infrastructure-builder pass).
                    if (ship.getAnchor() != null && (ship.getAnchor()
                        .isStar()
                        || ship.getAnchor()
                            .isRipple())) {
                        if (ship.getAnchor()
                            .isStar()) {
                            m.infrastructure.tickSatelliteLauncher(ship);
                        }
                        m.infrastructure.tickInfrastructureBuilder(ship);
                    }
                }
                USSShipPilot pilot = m.pilots.get(slot);
                if (pilot.tick()) {
                    // HOME leg complete — the mission is over (delivery + re-emission below).
                    completed.add(slot);
                    continue;
                }
                // Mark the fleet dirty when a ship's state OR leg id changes — pushed ONCE per tick at the end (no
                // per-tick packets, and one full-fleet push instead of one per ship — Phase 4 pass 5). The leg id
                // (Phase C) makes consecutive legs of the SAME state (MOVE → MOVE) animate from their own start.
                int stateId = ship.getState()
                    .getId();
                int legId = ship.getLegId();
                if (m.lastPushedShipStates[slot] != stateId || m.lastPushedLegIds[slot] != legId) {
                    // Diagnostic (pass 7): one line per state transition. If a ship appears to "turn back without
                    // mining", the server's truth is right here — OUTBOUND → MINING → RETURNING in order, with the
                    // MINING leg's duration in ticks (a long gap before RETURNING = the mission logic ran
                    // correctly).
                    try {
                        VoidcraftLog.info(
                            MTEUnstableSolarSystem.LOGGER,
                            "[Voidcraft] {} mission: {} ({} ticks left, target={})",
                            ship.getName(),
                            ship.getState()
                                .name(),
                            ship.getTicksRemaining(),
                            ship.getTargetPlanet());
                    } catch (Throwable ignored) {}
                    m.lastPushedShipStates[slot] = stateId;
                    m.lastPushedLegIds[slot] = legId;
                    m.fleetDirty = true;
                }
                // A periodic progress heartbeat — once per PROGRESS_LOG_INTERVAL machine ticks (the counter
                // advanced at the top of m method), one line per in-flight ship showing the current leg and
                // its PROGRESS fraction (the ship's ticks-remaining against the leg's total calculated
                // duration), so the movement's progress is visible in the game log. The state-transition log
                // above already prints the leg's total (its "ticks left" at the transition); m adds the
                // running progress in between.
                if (progressTick) {
                    try {
                        long legTotal = ship.getLegTotal();
                        double progress = legTotal > 0 ? (1.0 - (double) ship.getTicksRemaining() / (double) legTotal)
                            : 1.0;
                        VoidcraftLog.info(
                            MTEUnstableSolarSystem.LOGGER,
                            "[Voidcraft] PROGRESS {} — {} {}% ({} ticks left of {})",
                            ship.getName(),
                            ship.getState()
                                .name(),
                            String.format("%.0f", progress * 100.0),
                            ship.getTicksRemaining(),
                            legTotal);
                    } catch (Throwable ignored) {}
                }
            }
            // Resolve the tick's endings (completions + losses) in ONE index-safe reverse pass — a ship cannot
            // be both (a lost ship is skipped before the pilot tick), but the two slot lists must not shift
            // each other's indices as the lists are mutated.
            List<Integer> ending = new ArrayList<>(completed);
            for (Integer s : lost) {
                if (!ending.contains(s)) {
                    ending.add(s);
                }
            }
            ending.sort(java.util.Collections.reverseOrder());
            for (int slot : ending) {
                if (completed.contains(slot)) {
                    completeShip(slot);
                } else {
                    loseShip(slot);
                }
            }
            if (m.fleetDirty || !completed.isEmpty() || !lost.isEmpty()) {
                m.renderSync.syncFleetRenderBlock(); // one push for every state change + ending of m tick
            }
        } else {
            m.progressLogTicks = 0L;
        }
        // Resync the fleet anchor when the render-visible fleet state changed (integrity decay or repair, a
        // site advancing, a gateway registering or being destroyed) — prune dead gateways first so the
        // signature reflects their removal.
        IGregTechTileEntity mteBase = m.getBaseMetaTileEntity();
        if (mteBase != null) {
            m.modules.pruneGateways(m.shipAnchorPos(mteBase));
        }
        if (m.renderSync.fleetRenderSignature() != m.lastFleetRenderSignature) {
            m.renderSync.syncFleetRenderBlock();
        }
    }

    /**
     * Fleet entity LOST (the integrity time limit hit 0): it is removed from the USS and its cargo is
     * DISCARDED — no delivery to the bay, no drop at the USS, no re-emission. The fleet anchor is resynced by
     * the CALLER (one push for the whole fleet).
     */
    void loseShip(int slot) {
        if (slot < 0 || slot >= m.activeShips.size()) {
            return;
        }
        VoidcraftActiveShip lostShip = m.activeShips.get(slot);
        m.activeShips.remove(slot);
        if (slot < m.pilots.size()) {
            m.pilots.remove(slot);
        }
        m.stabilizes.remove(lostShip.getFlightId());
        m.lastPushedShipStates[slot] = -1;
        m.lastPushedLegIds[slot] = -1;
        try {
            if (lostShip.isBase()) {
                VoidcraftLog.info(
                    MTEUnstableSolarSystem.LOGGER,
                    "[Voidcraft] VOIDBASE {} decommissioned at {} — integrity reached 0, base removed",
                    lostShip.getName(),
                    lostShip.getAnchor());
            } else {
                VoidcraftLog.info(
                    MTEUnstableSolarSystem.LOGGER,
                    "[Voidcraft] LOST {} (slot {}) — integrity reached 0: ship removed, cargo discarded",
                    lostShip.getName(),
                    slot);
            }
        } catch (Throwable ignored) {}
    }

    /**
     * Whether the given mission is a Voidbase construction mission (the gateway set the flag at launch after
     * writing the blueprint data into the ship's payload). Such a ship produces no WORK-leg cargo —
     * its parts are drawn from the hold in flight by the CONSTRUCT leg (create-or-fill the site at the anchor).
     */
    boolean isVoidbaseMission(VoidcraftActiveShip ship) {
        if (ship == null || ship.getPayload() == null) {
            return false;
        }
        NBTTagCompound payload = ship.getPayload();
        return payload.getBoolean(VoidcraftNbt.TAG_BUILD_MISSION);
    }

    /**
     * A completed MINER work leg: the ship mines its target planet's registered ores (weighed by their weights,
     * each capped by the planet's remaining reserve) into its hold. The planet's reserve is reduced only by what the
     * hold actually took — a full hold leaves the ore in the planet (see {@link USSShipCargo#mineIntoHold}). The
     * reserve lives on the {@link VoidcraftUSS} model and is persisted.
     *
     * @param ship   the miner ship (its mining power + hold)
     * @param target the planet index
     */
    void mineIntoShip(VoidcraftActiveShip ship, int target) {
        List<USSPlanets.USSPlanet> planets = m.getPlanets();
        if (ship == null || planets.isEmpty() || target < 0 || target >= planets.size()) {
            return; // no planet to mine (defensive)
        }
        USSShipCargo.HoldYield result = USSShipCargo
            .mineIntoHold(planets.get(target), ship.getMiningPower(), m.uss.getPlanetReserve(target), ship.getHold());
        m.uss = m.uss.withPlanetReserve(target, result.newReserve);
        m.loadHold(ship, result.hold);
    }

    /**
     * A completed STARLIFTER work leg: the star's produced fluids (each capped by the star's remaining fluid
     * reserve) are siphoned into the ship's hold. The reserve is reduced only by what the hold actually took (see
     * {@link USSShipCargo#siphonIntoHold}); it lives on the {@link VoidcraftUSS} model and is persisted.
     *
     * @param ship the starlifter ship (its siphon power + hold)
     */
    void siphonIntoShip(VoidcraftActiveShip ship) {
        if (ship == null || m.uss == null) {
            return; // no star to siphon (defensive)
        }
        USSStarDefinition star = USSStarRegistry.byType(m.uss.getStarType());
        double starSize = USSPlanets.sampleStarSize(m.uss.getStarType(), m.uss.getIgnitedAt());
        USSShipCargo.HoldYield result = USSShipCargo
            .siphonIntoHold(star, starSize, ship.getStarlifterPower(), m.uss.getStarFluidReserve(), ship.getHold());
        m.uss = m.uss.withStarFluidReserve(result.newReserve);
        m.loadHold(ship, result.hold);
    }

    // region USSPilotWorld (programming framework, Phase C — the game seam the pilots run against)

    /**
     * A ship's WORK leg just completed (the pilot calls this EXACTLY ONCE per work leg — its side-effect fires
     * here). The yield is keyed by the leg's WORK KIND (owned by the work command that started the leg):
     * <ul>
     * <li>MINE — the current target planet's registered ores (the reserve depletes), clamped by the ship's hold;
     * a non-planet target (a MINE at the star / a ripple) delivers nothing but logs the reason;</li>
     * <li>SCAN — the current ripple point is REVEALED (the yield is the reveal itself, not cargo); a non-ripple
     * target logs the reason;</li>
     * <li>SIPHON — the star's produced fluids (each capped by the star's remaining fluid reserve — the reserve
     * depletes) when the target is the star; anything else logs the reason.</li>
     * </ul>
     * A Voidbase construction mission carries no cargo either (its parts are drawn from the hold in flight by the
     * CONSTRUCT leg).
     */
    public void onWorkComplete(VoidcraftActiveShip ship, int workKind, String targetKind, int targetIndex) {
        switch (workKind) {
            case USSWorkKind.SCAN: {
                boolean ripple = USSProgramDefaults.TARGET_RIPPLE.equals(targetKind)
                    || USSProgramDefaults.TARGET_RIPPLE_UNSCANNED.equals(targetKind);
                if (ripple && targetIndex >= 0 && m.uss != null && !m.uss.isRippleScanned(targetIndex)) {
                    // The scan leg finished — mark the ripple point as REVEALED. The point is marked exactly once
                    // (a re-scanned point is a no-op) and the fleet is resynced so the client starts rendering it.
                    m.uss = m.uss.withRippleScanned(targetIndex);
                    boolean isRipple = m.getRippleField() != null && m.getRippleField()
                        .isRipple(targetIndex);
                    try {
                        VoidcraftLog.info(
                            MTEUnstableSolarSystem.LOGGER,
                            "[Voidcraft] Explorer {} revealed ripple point {} (ripple={})",
                            ship.getName(),
                            targetIndex,
                            isRipple);
                    } catch (Throwable ignored) {}
                    m.renderSync.syncFleetRenderBlock();
                } else if (!ripple || targetIndex < 0) {
                    log(ship, "SCAN: nothing to scan here");
                }
                return; // no cargo for a scan (the reveal is the yield)
            }
            case USSWorkKind.MINE: {
                if (isVoidbaseMission(ship)) {
                    return; // no cargo: the parts are drawn from the hold in flight by the CONSTRUCT leg
                }
                boolean planet = USSProgramDefaults.TARGET_PLANET.equals(targetKind)
                    || USSProgramDefaults.TARGET_NEAREST_PLANET.equals(targetKind)
                    || USSProgramDefaults.TARGET_RANDOM_PLANET.equals(targetKind);
                if (!planet || targetIndex < 0) {
                    log(ship, "MINE: nothing to mine here");
                    return;
                }
                mineIntoShip(ship, targetIndex);
                return;
            }
            case USSWorkKind.SIPHON: {
                if (USSProgramDefaults.TARGET_STAR.equals(targetKind)) {
                    siphonIntoShip(ship);
                } else {
                    log(ship, "SIPHON: nothing to siphon here");
                }
                return;
            }
            default:
                return; // a travel leg has no work yield (defensive — the pilot only calls m for work legs)
        }
    }

    public String readVar(int slot) {
        if (m.uss == null) {
            return "";
        }
        return m.uss.getVariables()
            .get(slot);
    }

    public void writeVar(int slot, String value) {
        if (m.uss == null) {
            return;
        }
        // The variable space is fleet-SHARED data (ships' in/out channel) — immutable update on the model.
        m.uss = m.uss.withVariables(
            m.uss.getVariables()
                .set(slot, value));
    }

    public int unscannedRipples() {
        USSRippleField field = m.getRippleField();
        if (field == null || m.uss == null) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < field.size(); i++) {
            if (!m.uss.isRippleScanned(i)) {
                count++;
            }
        }
        return count;
    }

    public USSTargetResult resolveTarget(String target, int index, VoidcraftActiveShip ship) {
        if (target == null || ship == null) {
            return null;
        }
        if (USSProgramDefaults.TARGET_STAR.equals(target)) {
            return new USSTargetResult(USSFleetOrbit.starPosition(), USSTargetResult.INDEX_STAR);
        }
        if (USSProgramDefaults.TARGET_PLANET.equals(target)) {
            if (index < 0) {
                return null;
            }
            USSPosition dest = destinationFor(index, ship.getSeed());
            if (dest == null) {
                return null; // out of range / no planets
            }
            return new USSTargetResult(dest, index);
        }
        if (USSProgramDefaults.TARGET_NEAREST_PLANET.equals(target)) {
            List<USSPlanets.USSPlanet> planets = m.getPlanets();
            if (planets == null || planets.isEmpty()) {
                return null;
            }
            USSPosition shipPos = ship.getPosition();
            float time = m.renderSync.worldTimeTicks();
            float starSize = USSPlanets.starRenderSize(m.uss.getStarSize());
            int nearest = -1;
            double best = Double.MAX_VALUE;
            for (int i = 0; i < planets.size(); i++) {
                USSPosition center = USSFleetOrbit.planetPosition(planets.get(i), starSize, time);
                double d = (shipPos == null) ? 0.0 : shipPos.distanceTo(center);
                if (d < best) {
                    best = d;
                    nearest = i;
                }
            }
            USSPosition dest = destinationFor(nearest, ship.getSeed());
            return (dest == null) ? null : new USSTargetResult(dest, nearest);
        }
        if (USSProgramDefaults.TARGET_RANDOM_PLANET.equals(target)) {
            // A random planet of THIS USS (pass-33 UI helper): one-shot pick at resolution (the same pattern as
            // RIPPLE_UNSCANNED); the RESOLVED index is what the WORK leg then mines.
            List<USSPlanets.USSPlanet> planets = m.getPlanets();
            if (planets == null || planets.isEmpty()) {
                return null;
            }
            int idx = new Random().nextInt(planets.size());
            USSPosition dest = destinationFor(idx, ship.getSeed());
            return (dest == null) ? null : new USSTargetResult(dest, idx);
        }
        if (USSProgramDefaults.TARGET_RIPPLE.equals(target)) {
            USSRippleField field = m.getRippleField();
            if (field == null || index < 0 || index >= field.size()) {
                return null;
            }
            // Fixed point (the points do not orbit) — the client hovers here exactly.
            return new USSTargetResult(field.positionOf(index), index, true);
        }
        if (USSProgramDefaults.TARGET_RIPPLE_UNSCANNED.equals(target)) {
            int point = pickUnscannedRipplePoint();
            if (point >= 0) {
                USSRippleField field = m.getRippleField();
                if (field != null) {
                    return new USSTargetResult(field.positionOf(point), point, true);
                }
            }
            // Nothing left to scan — the ship works the star instead (the old pickMissionTarget fallback).
            return new USSTargetResult(USSFleetOrbit.starPosition(), USSTargetResult.INDEX_STAR);
        }
        if (USSProgramDefaults.TARGET_SHIP.equals(target)) {
            if (index < 0 || index >= m.activeShips.size()) {
                return null;
            }
            USSPosition base = m.activeShips.get(index)
                .getPosition();
            if (base == null) {
                return null;
            }
            // A small deterministic offset (per the waiting ship's seed) so two ships never occupy the same point.
            return new USSTargetResult(
                USSFleetOrbit.nudge(base, 2.0, ship.getSeed()),
                USSTargetResult.INDEX_SHIP,
                true);
        }
        // TARGET_HOME is resolved by the pilot itself (its launch origin) — it never reaches m seam.
        return null;
    }

    public long legTicks(int workKind, VoidcraftActiveShip ship, double distance) {
        if (ship == null) {
            return 0L;
        }
        // The same tables the client animates with (USSConstants) — server and client agree on every leg's length.
        // The work KIND (owned by the work command) picks the work table.
        USSShipState state = USSWorkKind.isWork(workKind) ? USSShipState.MINING : USSShipState.OUTBOUND;
        long ticks = USSConstants.legTicks(
            state,
            distance,
            ship.getLegSpeed(),
            workKind,
            ship.getMiningPower(),
            ship.getScanPower(),
            ship.getStarlifterPower());
        return ticks > 0 ? ticks : 1L;
    }

    public void log(VoidcraftActiveShip ship, String message) {
        try {
            VoidcraftLog.info(
                MTEUnstableSolarSystem.LOGGER,
                "[Voidcraft] {} — {}",
                ship != null ? ship.getName() : "ship",
                message);
        } catch (Throwable ignored) {}
    }

    /**
     * Move a build site's infrastructure cargo into the finished base's hold (clamped by the hold's capacity —
     * overflow is discarded).
     */
    void injectSiteCargo(VoidcraftActiveShip base) {
        USSBaseAnchor anchor = base.getAnchor();
        USSBaseSite site = anchor != null ? getBaseSite(anchor) : null;
        if (site == null || site.cargoView()
            .isEmpty()) {
            return;
        }
        base.initializeHold();
        CargoHold hold = base.getHold();
        if (hold == null) {
            return;
        }
        for (Map.Entry<String, Long> entry : site.cargoView()
            .entrySet()) {
            hold = hold.addItem(entry.getKey(), entry.getValue());
        }
        base.setHold(hold);
    }

    // endregion

    /**
     * Mission complete for ONE ship (slot) — the ship SURVIVED its integrity time limit (it is here with
     * integrity still &gt; 0): the mission delivers its cargo — whatever the ship's hold still carries (a
     * construction mission's parts leftover rides it too) — to ITS OWN bay (captured at launch).
     * Then: re-emit the surviving ship into ITS OWN gateway's output bus (or drop it at the USS when the bus
     * cannot absorb it) — its integrity is back at maximum for the next flight (the item carries the blueprint
     * full integrity). The fleet anchor is resynced by the CALLER (one push for the whole fleet). Other ships in
     * flight are untouched.
     */
    void completeShip(int slot) {
        if (slot < 0 || slot >= m.activeShips.size()) {
            return;
        }
        VoidcraftActiveShip completedShip = m.activeShips.get(slot);
        m.activeShips.remove(slot);
        if (slot < m.pilots.size()) {
            m.pilots.remove(slot);
        }
        m.stabilizes.remove(completedShip.getFlightId());
        m.lastPushedShipStates[slot] = -1;
        m.lastPushedLegIds[slot] = -1;

        String shipName = completedShip.getName();
        // The cargo delivered is whatever the ship's hold still carries at mission end (the mining / starlifting
        // haul, plus the parts a constructor's mission left behind).
        NBTTagCompound cargo = USSShipCargo.cargoFromHold(completedShip.getHold());
        NBTTagList items = USSShipCargo.readItems(cargo);
        NBTTagList fluids = USSShipCargo.readFluids(cargo);
        long integrity = completedShip.getIntegrity(); // > 0 — the ship made it back inside its time limit
        ItemStack shipItem = rebuildShipItem(completedShip);

        IGregTechTileEntity base = m.getBaseMetaTileEntity();
        if (base == null) {
            return;
        }
        World world = base.getWorld();
        float dropX = base.getXCoord() + 0.5f;
        float dropY = base.getYCoord() + 0.5f;
        float dropZ = base.getZCoord() + 0.5f;

        if (items.tagCount() > 0 || fluids.tagCount() > 0) {
            // Cargo → the bay captured at launch, else any other bay docked on m structure; with no bay at
            // all, drop the cargo at the USS (no silent loss).
            MTEVoidcraftStorageBay bay = m.mteAt(world, completedShip.getBayPos(), MTEVoidcraftStorageBay.class);
            if (bay == null || !bay.mMachine) {
                bay = m.firstDockedBay();
            }
            if (bay != null && bay.mMachine) {
                bay.deliver(items);
                if (fluids.tagCount() > 0) {
                    bay.deliverFluids(fluids); // Phase 4 pass 1: Starlifter fluid cargo through the same three-tier
                                               // contract
                }
            } else {
                List<ItemStack> stacks = new ArrayList<>();
                for (int i = 0; i < items.tagCount(); i++) {
                    NBTTagCompound entry = items.getCompoundTagAt(i);
                    if (entry == null) continue;
                    ItemStack stack = ItemStack.loadItemStackFromNBT(entry);
                    if (stack != null) {
                        stacks.add(stack);
                    }
                }
                if (!stacks.isEmpty()) {
                    GTUtility.dropItemsOrClusters(world, dropX, dropY, dropZ, stacks);
                }
                if (fluids.tagCount() > 0) {
                    // A fluid cannot be dropped as an entity — the bay (a required launch target) is gone, so m
                    // is the one loud-loss escape hatch (the player is told, the cargo does not vanish silently).
                    try {
                        MTEUnstableSolarSystem.LOGGER.warn(
                            "[Voidcraft] Mission complete but the storage bay is gone: {} unit(s) of fluid cargo lost",
                            fluids.tagCount());
                    } catch (Throwable ignored) {}
                }
            }
        }

        MTEVoidcraftGateway gateway = m.mteAt(world, completedShip.getGatewayPos(), MTEVoidcraftGateway.class);

        // The ship SURVIVED (integrity > 0 at completion) → back into ITS OWN gateway's output bus, with its
        // integrity back at maximum for the next flight. Whatever the bus cannot absorb (no gateway, no output
        // bus, or a full buffer) drops at the USS instead of being lost.
        if (shipItem != null) {
            if (gateway != null && gateway.mMachine) {
                gateway.outputItem(shipItem);
            }
            if (shipItem.stackSize > 0) {
                GTUtility
                    .dropItemsOrClusters(world, dropX, dropY, dropZ, java.util.Collections.singletonList(shipItem));
            }
        }

        m.updateSlots();
        String shipOutcome = shipItem == null ? "no ship item to return"
            : shipItem.stackSize > 0 ? "ship dropped at the USS (output bus full)"
                : "ship returned to the gateway output bus";
        try {
            VoidcraftLog.info(
                MTEUnstableSolarSystem.LOGGER,
                "[Voidcraft] USS mission complete (slot {}): ship '{}' survived (integrity {}s left), cargo {} items, {}",
                slot,
                shipName,
                integrity,
                items.tagCount(),
                shipOutcome);
        } catch (Throwable ignored) {}
    }

    /**
     * Give up ALL missions in flight without delivering (star burnout / structure teardown: every ship is lost,
     * the Voidbases and their construction sites with it, the fleet anchor removed).
     */
    void discardAllShips() {
        m.activeShips.clear();
        m.pilots.clear();
        Arrays.fill(m.lastPushedShipStates, -1);
        Arrays.fill(m.lastPushedLegIds, -1);
        m.fleetDirty = false;
        m.baseSites.clear();
        m.cargoTransfers.clear();
        m.repairs.clear();
        m.stabilizes.clear();
        m.satelliteLaunchCountdowns.clear();
        m.infraBuildCountdowns.clear();
        m.renderSync.syncFleetRenderBlock(); // empty fleet → the anchor block is cleared
    }

    /**
     * Rebuild the ship item from the payload captured at launch (the payload IS the item NBT written by the
     * assembler).
     */
    ItemStack rebuildShipItem(VoidcraftActiveShip ship) {
        NBTTagCompound payload = ship.getPayload();
        if (payload == null) {
            return null;
        }
        ItemStack item = new ItemStack(ItemVoidcraft.INSTANCE);
        item.setTagCompound((NBTTagCompound) payload.copy());
        return item;
    }

    /**
     * Pick a still-hidden (unscanned) ripple point for an Explorer (the Explorer pass): a random point index (0..342)
     * that is NOT yet in the system's scanned set. {@code -1} when every point is already revealed (nothing left to
     * scan) or the field is absent.
     *
     * @return an unscanned ripple point index, or {@code -1} when none remain
     */
    int pickUnscannedRipplePoint() {
        USSRippleField field = m.getRippleField();
        if (field == null || m.uss == null) {
            return -1;
        }
        int size = field.size();
        // Collect the unscanned indices (all-but-the-revealed) and pick one at random.
        java.util.List<Integer> unscanned = new java.util.ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            if (!m.uss.isRippleScanned(i)) {
                unscanned.add(i);
            }
        }
        if (unscanned.isEmpty()) {
            return -1;
        }
        return unscanned.get(new Random().nextInt(unscanned.size()));
    }

    /**
     * A planet's work point in the solar system (programming framework, Phase C — used by
     * {@link #resolveTarget}): the ship's point on its SATELLITE ORBIT around the planet's live position
     * ({@link USSFleetOrbit#satellitePoint}) at the current orbit clock.
     *
     * <p>
     * Deterministic in {@code seed} (the ship's per-launch seed) — the server's destination and the client's
     * render agree on the same point.
     *
     * @param planet the planet index into {@link #getPlanets()}
     * @param seed   the ship's per-launch seed
     * @return the destination, or null when the planet is absent
     */
    USSPosition destinationFor(int planet, int seed) {
        List<USSPlanets.USSPlanet> planets = m.getPlanets();
        if (planets == null || planet < 0 || planet >= planets.size()) {
            return null; // out of range (defensive) — the caller reports an unresolvable target
        }
        USSPlanets.USSPlanet world = planets.get(planet);
        float time = m.renderSync.worldTimeTicks();
        float starSize = USSPlanets.starRenderSize(m.uss.getStarSize());
        USSPosition planetCenter = USSFleetOrbit.planetPosition(world, starSize, time);
        // The ship ORBITS the planet it works: its satellite orbit (radius = hover distance + a seeded spread,
        // inclined within +-30 deg of the planet's orbital plane), evaluated when the target resolves — the client
        // renders the same orbit live.
        return USSFleetOrbit.satellitePoint(
            planetCenter,
            USSFleetOrbit.shipOrbitRadius(world.scale, seed),
            seed,
            (float) world.xAngle,
            (float) world.zAngle,
            time);
    }

    /**
     * The HOVER POINT of the anchor — where a Voidbase (site and base alike) stands: a star is the fixed star
     * position; a planet i is the deterministic EQUATORIAL-BAND point around its orbit (the station never floats
     * directly above the planet — it sits within ±30° of the orbital plane at the same hover radius a ship
     * hovers at, seeded by the planet index so site + base share one point); a ripple j is the fixed grid
     * point. Ships keep their own hover law ({@link #destinationFor}) — this is the base law.
     *
     * @param anchor the anchor
     * @return the hover point, or null when the anchor is absent (out of range / system cold)
     */
    USSPosition anchorHoverPoint(USSBaseAnchor anchor) {
        if (anchor == null || m.uss == null || !m.uss.isIgnited()) {
            return null;
        }
        if (anchor.isStar()) {
            return USSFleetOrbit.starPosition();
        }
        if (anchor.isPlanet()) {
            int index = anchor.index();
            List<USSPlanets.USSPlanet> planets = m.getPlanets();
            if (planets == null || index < 0 || index >= planets.size()) {
                return null; // out of range (defensive) — the caller treats the base as unanchored
            }
            USSPlanets.USSPlanet planet = planets.get(index);
            float starSize = USSPlanets.starRenderSize(m.uss.getStarSize());
            USSPosition planetCenter = USSFleetOrbit.planetPosition(planet, starSize, m.renderSync.worldTimeTicks());
            // The station ORBITS its planet (a satellite orbit within +-30 deg of the planet's orbital plane, seeded
            // by the planet index so site + base share one orbit), on the shared orbit clock.
            return USSFleetOrbit.satellitePoint(
                planetCenter,
                USSFleetOrbit.stationOrbitRadius(planet.scale),
                index,
                (float) planet.xAngle,
                (float) planet.zAngle,
                m.renderSync.worldTimeTicks());
        }
        // A ripple: the fixed grid point of the field.
        USSRippleField field = m.getRippleField();
        if (field == null || !field.isRipple(anchor.index())) {
            return null;
        }
        return field.positionOf(anchor.index());
    }
}
