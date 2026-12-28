package tectech.voidcraft.uss;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;

import tectech.voidcraft.item.ItemVoidbaseBlueprint;
import tectech.voidcraft.ship.VoidcraftBlueprint;
import tectech.voidcraft.ship.VoidcraftComponent;
import tectech.voidcraft.ship.VoidcraftNbt;

/**
 * The ships' and stations' work actions behind the pilot seams: construction (sites, parts, spawning the
 * Voidbase), ship-to-ship cargo transfer (SEND / TAKE, with the fleet-target resolution), REPAIR and STABILIZE.
 *
 * <p>
 * Split out of {@link MTEUnstableSolarSystem} (it owns the machine state; this class holds the behaviour and reads and
 * writes that state through {@link #m}).
 */
final class USSShipActions {

    /** The machine this belongs to. */
    final MTEUnstableSolarSystem m;

    USSShipActions(MTEUnstableSolarSystem m) {
        this.m = m;
    }

    // endregion

    public boolean constructStart(VoidcraftActiveShip ship, String targetKind, int targetIndex) {
        if (ship == null) {
            return false;
        }
        // The site is built at the ship hover body (the preceding MOVE).
        USSBaseAnchor anchor = USSBaseAnchor.fromMoveTarget(targetKind, targetIndex);
        if (anchor == null) {
            m.log(ship, "CONSTRUCT: no build anchor at m hover - skipping");
            return false;
        }
        if (m.getBase(anchor) != null) {
            m.log(ship, "CONSTRUCT: a base already stands at " + anchor + " - skipping");
            return false;
        }
        NBTTagCompound payload = ship.getPayload();
        if (payload == null || !payload.hasKey(VoidcraftNbt.TAG_BUILD_BLUEPRINT)) {
            m.log(ship, "CONSTRUCT: no Voidbase blueprint on board - skipping");
            return false;
        }
        NBTTagCompound bpTag = payload.getCompoundTag(VoidcraftNbt.TAG_BUILD_BLUEPRINT);
        VoidcraftBlueprint blueprint = VoidcraftNbt.readBase(bpTag);
        if (blueprint == null) {
            m.log(ship, "CONSTRUCT: corrupt Voidbase blueprint on board - skipping");
            return false;
        }
        String name = bpTag.hasKey(VoidcraftNbt.TAG_NAME) ? bpTag.getString(VoidcraftNbt.TAG_NAME) : "Voidbase";
        USSBaseSite existingSite = m.getBaseSite(anchor);
        if (existingSite != null && !existingSite.blueprint()
            .equals(blueprint)) {
            m.log(ship, "CONSTRUCT: ship blueprint does not match the site at " + anchor + " - skipping");
            return false;
        }
        USSBaseSite site = existingSite != null ? existingSite : m.createOrGetBaseSite(anchor, blueprint, name);
        // The base's infrastructure cargo (the dedicated hold keys) lands on the site NOW (unpaced — the
        // finished base's hold receives it at spawn) and never enters the parts transfer total.
        m.infrastructure.deliverInfraCargo(ship, site);
        // The parts m ship will actually deposit: per parts-list key, the site's remaining need capped at what
        // is on board in the hold (a part already satisfied by another Constructor is skipped and stays on board).
        CargoHold hold = ship.getHold();
        long total = 0L;
        for (String key : new ArrayList<String>(
            blueprint.partsList()
                .keySet())) {
            long need = site.remaining(key);
            if (need <= 0L) {
                continue;
            }
            total += Math.min(need, hold != null ? hold.itemsOf(key) : 0L);
        }
        if (total <= 0L) {
            // Nothing to transfer (no parts on board, or every part is already delivered): a site that just completed
            // by another ship spawns now; otherwise the site simply stands.
            if (site.isComplete()) {
                spawnBaseFromSite(site, ship);
            } else {
                m.log(
                    ship,
                    "CONSTRUCT: nothing to transfer at " + anchor
                        + " (site "
                        + (int) (site.progressFraction() * 100)
                        + "% complete)");
            }
            m.renderSync.syncFleetRenderBlock();
            return true; // the command's first tick settles DONE
        }
        long power = ship.getConstructionPower();
        long perItem = USSConstants.constructTicksPerItem(power);
        site.startConstructLeg(perItem * total, perItem, ship.getSeed());
        m.log(
            ship,
            "CONSTRUCT: building at " + anchor
                + " ("
                + total
                + " parts, construction power "
                + power
                + ", ~"
                + (perItem * total / 20L)
                + "s)");
        m.renderSync.syncFleetRenderBlock();
        return true;
    }

