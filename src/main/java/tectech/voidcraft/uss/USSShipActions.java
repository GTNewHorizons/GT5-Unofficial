package tectech.voidcraft.uss;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;

import tectech.voidcraft.item.ItemVoidbaseBlueprint;
import tectech.voidcraft.ship.VoidcraftBlueprint;
import tectech.voidcraft.ship.VoidcraftComponent;
import tectech.voidcraft.ship.VoidcraftNbt;

/**
 * {@link USSShipActions} is the work actions layer behind the pilot seams for ships and stations. Construction,
 * ship-to-ship cargo transfer, repair, and stabilization are included.
 *
 * <p>
 * The actions are split out of {@link MTEUnstableSolarSystem}. The machine state is owned by
 * {@link MTEUnstableSolarSystem}, and the behavior is in this class. State is read and written through {@link #m}.
 */
final class USSShipActions {

    /** The machine associated with this action state. */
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
        // The base infrastructure cargo uses the dedicated cargo storage keys. The cargo is delivered to the site
        // without pacing and is received by the finished base storage at spawn. The cargo does not enter the parts
        // transfer total.
        m.infrastructure.deliverInfraCargo(ship, site);
        // The parts to deposit are capped per parts-list key by the site remaining need and cargo storage content. A
        // part already satisfied by another Constructor is skipped and stays on board.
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
            // Zero parts are to transfer because cargo storage has zero mission parts or every part is delivered. If
            // the site is complete, the base is spawned. Otherwise, the site is unchanged.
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
            return true; // the first command tick is DONE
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
        // The site is absent, or the construction leg is inactive because the site is complete or the base is in place.
        // The command is done.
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
            // The site is complete or a base already stands. The construction leg is ended and the base is spawned. The
            // spawn is a no-op when a base already stands.
            site.finishConstructLeg();
            spawnBaseFromSite(site, ship);
            m.renderSync.syncFleetRenderBlock();
            return false;
        }
        // The construction leg draw is paid from the executor energy buffer. The site countdown and part deposits
        // advance only while the buffer covers the draw.
        if (!ship.spendEnergy(USSConstants.CONSTRUCT_ENERGY_PER_TICK)) {
            return true; // stalled. Command polling is active
        }
        site.tickConstruct();
        // One part is deposited per ticksPerItem ticks. The countdown hits a pacing multiple on every deposit tick,
        // including the final 0, so exactly the required number of deposits is performed.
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
            // The leg countdown is 0 before the site is filled because the parts covered less than the remaining need.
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
     * One part is deposited from ship cargo storage into the site. The first parts-list key with remaining site need
     * and cargo storage content is selected. Unknown keys and saturated keys are skipped.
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

    /** Returns the total remaining part count for the site across all keys, or 0 when the site is complete. */
    long siteRemainingTotal(USSBaseSite site) {
        long total = 0L;
        for (java.util.Map.Entry<String, Long> entry : site.blueprint()
            .partsList()
            .entrySet()) {
            total += site.remaining(entry.getKey());
        }
        return total;
    }

    /**
     * Returns the log suffix for parts remaining on the ship for the mission, or an empty string when the ship has zero
     * mission parts.
     */
    String buildLeftoverLog(VoidcraftActiveShip ship) {
        long parts = partsRemainderOnBoard(ship);
        return parts > 0L ? " (" + parts + " parts remain on board)" : "";
    }

    /**
     * Returns the constructor parts remaining on the ship for the mission. Parts-list keys present in cargo storage are
     * counted. A ship without a blueprint mission has 0.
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

    // region ship-to-ship cargo transfer (SEND / TAKE through the USSPilotWorld seams)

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
        // A ship in a MOVE leg is not at a settled location, even though the hover body reads the destination. The
        // transfer waits until the ship is settled.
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
        m.renderSync.syncFleetRenderBlock(); // the new transfer beam appears as soon as the transfer starts, and the
                                             // ship state is unchanged
        return true;
    }

    /**
     * A SEND or TAKE transfer with the star as target uses the Stellar Injector cargo buffer as counterparty. SEND
     * cargo is moved from the ship into the buffer, and TAKE cargo is moved from the buffer into the ship. The ship
     * must be at the star, and the Stellar Injector shell must be fully built. A shell under construction is not a
     * delivery point.
     *
     * @param ship      the executing ship
     * @param commandId the command id, {@code USSCommand.SEND} or {@code USSCommand.TAKE}
     * @param amount    the unit limit, or -1 for all units
     * @param filter    the material filter, or null, empty, or * for all materials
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
            return false; // the transfer is absent after a mid-transfer chunk reload, and the command is DONE
        }
        String label = USSCommand.label(commandId);
        if (state.starTarget) {
            // The star is fixed. The transfer ends when the EXECUTING ship leaves the star or is in transit.
            if (ship.isTraveling() || locationOf(ship).getKind() != USSLocation.Kind.STAR) {
                m.cargoTransfers.remove(ship.getFlightId());
                m.log(
                    ship,
                    label + ": the ship left the star - transfer over (" + state.leg.transferred() + " units moved)");
                m.renderSync.syncFleetRenderBlock();
                return false;
            }
            if (!ship.spendEnergy(ship.getLogisticsPower())) {
                return true; // stalled. keep polling
            }
            // SEND cargo is moved from ship to buffer, and TAKE cargo is moved in the inverse direction. The direction
            // is set by the caller.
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
            m.renderSync.syncFleetRenderBlock(); // the transfer beam disappears as soon as the transfer ends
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
            m.renderSync.syncFleetRenderBlock(); // the transfer beam disappears as soon as the transfer ends
            return false;
        }
        // The shared location can still read as shared while a ship is en route, because the hover body reads the
        // destination. The transfer ends when a ship starts a MOVE leg.
        if (ship.isTraveling() || target.isTraveling()) {
            m.cargoTransfers.remove(ship.getFlightId());
            m.log(ship, label + ": a ship is in transit - transfer over (" + state.leg.transferred() + " units moved)");
            m.renderSync.syncFleetRenderBlock(); // the transfer beam disappears as soon as the transfer ends
            return false;
        }
        // The transfer draw is paid from the executor energy buffer. A unit is moved only while the buffer covers the
        // logistics-power draw.
        if (!ship.spendEnergy(ship.getLogisticsPower())) {
            return true; // stalled. keep polling
        }
        // SEND cargo is moved from the executing ship to the target, and TAKE cargo is moved in the inverse direction.
        // The direction is set by the caller.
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
        m.renderSync.syncFleetRenderBlock(); // the transfer beam disappears as soon as the transfer ends
        return false;
    }

    /**
     * A non-negative integer target in the fleet index range is a fleet slot in launch order. Any other target is a
     * case-insensitive ship name, and the first match is selected.
     *
     * @param target the raw target parameter, already trimmed
     * @return the target ship, or null when the target cannot be resolved
     */
    VoidcraftActiveShip resolveFleetTarget(String target) {
        try {
            int index = Integer.parseInt(target);
            if (index >= 0 && index < m.activeShips.size()) {
                return m.activeShips.get(index);
            }
            return null;
        } catch (NumberFormatException ignored) {
            // The target is not an index, so a name match is attempted.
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
     * The NEARBY transfer target is the first fleet ship in fleet order that is not in transit, has a shared location
     * with the executing ship, and is a viable counterparty. For TAKE, the candidate cargo storage has cargo and is the
     * source. For SEND, the candidate cargo storage has free capacity and is the sink.
     *
     * @param ship      the executing ship
     * @param commandId the command id, {@code USSCommand.SEND} or {@code USSCommand.TAKE}
     * @return the target ship, or null when the candidate list is empty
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

    /** Returns the in-flight ship with the given UUID, or null when the UUID is absent from the fleet. */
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
     * Returns the effective point for location checks. During a WORK leg, the leg destination is used, and the server
     * position is at the departure point until the leg completes. Otherwise, the ship position is used.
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
     * Returns the ship LOCATION for the shared-location rule. The location has the body descriptor and effective point,
     * plus the fleet snapshot of every in-flight ship position for the rendezvous scan.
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

    /** Returns true when the two ships share a location for SEND and TAKE. */
    boolean sharesLocation(VoidcraftActiveShip a, VoidcraftActiveShip b) {
        return USSLocation.shared(effectivePoint(a), locationOf(a), effectivePoint(b), locationOf(b));
    }

    // endregion

    /**
     * The finished Voidbase is spawned from a completed site. The base payload is the ship mission blueprint when
     * present, or the site blueprint re-encoded as a base payload. The base is at the anchor band point.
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

    /**
     * Returns the site blueprint re-encoded as a base payload tag. This is the fallback when the completing ship
     * payload is absent.
     */
    NBTTagCompound siteBlueprintPayload(USSBaseSite site) {
        NBTTagCompound payload = new NBTTagCompound();
        // The uuid slot is empty. The base identity is minted and persisted by spawnBaseFromSite.
        VoidcraftNbt.write(payload, site.blueprint(), "", site.name(), site.createdAt());
        return payload;
    }

    public boolean repairStart(VoidcraftActiveShip ship, String target) {
        if (ship == null || !ship.isBase()) {
            return false; // A repair bay is a station capability, and repair bays are absent on a flying ship
        }
        if (m.repairs.containsKey(ship.getFlightId())) {
            m.log(ship, "REPAIR: a repair is already in flight - skipping");
            return false;
        }
        String raw = (target == null) ? "" : target.trim();
        VoidcraftActiveShip targetShip;
        if (raw.isEmpty() || USSCommandRepair.TARGET_SELF.equalsIgnoreCase(raw)) {
            targetShip = ship; // the station is the repair target
        } else {
            targetShip = resolveFleetTarget(raw); // the target is a fleet index or name, as for SEND and TAKE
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
            return false; // the repair is absent, and the command is DONE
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
            // The station repair rate per second is the sum of the repair bays: Mk I 1, Mk II 4, Mk III 16. Each point
            // is paid at the boundary. Repair for that second is stopped when a buffer cannot cover a point. The draw
            // is retried at the next boundary.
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

    /**
     * Returns the station repair rate in integrity per second from the blueprint repair bays. The rate has a minimum of
     * 1.
     */
    static long repairRate(VoidcraftActiveShip ship) {
        VoidcraftBlueprint blueprint = VoidcraftNbt.readBase(ship.getPayload());
        return blueprint == null ? 1L : Math.max(1L, blueprint.repairRate());
    }

    public boolean stabilizeStart(VoidcraftActiveShip ship, long ticks) {
        if (ship == null || !ship.isBase()) {
            return false; // The matrix is a station capability, and matrices are absent on a flying ship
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
            return false; // the stabilization window is absent, and the command is DONE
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
     * Returns the expiry weight read for the matrix at star expiry. The weight is the sum of the last-consumed Field
     * Generator weights over all live STABILIZE windows. Multiple bases are stabilizing concurrently, and the weights
     * are summed.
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
