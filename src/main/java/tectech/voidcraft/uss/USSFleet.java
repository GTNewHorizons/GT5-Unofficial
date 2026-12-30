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
 * The fleet in the system has ship launching, per-tick pilots, mission completion and losses, and Voidbase sites.
 *
 * <p>
 * The machine state belongs to {@link MTEUnstableSolarSystem}. This class reads and writes that state through
 * {@link #m}.
 */
final class USSFleet {

    /** The machine state is available through {@code m}. */
    final MTEUnstableSolarSystem m;

    USSFleet(MTEUnstableSolarSystem m) {
        this.m = m;
    }

    /**
     * The construction site at the given anchor is returned.
     *
     * @return the site, or null when the anchor is not registered
     */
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
     * The construction site at the anchor is created or reused.
     *
     * <p>
     * One site exists per anchor. The site has the full requirement from the mission blueprint, and the CONSTRUCT leg
     * credits parts from the constructor cargo storage.
     *
     * @return the site, which is freshly created or already exists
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

    /** The completed site is removed after the base spawns at the anchor. */
    public void completeBaseSite(USSBaseAnchor anchor) {
        m.baseSites.removeIf(
            site -> site.anchor()
                .equals(anchor));
        m.renderSync.syncFleetRenderBlock();
    }

    /**
     * The base at the given anchor is returned.
     *
     * @return the base, or null when the anchor is not registered
     */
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
     * A completed Voidbase is joined to the fleet at the base anchor.
     *
     * <p>
     * The unified entity enters the active fleet with speed 0 and a pilot running the station program. The construction
     * site is removed. The fleet cap counts the base. The method returns without changes when a base already stands at
     * the anchor or the fleet is full.
     *
     * @param entity the base entity, created through {@link VoidcraftActiveShip#spawnBase}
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
     * A mission is launched with the given ship payload after gateway validation.
     *
     * <p>
     * The ship receives a pilot that runs the controller program from the payload. The ship starts at the launch origin
     * in the launch wait state. Movement is driven by the program. A ship without a program is left at the origin.
     *
     * @param payload    the ship payload, which is the item tag compound with blueprint, denormalized stats, and
     *                   optional program data written by the assembler and read through {@code VoidcraftNbt}
     * @param gatewayPos the gateway world position, which is the outbound and returning endpoint and the surviving ship
     *                   re-emission target
     * @param bayPos     the storage-bay world position, which is the cargo delivery target
     * @return true when the ship is in flight, or false when the USS rejects the launch because the star is cold, the
     *         fleet is full, or the payload is invalid
     */
    public boolean launchShip(NBTTagCompound payload, int[] gatewayPos, int[] bayPos) {
        return launchShip(payload, gatewayPos, bayPos, 1);
    }

    /**
     * A ship is launched through a gateway with transit boost.
     *
     * @param transitBoost the speed multiplier for legs entering and leaving the system, at least 1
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
        double speed = USSConstants.effectiveSpeed(
            VoidcraftNbt.readDouble(payload, VoidcraftNbt.TAG_SPEED),
            VoidcraftNbt.readInt(payload, VoidcraftNbt.TAG_ENGINE),
            m.uss.getStarType());
        long mining = VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_MINING);
        long integrity = VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_INTEGRITY);
        int slot = m.activeShips.size();
        int seed = new Random().nextInt();
        IGregTechTileEntity base = m.getBaseMetaTileEntity();
        int[] anchor = (base != null) ? m.shipAnchorPos(base) : new int[] { 0, 0, 0 };
        int[] gatewayWorld = (gatewayPos != null) ? gatewayPos : anchor;
        int[] gwRel = MTEUnstableSolarSystem.rel(anchor, gatewayWorld);
        USSPosition origin = USSPosition.of(gwRel[0], gwRel[1], gwRel[2]);
        VoidcraftActiveShip ship = VoidcraftActiveShip
            .launch(uuid, name, speed, mining, payload, gatewayPos, bayPos, seed, origin);
        ship.setTransitBoost(transitBoost);
        NBTTagList programTag = payload.hasKey(VoidcraftNbt.TAG_PROGRAM)
            ? payload.getTagList(VoidcraftNbt.TAG_PROGRAM, 10)
            : null;
        USSProgram program = USSProgram.readFromNBT(programTag);
        USSShipPilot pilot = USSShipPilot.create(ship, program, m, seed);
        m.activeShips.add(ship);
        m.pilots.add(pilot);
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
        m.renderSync.syncFleetRenderBlock();
        return true;
    }

    /**
     * The method returns whether the ship hover body is the star.
     *
     * @param ship the fleet entity
     * @return true for a base anchored to the star or a ship whose resolved move target is the star after leaving the
     *         launch origin
     */
    boolean hoverBodyIsStar(VoidcraftActiveShip ship) {
        if (ship.isBase()) {
            return ship.getAnchor() != null && ship.getAnchor()
                .isStar();
        }
        return ship.getTargetPlanet() == -1 && ship.getLegId() > 0;
    }

    /**
     * Every fleet entity is advanced one tick while the star is ignited.
     *
     * <p>
     * In-flight ships and anchored Voidbases are ticked in one loop. Completed and lost entities are resolved after the
     * loop in a reverse index-safe pass. Integrity decreases each second, and an entity at 0 is removed with the entity
     * cargo discarded.
     */
    void tickShips() {
        if (!m.activeShips.isEmpty()) {
            m.progressLogTicks++;
            boolean progressTick = m.progressLogTicks >= MTEUnstableSolarSystem.PROGRESS_LOG_INTERVAL;
            if (progressTick) {
                m.progressLogTicks = 0L;
            }
            List<Integer> completed = new ArrayList<>();
            List<Integer> lost = new ArrayList<>();
            double starlight = USSConstants.starlightFactor(m.uss.getStarType());
            double remnant = USSConstants.remnantFactor(m.uss.getStarType());
            long swarmCapacity = m.starSatelliteCapacity();
            double dysonFill = swarmCapacity > 0L ? (double) m.starSatelliteCount() / (double) swarmCapacity : 0.0;
            for (int slot = 0; slot < m.activeShips.size(); slot++) {
                VoidcraftActiveShip ship = m.activeShips.get(slot);
                ship.setPowerEnvironment(starlight, dysonFill, remnant);
                int integrityLoss = hoverBodyIsStar(ship) ? USSConstants.starIntegrityLossPerSecond(m.uss.getStarType())
                    : 1;
                if (ship.tickIntegrity(integrityLoss)) {
                    lost.add(slot);
                    continue;
                }
                if (ship.isBase()) {
                    USSPosition hover = anchorHoverPoint(ship.getAnchor());
                    if (hover != null) {
                        ship.setPosition(hover);
                    }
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
                    completed.add(slot);
                    continue;
                }
                int stateId = ship.getState()
                    .getId();
                int legId = ship.getLegId();
                if (m.lastPushedShipStates[slot] != stateId || m.lastPushedLegIds[slot] != legId) {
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
                m.renderSync.syncFleetRenderBlock();
            }
        } else {
            m.progressLogTicks = 0L;
        }
        IGregTechTileEntity mteBase = m.getBaseMetaTileEntity();
        if (mteBase != null) {
            m.modules.pruneGateways(m.shipAnchorPos(mteBase));
        }
        if (m.renderSync.fleetRenderSignature() != m.lastFleetRenderSignature) {
            m.renderSync.syncFleetRenderBlock();
        }
    }

    /**
     * A lost fleet entity is removed when the entity integrity time limit reaches 0.
     *
     * <p>
     * The entity cargo is discarded without delivery, dropping, or re-emission. The caller resyncs the fleet anchor.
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
     * The method returns whether the mission is a Voidbase construction mission.
     *
     * <p>
     * Work-leg cargo is not produced, and the parts are drawn from cargo storage by the CONSTRUCT leg.
     */
    boolean isVoidbaseMission(VoidcraftActiveShip ship) {
        if (ship == null || ship.getPayload() == null) {
            return false;
        }
        NBTTagCompound payload = ship.getPayload();
        return payload.getBoolean(VoidcraftNbt.TAG_BUILD_MISSION);
    }

    /**
     * A completed miner work leg is resolved into the ship cargo storage.
     *
     * <p>
     * Registered ores are mined from the target planet, weighted and capped by the remaining reserve. The reserve is
     * reduced only by the amount accepted by the cargo storage. The reserve is stored on {@link VoidcraftUSS} and
     * persisted.
     *
     * @param ship   the miner ship, with mining power and cargo storage
     * @param target the planet index
     */
    void mineIntoShip(VoidcraftActiveShip ship, int target) {
        List<USSPlanets.USSPlanet> planets = m.getPlanets();
        if (ship == null || planets.isEmpty() || target < 0 || target >= planets.size()) {
            return;
        }
        USSShipCargo.HoldYield result = USSShipCargo
            .mineIntoHold(planets.get(target), ship.getMiningPower(), m.uss.getPlanetReserve(target), ship.getHold());
        m.uss = m.uss.withPlanetReserve(target, result.newReserve);
        m.loadHold(ship, result.hold);
    }

    /**
     * A completed starlifter work leg is resolved into the ship cargo storage.
     *
     * <p>
     * Produced star fluids are siphoned into the cargo storage, capped by the remaining star fluid reserve. The reserve
     * is reduced only by the amount accepted by the cargo storage. The reserve is stored on {@link VoidcraftUSS} and
     * persisted.
     *
     * @param ship the starlifter ship, with siphon power and cargo storage
     */
    void siphonIntoShip(VoidcraftActiveShip ship) {
        if (ship == null || m.uss == null) {
            return;
        }
        USSStarDefinition star = USSStarRegistry.byType(m.uss.getStarType());
        double starSize = USSPlanets.sampleStarSize(m.uss.getStarType(), m.uss.getIgnitedAt());
        USSShipCargo.HoldYield result = USSShipCargo
            .siphonIntoHold(star, starSize, ship.getStarlifterPower(), m.uss.getStarFluidReserve(), ship.getHold());
        m.uss = m.uss.withStarFluidReserve(result.newReserve);
        m.loadHold(ship, result.hold);
    }

    // region USSPilotWorld (programming framework, Phase C)

    /**
     * A ship work leg is completed exactly once by the pilot.
     *
     * <p>
     * MINE resolves registered ores from the target planet, SCAN reveals the target ripple point, and SIPHON draws star
     * fluids when the target is the star. Invalid targets log the reason without cargo. A Voidbase construction mission
     * has work cargo disabled because the parts are drawn from cargo storage by the CONSTRUCT leg.
     */
    public void onWorkComplete(VoidcraftActiveShip ship, int workKind, String targetKind, int targetIndex) {
        switch (workKind) {
            case USSWorkKind.SCAN: {
                boolean ripple = USSProgramDefaults.TARGET_RIPPLE.equals(targetKind)
                    || USSProgramDefaults.TARGET_RIPPLE_UNSCANNED.equals(targetKind);
                if (ripple && targetIndex >= 0 && m.uss != null && !m.uss.isRippleScanned(targetIndex)) {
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
                return;
            }
            case USSWorkKind.MINE: {
                if (isVoidbaseMission(ship)) {
                    return;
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
                return;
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
                return null;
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
            return new USSTargetResult(
                USSFleetOrbit.nudge(base, 2.0, ship.getSeed()),
                USSTargetResult.INDEX_SHIP,
                true);
        }
        return null;
    }

    public long legTicks(int workKind, VoidcraftActiveShip ship, double distance) {
        if (ship == null) {
            return 0L;
        }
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
     * The build site infrastructure cargo is moved into the finished base cargo storage, clamped by cargo storage
     * capacity. Overflow is discarded.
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
     * A completed ship mission is resolved for one fleet slot.
     *
     * <p>
     * The ship is still within the integrity time limit. The remaining cargo is delivered to the launch bay or another
     * docked bay, and the ship is returned to the launch gateway output bus. Cargo or ship items that cannot be placed
     * are dropped at the USS. The caller resyncs the fleet anchor, and other ships remain untouched.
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
        NBTTagCompound cargo = USSShipCargo.cargoFromHold(completedShip.getHold());
        NBTTagList items = USSShipCargo.readItems(cargo);
        NBTTagList fluids = USSShipCargo.readFluids(cargo);
        long integrity = completedShip.getIntegrity();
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
            MTEVoidcraftStorageBay bay = m.mteAt(world, completedShip.getBayPos(), MTEVoidcraftStorageBay.class);
            if (bay == null || !bay.mMachine) {
                bay = m.firstDockedBay();
            }
            if (bay != null && bay.mMachine) {
                bay.deliver(items);
                if (fluids.tagCount() > 0) {
                    bay.deliverFluids(fluids);
                }
            } else {
                List<ItemStack> stacks = USSShipCargo.toStacks(items);
                if (!stacks.isEmpty()) {
                    GTUtility.dropItemsOrClusters(world, dropX, dropY, dropZ, stacks);
                }
                if (fluids.tagCount() > 0) {
                    try {
                        MTEUnstableSolarSystem.LOGGER.warn(
                            "[Voidcraft] Mission complete but the storage bay is gone: {} unit(s) of fluid cargo lost",
                            fluids.tagCount());
                    } catch (Throwable ignored) {}
                }
            }
        }

        MTEVoidcraftGateway gateway = m.mteAt(world, completedShip.getGatewayPos(), MTEVoidcraftGateway.class);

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
     * All in-flight missions are discarded without delivery after star burnout or structure teardown.
     *
     * <p>
     * Every ship is lost, and Voidbases and their construction sites are removed with the fleet anchor.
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
        m.renderSync.syncFleetRenderBlock();
    }

    /**
     * The ship item is rebuilt from the payload captured at launch, which is the item NBT written by the assembler.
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
     * A random unscanned ripple point is selected for an Explorer.
     *
     * @return the point index, or -1 when every point is revealed or the field is absent
     */
    int pickUnscannedRipplePoint() {
        USSRippleField field = m.getRippleField();
        if (field == null || m.uss == null) {
            return -1;
        }
        int size = field.size();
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
     * The planet work point is returned on the ship satellite orbit around the live planet position.
     *
     * <p>
     * The result is deterministic in the ship per-launch seed, so server and client agree on the same point.
     *
     * @param planet the planet index into {@link #getPlanets()}
     * @param seed   the ship per-launch seed
     * @return the destination, or null when the planet is absent
     */
    USSPosition destinationFor(int planet, int seed) {
        List<USSPlanets.USSPlanet> planets = m.getPlanets();
        if (planets == null || planet < 0 || planet >= planets.size()) {
            return null;
        }
        USSPlanets.USSPlanet world = planets.get(planet);
        float time = m.renderSync.worldTimeTicks();
        float starSize = USSPlanets.starRenderSize(m.uss.getStarSize());
        USSPosition planetCenter = USSFleetOrbit.planetPosition(world, starSize, time);
        return USSFleetOrbit.satellitePoint(
            planetCenter,
            USSFleetOrbit.shipOrbitRadius(world.scale, seed),
            seed,
            (float) world.xAngle,
            (float) world.zAngle,
            time);
    }

    /**
     * The Voidbase hover point is returned for the anchor.
     *
     * <p>
     * A star uses the fixed star position. A planet uses a deterministic equatorial-band satellite orbit seeded by the
     * planet index, so the site and base share one point. A ripple uses the fixed grid point. Ships use a separate
     * hover law through {@link #destinationFor}.
     *
     * @param anchor the anchor
     * @return the hover point, or null when the anchor is absent, out of range, or the system is cold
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
                return null;
            }
            USSPlanets.USSPlanet planet = planets.get(index);
            float starSize = USSPlanets.starRenderSize(m.uss.getStarSize());
            USSPosition planetCenter = USSFleetOrbit.planetPosition(planet, starSize, m.renderSync.worldTimeTicks());
            return USSFleetOrbit.satellitePoint(
                planetCenter,
                USSFleetOrbit.stationOrbitRadius(planet.scale),
                index,
                (float) planet.xAngle,
                (float) planet.zAngle,
                m.renderSync.worldTimeTicks());
        }
        USSRippleField field = m.getRippleField();
        if (field == null || !field.isRipple(anchor.index())) {
            return null;
        }
        return field.positionOf(anchor.index());
    }
}