    public boolean constructTick(VoidcraftActiveShip ship, String targetKind, int targetIndex) {
        if (ship == null) {
            return false;
        }
        USSBaseAnchor anchor = USSBaseAnchor.fromMoveTarget(targetKind, targetIndex);
        USSBaseSite site = anchor != null ? m.getBaseSite(anchor) : null;
        // No site, or no leg (nothing was transferred, or the site completed and the base took its place): done.
        if (site == null || site.constructLegId() <= 0) {
            return false;
        }
        NBTTagCompound payload = ship.getPayload();
        VoidcraftBlueprint blueprint = payload != null && payload.hasKey(VoidcraftNbt.TAG_BUILD_BLUEPRINT)
            ? VoidcraftNbt.readBase(payload.getCompoundTag(VoidcraftNbt.TAG_BUILD_BLUEPRINT))
            : null;
        if (blueprint == null || !site.blueprint()
            .equals(blueprint)) {
            m.log(ship, "CONSTRUCT: ship blueprint does not match the site at " + anchor + " - skipping");
            return false;
        }
        if (m.getBase(anchor) != null || site.isComplete()) {
            // A leg started between ticks while another Constructor finished the site: spawn (a no-op when a base
            // already stands) and end m leg.
            site.finishConstructLeg();
            spawnBaseFromSite(site, ship);
            m.renderSync.syncFleetRenderBlock();
            return false;
        }
        // The construction leg runs on the executor's energy buffer: the site's countdown (and its part
        // deposits) advance only while the buffer covers the leg's draw (the stall model).
        if (!ship.spendEnergy(USSConstants.CONSTRUCT_ENERGY_PER_TICK)) {
            return true; // stalled — the command keeps polling
        }
        site.tickConstruct();
        // One part per ticksPerItem machine ticks: the countdown (total = ticksPerItem * parts) hits a multiple
        // of the pacing on every deposit tick - including the final 0, so exactly `parts` deposits run.
        if (site.constructTicksPerItem() > 0L && site.constructTicksLeft() % site.constructTicksPerItem() == 0L) {
            depositOneBuildPart(ship, site);
        }
        if (site.isComplete()) {
            site.finishConstructLeg();
            spawnBaseFromSite(site, ship);
            m.log(
                ship,
                "CONSTRUCT: construction complete at " + anchor
                    + " - VOIDBASE "
                    + site.name()
                    + " standing"
                    + buildLeftoverLog(ship));
            m.renderSync.syncFleetRenderBlock();
            return false;
        }
        if (site.constructTicksLeft() <= 0L) {
            // The leg counted down before the site filled (its parts covered less than the remaining need).
            site.finishConstructLeg();
            m.log(
                ship,
                "CONSTRUCT: construction leg over at " + anchor
                    + " (site "
                    + (int) (site.progressFraction() * 100)
                    + "% complete, "
                    + siteRemainingTotal(site)
                    + " parts still on the site)"
                    + buildLeftoverLog(ship));
            m.renderSync.syncFleetRenderBlock();
            return false;
        }
        return true;
    }

    /**
     * Deposit ONE part from the ship's hold into the site: the first parts-list key the site still needs and the
     * hold still carries (unknown / saturated keys are skipped).
     */
    void depositOneBuildPart(VoidcraftActiveShip ship, USSBaseSite site) {
        VoidcraftBlueprint blueprint = site.blueprint();
        CargoHold hold = ship.getHold();
        if (blueprint == null || hold == null) {
            return;
        }
        for (String key : new ArrayList<String>(
            blueprint.partsList()
                .keySet())) {
            if (site.remaining(key) <= 0L || hold.itemsOf(key) <= 0L) {
                continue;
            }
            ship.setHold(hold.removeItem(key, 1L));
            site.add(key, 1L);
            return;
        }
    }

    /** @return the site's parts still missing (all keys, 0 when complete) */
    long siteRemainingTotal(USSBaseSite site) {
        long total = 0L;
        for (java.util.Map.Entry<String, Long> entry : site.blueprint()
            .partsList()
            .entrySet()) {
            total += site.remaining(entry.getKey());
        }
        return total;
    }

    /** @return the " (N parts remain on board)" log suffix ("" when the ship carries no parts of its mission) */
    String buildLeftoverLog(VoidcraftActiveShip ship) {
        long parts = partsRemainderOnBoard(ship);
        return parts > 0L ? " (" + parts + " parts remain on board)" : "";
    }

    /**
     * The parts the constructor still carries for its mission (the parts-list keys present in its hold; 0 for a
     * ship without a blueprint mission).
     */
    long partsRemainderOnBoard(VoidcraftActiveShip ship) {
        NBTTagCompound payload = ship.getPayload();
        if (payload == null || !payload.hasKey(VoidcraftNbt.TAG_BUILD_BLUEPRINT)) {
            return 0L;
        }
        VoidcraftBlueprint blueprint = VoidcraftNbt.readBase(payload.getCompoundTag(VoidcraftNbt.TAG_BUILD_BLUEPRINT));
        if (blueprint == null) {
            return 0L;
        }
        CargoHold hold = ship.getHold();
        if (hold == null) {
            return 0L;
        }
        long total = 0L;
        for (String key : blueprint.partsList()
            .keySet()) {
            total += hold.itemsOf(key);
        }
        return total;
    }

    // region ship-to-ship cargo transfer (SEND / TAKE — the USSPilotWorld seams)

    public boolean cargoTransferStart(VoidcraftActiveShip ship, int commandId, String target, long amount,
        String filter) {
        if (ship == null || target == null
            || target.trim()
                .isEmpty()) {
            return false;
        }
        String label = USSCommand.label(commandId);
        if (m.cargoTransfers.containsKey(ship.getFlightId())) {
            m.log(ship, label + ": a transfer is already in flight - skipping");
            return false;
        }
        String rawTarget = target.trim();
        if (USSProgramDefaults.TARGET_STAR.equalsIgnoreCase(rawTarget)) {
            return cargoTransferStartStar(ship, commandId, amount, filter);
        }
        VoidcraftActiveShip targetShip;
        if (USSProgramDefaults.TARGET_NEARBY.equalsIgnoreCase(rawTarget)) {
            targetShip = resolveNearbyFleetTarget(ship, commandId);
            if (targetShip == null) {
                String none = USSCommand.SEND == commandId
                    ? "no nearby ship with free cargo space at a shared location - skipping"
                    : "no nearby ship with cargo at a shared location - skipping";
                m.log(ship, label + ": " + none);
                return false;
            }
        } else {
            targetShip = resolveFleetTarget(rawTarget);
            if (targetShip == null) {
                m.log(ship, label + ": no ship '" + rawTarget + "' in m fleet - skipping");
                return false;
            }
        }
        if (targetShip.getFlightId() != null && targetShip.getFlightId()
            .equals(ship.getFlightId())) {
            m.log(ship, label + ": the target is m ship - skipping");
            return false;
        }
        long power = ship.getLogisticsPower();
        if (power <= 0L) {
            m.log(ship, label + ": no logistics power (Cargo Drone Bay covers) - skipping");
            return false;
        }
        // A ship mid-MOVE is not properly at any location, even though its hover body already reads the
        // destination — the transfer waits until it settles.
        if (ship.isTraveling()) {
            m.log(ship, label + ": m ship is in transit - skipping");
            return false;
        }
        if (targetShip.isTraveling()) {
            m.log(ship, label + ": '" + targetShip.getName() + "' is in transit - skipping");
            return false;
        }
        if (!sharesLocation(ship, targetShip)) {
            m.log(ship, label + ": '" + targetShip.getName() + "' is not at a shared location - skipping");
            return false;
        }
        MTEUnstableSolarSystem.USSCargoTransferState state = new MTEUnstableSolarSystem.USSCargoTransferState();
        state.leg = USSCargoTransfer.arm(filter, amount, (int) USSConstants.transferTicksPerUnit(power));
        state.targetUuid = targetShip.getFlightId();
        state.targetName = targetShip.getName();
        m.cargoTransfers.put(ship.getFlightId(), state);
        String normFilter = USSCargoTransfer.normalizeFilter(filter);
        m.log(
            ship,
            label + ": transferring "
                + (amount < 0L ? "all" : String.valueOf(amount))
                + " units to '"
                + state.targetName
                + "' (filter '"
                + (normFilter.isEmpty() ? USSCargoTransfer.FILTER_ALL : normFilter)
                + "', logistics power "
                + power
                + ")");
        m.renderSync.syncFleetRenderBlock(); // the new transfer beam appears as soon as it starts (no ship-state change
                                             // to ride on)
        return true;
    }

    /**
     * A SEND / TAKE whose target is the STAR: the counterparty is the Stellar Injector's cargo buffer (the
     * injector's delivery point) — SEND moves the ship's cargo into the buffer, TAKE retrieves buffer cargo into
     * the ship. The ship must be at the star (its own location IS the star) and the star's Injector shell must
     * be FULLY BUILT (a shell under construction is not a delivery point).
     *
     * @param ship      the executing ship
     * @param commandId the command id ({@code USSCommand.SEND} or {@code USSCommand.TAKE})
     * @param amount    the unit limit (-1 = ALL)
     * @param filter    the material filter (null / empty / "*" = all)
     * @return true when the transfer started
     */
    boolean cargoTransferStartStar(VoidcraftActiveShip ship, int commandId, long amount, String filter) {
        String label = USSCommand.label(commandId);
        if (!m.uss.isIgnited()) {
            m.log(ship, label + ": the star is not ignited - skipping");
            return false;
        }
        if (!USSInfraBuild.isBuilt(
            m.uss.getInfrastructure(),
            USSInfraBuild.INJECTOR,
            USSInfraBuild.TARGET_STAR,
            -1,
            m.infrastructure.infraShellCapacity(USSInfraBuild.INJECTOR, USSInfraBuild.TARGET_STAR, -1))) {
            m.log(ship, label + ": the star's Stellar Injector shell is not fully built - skipping");
            return false;
        }
        if (ship.isTraveling()) {
            m.log(ship, label + ": m ship is in transit - skipping");
            return false;
        }
        if (locationOf(ship).getKind() != USSLocation.Kind.STAR) {
            m.log(ship, label + ": m ship is not at the star - skipping");
            return false;
        }
        long power = ship.getLogisticsPower();
        if (power <= 0L) {
            m.log(ship, label + ": no logistics power (Cargo Drone Bay covers) - skipping");
            return false;
        }
        MTEUnstableSolarSystem.USSCargoTransferState state = new MTEUnstableSolarSystem.USSCargoTransferState();
        state.leg = USSCargoTransfer.arm(filter, amount, (int) USSConstants.transferTicksPerUnit(power));
        state.starTarget = true;
        state.targetName = "the star's injector buffer";
        m.cargoTransfers.put(ship.getFlightId(), state);
        String normFilter = USSCargoTransfer.normalizeFilter(filter);
        m.log(
            ship,
            label + ": transferring "
                + (amount < 0L ? "all" : String.valueOf(amount))
                + " units to "
                + state.targetName
                + " (filter '"
                + (normFilter.isEmpty() ? USSCargoTransfer.FILTER_ALL : normFilter)
                + "', logistics power "
                + power
                + ")");
        m.renderSync.syncFleetRenderBlock();
        return true;
    }

    public boolean cargoTransferTick(VoidcraftActiveShip ship, int commandId) {
        if (ship == null) {
            return false;
        }
        MTEUnstableSolarSystem.USSCargoTransferState state = m.cargoTransfers.get(ship.getFlightId());
        if (state == null) {
            return false; // nothing in flight (a mid-transfer chunk reload degrades gracefully to DONE)
        }
        String label = USSCommand.label(commandId);
        if (state.starTarget) {
            // The star cannot leave: the transfer ends when the EXECUTING ship leaves the star or goes in transit.
            if (ship.isTraveling() || locationOf(ship).getKind() != USSLocation.Kind.STAR) {
                m.cargoTransfers.remove(ship.getFlightId());
                m.log(
                    ship,
                    label + ": the ship left the star - transfer over (" + state.leg.transferred() + " units moved)");
                m.renderSync.syncFleetRenderBlock();
                return false;
            }
            if (!ship.spendEnergy(ship.getLogisticsPower())) {
                return true; // stalled — keep polling
            }
            // SEND moves ship -> buffer; TAKE the inverse (the CALLER owns the direction).
            CargoHold source = commandId == USSCommand.SEND ? ship.getHold() : m.uss.getInjectorBuffer();
            CargoHold dest = commandId == USSCommand.SEND ? m.uss.getInjectorBuffer() : ship.getHold();
            if (source == null || dest == null) {
                m.cargoTransfers.remove(ship.getFlightId());
                m.log(ship, label + ": no cargo hold - transfer over (" + state.leg.transferred() + " units moved)");
                m.renderSync.syncFleetRenderBlock();
                return false;
            }
            USSCargoTransfer.Result result = state.leg.tick(source, dest);
            if (result.source != null) {
                if (commandId == USSCommand.SEND) {
                    ship.setHold(result.source);
                    ship.setCargo(USSShipCargo.cargoFromHold(result.source));
                } else {
                    m.uss = m.uss.withInjectorBuffer(result.source);
                }
            }
            if (result.target != null) {
                if (commandId == USSCommand.SEND) {
                    m.uss = m.uss.withInjectorBuffer(result.target);
                } else {
                    ship.setHold(result.target);
                    ship.setCargo(USSShipCargo.cargoFromHold(result.target));
                }
            }
            if (result.running) {
                return true;
            }
            m.cargoTransfers.remove(ship.getFlightId());
            m.log(
                ship,
                label + ": transfer over ("
                    + state.leg.transferred()
                    + " units moved"
                    + (result.reason == null ? "" : " - " + result.reason)
                    + ")");
            m.renderSync.syncFleetRenderBlock();
            return false;
        }
        VoidcraftActiveShip target = findFleetShip(state.targetUuid);
        if (target == null) {
            m.cargoTransfers.remove(ship.getFlightId());
            m.log(
                ship,
                label + ": '"
                    + state.targetName
                    + "' is no longer in the fleet - transfer over ("
                    + state.leg.transferred()
                    + " units moved)");
            m.renderSync.syncFleetRenderBlock(); // the transfer beam disappears as soon as it ends
            return false;
        }
        if (!sharesLocation(ship, target)) {
            m.cargoTransfers.remove(ship.getFlightId());
            m.log(
                ship,
                label + ": '"
                    + target.getName()
                    + "' left the shared location - transfer over ("
                    + state.leg.transferred()
                    + " units moved)");
            m.renderSync.syncFleetRenderBlock(); // the transfer beam disappears as soon as it ends
            return false;
        }
        // The shared location can still READ as shared while a ship is en route (its hover body reads the
        // destination) — a started MOVE leg ends the transfer.
        if (ship.isTraveling() || target.isTraveling()) {
            m.cargoTransfers.remove(ship.getFlightId());
            m.log(ship, label + ": a ship is in transit - transfer over (" + state.leg.transferred() + " units moved)");
            m.renderSync.syncFleetRenderBlock(); // the transfer beam disappears as soon as it ends
            return false;
        }
        // The transfer runs on the executor's energy buffer: a unit only moves while the buffer covers the
        // executor's logistics-power draw (the stall model).
        if (!ship.spendEnergy(ship.getLogisticsPower())) {
            return true; // stalled — keep polling
        }
        // SEND moves executing -> target; TAKE the inverse (the CALLER owns the direction).
        VoidcraftActiveShip sourceShip = commandId == USSCommand.SEND ? ship : target;
        VoidcraftActiveShip destShip = commandId == USSCommand.SEND ? target : ship;
        USSCargoTransfer.Result result = state.leg.tick(sourceShip.getHold(), destShip.getHold());
        if (result.source != null) {
            sourceShip.setHold(result.source);
            sourceShip.setCargo(USSShipCargo.cargoFromHold(result.source));
        }
        if (result.target != null) {
            destShip.setHold(result.target);
            destShip.setCargo(USSShipCargo.cargoFromHold(result.target));
        }
        if (result.running) {
            return true;
        }
        m.cargoTransfers.remove(ship.getFlightId());
        m.log(
            ship,
            label + ": transfer over ("
                + state.leg.transferred()
                + " units moved"
                + (result.reason == null ? "" : " - " + result.reason)
                + ")");
        m.renderSync.syncFleetRenderBlock(); // the transfer beam disappears as soon as it ends
        return false;
    }

    /**
     * Resolve a fleet target for a SEND / TAKE: a pure non-negative int in the fleet's index range = a fleet
     * slot (launch order); anything else = a case-insensitive ship name (first match).
     *
     * @param target the raw target param (already trimmed)
     * @return the target ship (null when unresolvable)
     */
    VoidcraftActiveShip resolveFleetTarget(String target) {
        try {
            int index = Integer.parseInt(target);
            if (index >= 0 && index < m.activeShips.size()) {
                return m.activeShips.get(index);
            }
            return null;
        } catch (NumberFormatException ignored) {
            // not an index - fall through to a name match
        }
        for (VoidcraftActiveShip s : m.activeShips) {
            if (s != null && s.getName()
                .equalsIgnoreCase(target)) {
                return s;
            }
        }
        return null;
    }

    /**
     * The {@code NEARBY} transfer target ({@link USSProgramDefaults#TARGET_NEARBY}): the first fleet ship in
     * fleet order that is not in transit, shares the executing ship's location, and is a viable counterparty —
     * a hold with cargo for {@code TAKE} (it is the source), free hold capacity for {@code SEND} (it is the
     * sink).
     *
     * @param ship      the executing ship
     * @param commandId the command id ({@code USSCommand.SEND} or {@code USSCommand.TAKE})
     * @return the target ship (null when no candidate qualifies)
     */
    VoidcraftActiveShip resolveNearbyFleetTarget(VoidcraftActiveShip ship, int commandId) {
        for (VoidcraftActiveShip s : m.activeShips) {
            if (s == null || s == ship || s.isTraveling()) {
                continue;
            }
            CargoHold hold = s.getHold();
            if (hold == null) {
                continue;
            }
            long units = USSCommand.SEND == commandId ? hold.remainingUnits() : hold.usedUnits();
            if (units <= 0L) {
                continue;
            }
            if (!sharesLocation(ship, s)) {
                continue;
            }
            return s;
        }
        return null;
    }

    /** @return the in-flight ship with the given uuid (null when none) */
    VoidcraftActiveShip findFleetShip(String uuid) {
        if (uuid == null) {
            return null;
        }
        for (VoidcraftActiveShip s : m.activeShips) {
            if (s != null && uuid.equals(s.getFlightId())) {
                return s;
            }
        }
        return null;
    }

    /**
     * The ship's EFFECTIVE point for location checks: its leg's destination while a WORK leg runs (a working
     * ship hovers at the destination; the server position lags at the departure point until the leg
     * completes), its position otherwise.
     */
    USSPosition effectivePoint(VoidcraftActiveShip ship) {
        if (ship == null) {
            return null;
        }
        if (ship.isLegActive() && USSWorkKind.isWork(ship.getLegWorkKind())) {
            return ship.getDestination();
        }
        return ship.getPosition();
    }

    /**
     * The ship's LOCATION (the shared-location rule): its body descriptor + effective point, with the fleet
     * snapshot (every in-flight ship's position) for the rendezvous scan.
     */
    USSLocation locationOf(VoidcraftActiveShip ship) {
        if (ship == null) {
            return USSLocation.none();
        }
        List<USSLocation.Entry> fleet = new ArrayList<USSLocation.Entry>(m.activeShips.size());
        for (VoidcraftActiveShip s : m.activeShips) {
            if (s != null) {
                fleet.add(new USSLocation.Entry(s.getFlightId(), s.getPosition()));
            }
        }
        return USSLocation
            .of(ship.isBodyStatic(), ship.getTargetPlanet(), effectivePoint(ship), fleet, ship.getFlightId());
    }

    /** @return true when the two ships share a location (the SEND / TAKE co-location rule) */
    boolean sharesLocation(VoidcraftActiveShip a, VoidcraftActiveShip b) {
        return USSLocation.shared(effectivePoint(a), locationOf(a), effectivePoint(b), locationOf(b));
    }

    // endregion

    /**
     * Spawn the finished Voidbase from a completed site (the base payload is the ship's mission blueprint - the
     * site's re-encoded blueprint when the ship carries no tag; the base stands at the anchor's band point).
     */
    void spawnBaseFromSite(USSBaseSite site, VoidcraftActiveShip ship) {
        USSBaseAnchor anchor = site.anchor();
        NBTTagCompound payload = ship != null ? ship.getPayload() : null;
        NBTTagCompound bpTag = (payload != null && payload.hasKey(VoidcraftNbt.TAG_BUILD_BLUEPRINT))
            ? payload.getCompoundTag(VoidcraftNbt.TAG_BUILD_BLUEPRINT)
            : siteBlueprintPayload(site);
        String uuid = bpTag.getString(VoidcraftNbt.TAG_UUID);
        if (uuid.isEmpty()) {
            uuid = ItemVoidbaseBlueprint.newUuid();
            bpTag.setString(VoidcraftNbt.TAG_UUID, uuid);
        }
        USSPosition hover = m.fleet.anchorHoverPoint(anchor);
        VoidcraftActiveShip entity = VoidcraftActiveShip
            .spawnBase(uuid, site.name(), bpTag, anchor, ship != null ? ship.getSeed() : 0, hover);
        m.spawnBase(entity);
    }

    /** The site's blueprint re-encoded as a base payload tag (the fallback when the completing ship carries none). */
    NBTTagCompound siteBlueprintPayload(USSBaseSite site) {
        NBTTagCompound payload = new NBTTagCompound();
        // The uuid slot stays empty — spawnBaseFromSite mints (and persists) the base identity.
        VoidcraftNbt.write(payload, site.blueprint(), "", site.name(), site.createdAt());
        return payload;
    }

    public boolean repairStart(VoidcraftActiveShip ship, String target) {
        if (ship == null || !ship.isBase()) {
            return false; // a repair bay is a station capability (a flying ship has no bay)
        }
        if (m.repairs.containsKey(ship.getFlightId())) {
            m.log(ship, "REPAIR: a repair is already in flight - skipping");
            return false;
        }
        String raw = (target == null) ? "" : target.trim();
        VoidcraftActiveShip targetShip;
        if (raw.isEmpty() || USSCommandRepair.TARGET_SELF.equalsIgnoreCase(raw)) {
            targetShip = ship; // the station repairs itself
        } else {
            targetShip = resolveFleetTarget(raw); // fleet index or name, like SEND / TAKE
        }
        if (targetShip == null) {
            m.log(ship, "REPAIR: no fleet member '" + raw + "' to repair - skipping");
            return false;
        }
        if (targetShip != ship && !sharesLocation(ship, targetShip)) {
            m.log(ship, "REPAIR: '" + targetShip.getName() + "' is not at a shared location - skipping");
            return false;
        }
        if (targetShip.getIntegrity() >= targetShip.maxIntegrity()) {
            m.log(ship, "REPAIR: '" + targetShip.getName() + "' is at full integrity - skipping");
            return false;
        }
        if (ship.getEnergy() < USSConstants.REPAIR_DRAW && ship.getEnergyGen() < USSConstants.REPAIR_DRAW) {
            m.log(ship, "REPAIR: not enough energy for the " + USSConstants.REPAIR_DRAW + " EU draw - skipping");
            return false;
        }
        MTEUnstableSolarSystem.USSRepairState state = new MTEUnstableSolarSystem.USSRepairState();
        state.ticks = 0;
        state.targetUuid = targetShip.getFlightId();
        m.repairs.put(ship.getFlightId(), state);
        m.log(
            ship,
            "REPAIR: repairing '" + targetShip.getName()
                + "' ("
                + targetShip.getIntegrity()
                + "/"
                + targetShip.maxIntegrity()
                + " integrity, "
                + repairRate(ship)
                + " per second at "
                + USSConstants.REPAIR_DRAW
                + " EU each)");
        return true;
    }

    public boolean repairTick(VoidcraftActiveShip ship) {
        if (ship == null) {
            return false;
        }
        MTEUnstableSolarSystem.USSRepairState state = m.repairs.get(ship.getFlightId());
        if (state == null) {
            return false; // nothing in flight (the command DONEs)
        }
        VoidcraftActiveShip target = findFleetShip(state.targetUuid);
        if (target == null) {
            m.repairs.remove(ship.getFlightId());
            m.log(ship, "REPAIR: the target left the fleet - repair over");
            return false;
        }
        if (target != ship && !sharesLocation(ship, target)) {
            m.repairs.remove(ship.getFlightId());
            m.log(ship, "REPAIR: '" + target.getName() + "' left the shared location - repair over");
            return false;
        }
        if (target.getIntegrity() >= target.maxIntegrity()) {
            m.repairs.remove(ship.getFlightId());
            m.log(ship, "REPAIR: '" + target.getName() + "' is at full integrity - repair over");
            return false;
        }
        state.ticks++;
        if (state.ticks >= VoidcraftActiveShip.TICKS_PER_INTEGRITY) {
            state.ticks = 0;
            // The station's repair rate per second (the sum of its repair bays: Mk I 1, Mk II 4, Mk III 16), each
            // point paid at the boundary: a buffer that cannot cover a point stops m second's repair there (the
            // draw retries at the next boundary).
            long rate = repairRate(ship);
            for (long i = 0; i < rate && target.getIntegrity() < target.maxIntegrity(); i++) {
                if (!ship.spendEnergy(USSConstants.REPAIR_DRAW)) {
                    break;
                }
                target.repair(1);
            }
        }
        return target.getIntegrity() < target.maxIntegrity();
    }

    /** The station's repair rate (integrity per second) from its blueprint's repair bays; at least 1. */
    static long repairRate(VoidcraftActiveShip ship) {
        VoidcraftBlueprint blueprint = VoidcraftNbt.readBase(ship.getPayload());
        return blueprint == null ? 1L : Math.max(1L, blueprint.repairRate());
    }

    public boolean stabilizeStart(VoidcraftActiveShip ship, long ticks) {
        if (ship == null || !ship.isBase()) {
            return false; // the matrix is a station capability (a flying ship carries no matrix)
        }
        if (m.stabilizes.containsKey(ship.getFlightId())) {
            m.log(ship, "STABILIZE: a stabilization window is already in flight - skipping");
            return false;
        }
        VoidcraftBlueprint blueprint = VoidcraftNbt.readBase(ship.getPayload());
        if (blueprint == null || blueprint.count(VoidcraftComponent.STABILIZATION_MATRIX) <= 0) {
            m.log(ship, "STABILIZE: no Stabilization Matrix in the blueprint - skipping");
            return false;
        }
        USSBaseAnchor anchor = ship.getAnchor();
        if (anchor == null || !anchor.isRipple()) {
            m.log(ship, "STABILIZE: the base is not anchored to a ripple - skipping");
            return false;
        }
        int index = anchor.index();
        USSRippleField field = m.getRippleField();
        if (m.uss == null || field == null
            || index < 0
            || index >= field.size()
            || !m.uss.isRippleScanned(index)
            || !field.isRipple(index)) {
            m.log(ship, "STABILIZE: the anchor ripple is not revealed - skipping");
            return false;
        }
        long capacity = USSInfraBuild.rippleCapacity();
        long built = m.uss.getInfrastructure()
            .count(USSInfraBuild.key(USSInfraBuild.STABILIZER, USSInfraBuild.TARGET_RIPPLE, index));
        if (capacity <= 0L || built < capacity) {
            m.log(ship, "STABILIZE: no built Continuum Stabilizer on the anchor ripple - skipping");
            return false;
        }
        CargoHold hold = ship.getHold();
        long umv = hold != null ? hold.itemsOf(USSConstants.FIELD_GENERATOR_UMV) : 0L;
        long uxv = hold != null ? hold.itemsOf(USSConstants.FIELD_GENERATOR_UXV) : 0L;
        if (!USSStabilize.hasFieldGenerators(umv, uxv)) {
            m.log(ship, "STABILIZE: no Field Generators on board - skipping");
            return false;
        }
        USSStabilize.Session session = new USSStabilize.Session();
        session.ticks = ticks;
        session.fieldGeneratorTicks = 0L;
        session.weight = 0;
        m.stabilizes.put(ship.getFlightId(), session);
        m.log(
            ship,
            "STABILIZE: stabilizing the anchor ripple for " + ticks
                + " ticks (one Field Generator per "
                + USSConstants.STABILIZE_FIELD_GENERATOR_INTERVAL_TICKS
                + " ticks)");
        return true;
    }

    public boolean stabilizeTick(VoidcraftActiveShip ship) {
        if (ship == null) {
            return false;
        }
        USSStabilize.Session session = m.stabilizes.get(ship.getFlightId());
        if (session == null) {
            return false; // nothing in flight (the command DONEs)
        }
        CargoHold hold = ship.getHold();
        long umv = hold != null ? hold.itemsOf(USSConstants.FIELD_GENERATOR_UMV) : 0L;
        long uxv = hold != null ? hold.itemsOf(USSConstants.FIELD_GENERATOR_UXV) : 0L;
        boolean paid = ship.spendEnergy(USSConstants.STABILIZE_ENERGY_PER_TICK);
        USSStabilize.TickResult result = USSStabilize.tick(session, paid, umv, uxv);
        if (result.consumeUxv) {
            ship.setHold(
                ship.getHold()
                    .removeItem(USSConstants.FIELD_GENERATOR_UXV, 1L));
        } else if (result.consumeUmv) {
            ship.setHold(
                ship.getHold()
                    .removeItem(USSConstants.FIELD_GENERATOR_UMV, 1L));
        }
        if (!result.running) {
            m.stabilizes.remove(ship.getFlightId());
            m.log(ship, "STABILIZE: stabilization window complete (weight " + session.weight + ")");
            return false;
        }
        return true;
    }

    /**
     * The expiry weight read (the matrix's effective weight at star expiry): the sum of the last-consumed Field
     * Generator weights over ALL live STABILIZE windows (multiple bases stabilize concurrently; the weights sum).
     */
    int stabilizeWeightSum() {
        int sum = 0;
        for (USSStabilize.Session session : m.stabilizes.values()) {
            if (session != null) {
                sum += session.weight;
            }
        }
        return sum;
    }
}
