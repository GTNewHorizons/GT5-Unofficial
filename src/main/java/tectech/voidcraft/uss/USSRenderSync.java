package tectech.voidcraft.uss;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import tectech.thing.block.TileEntityEyeOfHarmony;
import tectech.thing.casing.TTCasingsContainer;
import tectech.voidcraft.VoidcraftLog;
import tectech.voidcraft.loader.VoidcraftLoader;
import tectech.voidcraft.render.TileEntityVoidcraftShip;
import tectech.voidcraft.ship.VoidcraftBlueprint;

/** Render state is synchronized between the server and client through the machine. */
final class USSRenderSync {

    /** The machine this belongs to. */
    final MTEUnstableSolarSystem m;

    USSRenderSync(MTEUnstableSolarSystem m) {
        this.m = m;
    }

    // endregion

    /**
     * The render block is placed 32 blocks behind the controller.
     *
     * <p>
     * The shared {@link TileEntityEyeOfHarmony} render TE uses the star tier and the Voidcraft space-shell radius.
     *
     * <p>
     * The legacy EoH dome radius remains at its 12.95 default.
     */
    void createRenderBlock(int tier) {
        IGregTechTileEntity gregTechTileEntity = m.getBaseMetaTileEntity();
        if (gregTechTileEntity == null) return;

        World world = gregTechTileEntity.getWorld();
        int[] pos = starRenderPos();
        if (world == null || pos == null) return;
        int sx = pos[0];
        int sy = pos[1];
        int sz = pos[2];

        Block existing = world.getBlock(sx, sy, sz);
        if (existing == TTCasingsContainer.eyeOfHarmonyRenderBlock) {
            world.setBlockToAir(sx, sy, sz);
        } else if (!existing.isAir(world, sx, sy, sz)) {
            return;
        }
        world.setBlock(sx, sy, sz, TTCasingsContainer.eyeOfHarmonyRenderBlock);
        TileEntity placed = world.getTileEntity(sx, sy, sz);
        TileEntityEyeOfHarmony rendererTileEntity = placed instanceof TileEntityEyeOfHarmony
            ? (TileEntityEyeOfHarmony) placed
            : null;

        if (rendererTileEntity != null) {
            rendererTileEntity.setTier(tier);
            // A Voidcraft star: the renderer takes the USS path even for a system without planets.
            rendererTileEntity.setUss(true);
            rendererTileEntity.setStarSize(USSPlanets.starRenderSize(m.uss.getStarSize()));
            // Star colors use the registered definition or the legacy orange fallback
            rendererTileEntity.setStarColor(USSStarColor.colorFor(USSStarRegistry.byType(m.uss.getStarType())));
            rendererTileEntity
                .setStarShellColor(USSStarColor.shellColorFor(USSStarRegistry.byType(m.uss.getStarType())));
            // Halo star flags use the description packet for chunk reloads
            rendererTileEntity.setStarHalo(USSStarColor.isHaloStar(m.uss.getStarType()));
            // Custom render geometry uses the description packet for chunk reloads
            rendererTileEntity
                .setStarRenderType(USSStarColor.renderTypeFor(USSStarRegistry.byType(m.uss.getStarType())));
            rendererTileEntity.setStarLifespanRemaining(
                m.uss.getLifespanRemaining(),
                gregTechTileEntity.getWorld()
                    .getTotalWorldTime());
            // The Voidcraft space shell doubles while star and planet sizes stay unchanged
            rendererTileEntity.setDomeRadius(USSConstants.SPACE_SHELL_RADIUS);
            // Planet specs are deterministic from star type and ignition timestamp
            rendererTileEntity.setPlanets(planetSpecsFor(m.getPlanets()));
            rendererTileEntity.setUssOrbitTime(
                m.uss.getVirtualTime(),
                gregTechTileEntity.getWorld()
                    .getTotalWorldTime());
        }
        // Tile data reaches nearby players through markBlockForUpdate in 1.7.10
        world.markBlockForUpdate(sx, sy, sz);
    }

    int[] starRenderPos() {
        IGregTechTileEntity mte = m.getBaseMetaTileEntity();
        if (mte == null) {
            return null;
        }
        ForgeDirection back = m.getExtendedFacing()
            .getRelativeBackInWorld();
        return new int[] { mte.getXCoord() + 32 * back.offsetX, mte.getYCoord() + 32 * back.offsetY,
            mte.getZCoord() + 32 * back.offsetZ };
    }

    /** @return true when our star render block currently stands at {@link #starRenderPos()}. */
    boolean hasRenderBlock() {
        IGregTechTileEntity mte = m.getBaseMetaTileEntity();
        int[] pos = starRenderPos();
        if (mte == null || pos == null || mte.getWorld() == null) {
            return false;
        }
        return mte.getWorld()
            .getBlock(pos[0], pos[1], pos[2]) == TTCasingsContainer.eyeOfHarmonyRenderBlock;
    }

    /**
     * The full star render state is re-asserted through one description packet.
     *
     * <p>
     * Default star data is used until the next re-assert if the packet does not arrive.
     */
    static final long STAR_SYNC_HEARTBEAT_TICKS = 200L;

    /** Re-send when the client's extrapolated lifespan is off by more than this (a stellar-acceleration drain). */
    static final long STAR_SYNC_LIFESPAN_DRIFT = 20L;

    /** Re-send when the client's extrapolated orbit clock is off by more than this (an accelerated clock). */
    static final long STAR_SYNC_ORBIT_DRIFT = 2L;

    /** The render tile entity, signature and world tick of the last star sync (see {@link #reapplyStarRenderState}). */
    TileEntityEyeOfHarmony lastStarSyncTe;

    long lastStarSyncSignature;

    long lastStarSyncTick = Long.MIN_VALUE;

    void reapplyStarRenderState() {
        IGregTechTileEntity mte = m.getBaseMetaTileEntity();
        if (mte == null || !m.animationsEnabled || m.uss == null || !m.uss.isIgnited()) {
            return;
        }
        int[] pos = starRenderPos();
        if (pos == null) {
            return;
        }
        int sx = pos[0];
        int sy = pos[1];
        int sz = pos[2];
        TileEntity found = mte.getWorld()
            .getTileEntity(sx, sy, sz);
        if (!(found instanceof TileEntityEyeOfHarmony te)) {
            return;
        }
        final long now = mte.getWorld()
            .getTotalWorldTime();
        final int tier = USSConstants.clampTier(m.spacetimeCompressionFieldMetadata);
        long signature = m.uss.getStarType()
            .ordinal();
        signature = signature * 31 + m.uss.getIgnitedAt();
        signature = signature * 31 + tier;
        signature = signature * 31 + Double.doubleToLongBits(m.uss.getStarSize());
        signature = signature * 31 + (m.animationsEnabled ? 1 : 0);
        final long lifespanDrift = Math.abs(te.getStarLifespanRemaining() - m.uss.getLifespanRemaining());
        final long orbitDrift = Math
            .abs(te.getUssOrbitTime() + (now - te.getUssSyncedWorldTime()) - m.uss.getVirtualTime());
        final boolean due = te != lastStarSyncTe || signature != lastStarSyncSignature
            || lastStarSyncTick == Long.MIN_VALUE
            || now - lastStarSyncTick >= STAR_SYNC_HEARTBEAT_TICKS
            || now < lastStarSyncTick
            || lifespanDrift > STAR_SYNC_LIFESPAN_DRIFT
            || orbitDrift > STAR_SYNC_ORBIT_DRIFT;
        if (!due) {
            return;
        }
        lastStarSyncTe = te;
        lastStarSyncSignature = signature;
        lastStarSyncTick = now;
        te.setUss(true);
        te.setTier(tier);
        te.setStarSize(USSPlanets.starRenderSize(m.uss.getStarSize()));
        te.setStarColor(USSStarColor.colorFor(USSStarRegistry.byType(m.uss.getStarType())));
        te.setStarShellColor(USSStarColor.shellColorFor(USSStarRegistry.byType(m.uss.getStarType())));
        te.setStarHalo(USSStarColor.isHaloStar(m.uss.getStarType()));
        te.setStarRenderType(USSStarColor.renderTypeFor(USSStarRegistry.byType(m.uss.getStarType())));
        te.setStarLifespanRemaining(m.uss.getLifespanRemaining(), now);
        te.setDomeRadius(USSConstants.SPACE_SHELL_RADIUS);
        te.setPlanets(planetSpecsFor(m.getPlanets()));
        te.setUssOrbitTime(
            m.uss.getVirtualTime(),
            mte.getWorld()
                .getTotalWorldTime());
        mte.getWorld()
            .markBlockForUpdate(sx, sy, sz);
    }

    /** Planet render specs are converted for the shared EoH render TE. */
    static List<TileEntityEyeOfHarmony.PlanetSpec> planetSpecsFor(List<USSPlanets.USSPlanet> planets) {
        List<TileEntityEyeOfHarmony.PlanetSpec> specs = new ArrayList<>();
        for (USSPlanets.USSPlanet planet : planets) {
            final String ringTexture = planet.hasRing && planet.ringVariant > 0
                ? "textures/uss/rings/" + planet.definition.getTier()
                    .ringDir() + "/" + planet.ringVariant + ".png"
                : "";
            specs.add(
                new TileEntityEyeOfHarmony.PlanetSpec(
                    planet.definition.getTexture(),
                    (float) planet.distance,
                    (float) planet.scale,
                    (float) planet.orbitSpeed,
                    (float) planet.rotationSpeed,
                    (float) planet.xAngle,
                    (float) planet.zAngle,
                    USSPlanetColor.colorFor(planet.definition),
                    ringTexture));
        }
        return specs;
    }

    void destroyRenderBlock() {
        IGregTechTileEntity gregTechTileEntity = m.getBaseMetaTileEntity();
        if (gregTechTileEntity == null || gregTechTileEntity.getWorld() == null) return;

        int[] pos = starRenderPos();
        if (pos != null && hasRenderBlock()) {
            gregTechTileEntity.getWorld()
                .setBlockToAir(pos[0], pos[1], pos[2]);
        }
        m.gatewayBlocks.clear();
        m.bayBlocks.clear();
        syncFleetRenderBlock();
    }

    List<float[]> revealedRipplePositions() {
        List<float[]> out = new ArrayList<>();
        USSRippleField field = m.getRippleField();
        if (field == null || m.uss == null) {
            return out;
        }
        for (int index : m.uss.getScannedRipples()) {
            if (index >= 0 && index < field.size() && field.isRipple(index)) {
                USSPosition p = field.positionOf(index);
                out.add(new float[] { (float) p.x(), (float) p.y(), (float) p.z() });
            }
        }
        return out;
    }

    /** Dyson Swarm state is pushed to the star render block for the client. */
    void syncStarRenderBlock() {
        IGregTechTileEntity mte = m.getBaseMetaTileEntity();
        if (mte == null || !m.animationsEnabled) {
            return;
        }
        int x = mte.getXCoord();
        int y = mte.getYCoord();
        int z = mte.getZCoord();
        int sx = (int) (x + 32 * m.getExtendedFacing()
            .getRelativeBackInWorld().offsetX);
        int sy = (int) (y + 32 * m.getExtendedFacing()
            .getRelativeBackInWorld().offsetY);
        int sz = (int) (z + 32 * m.getExtendedFacing()
            .getRelativeBackInWorld().offsetZ);
        TileEntityEyeOfHarmony te = (TileEntityEyeOfHarmony) mte.getWorld()
            .getTileEntity(sx, sy, sz);
        if (te == null || m.uss == null || !m.uss.isIgnited()) {
            return;
        }
        long capacity = USSInfra.starSatelliteCapacity(USSPlanets.starRenderSize(m.uss.getStarSize()));
        long count = m.uss.getInfrastructure()
            .count(USSInfrastructure.DYSON_STAR_KEY);
        te.setDysonSwarm(count, capacity);
        te.setStarSize(USSPlanets.starRenderSize(m.uss.getStarSize()));
        te.setInfraShell(starInfraShellType(), starInfraShellCount(), starInfraShellCapacity());
        te.setUssOrbitTime(
            m.uss.getVirtualTime(),
            mte.getWorld()
                .getTotalWorldTime());
        mte.getWorld()
            .markBlockForUpdate(sx, sy, sz);
        int[] anchor = m.shipAnchorPos(mte);
        TileEntity fleetTe = mte.getWorld()
            .getTileEntity(anchor[0], anchor[1], anchor[2]);
        if (fleetTe instanceof TileEntityVoidcraftShip) {
            ((TileEntityVoidcraftShip) fleetTe).setRippleInfraShells(rippleInfraShells());
            mte.getWorld()
                .markBlockForUpdate(anchor[0], anchor[1], anchor[2]);
        }
    }

    double starShellRenderSize() {
        double original = USSPlanets.sampleStarSize(m.uss.getStarType(), m.uss.getIgnitedAt());
        return USSPlanets.starRenderSize(original > 0.0 ? original : m.uss.getStarSize());
    }

    int starInfraShellType() {
        if (m.uss == null || !m.uss.isIgnited()) {
            return -1;
        }
        USSInfrastructure infra = m.uss.getInfrastructure();
        long injector = infra.count(USSInfraBuild.key(USSInfraBuild.INJECTOR, USSInfraBuild.TARGET_STAR, -1));
        long lens = infra.count(USSInfraBuild.key(USSInfraBuild.LENS, USSInfraBuild.TARGET_STAR, -1));
        if (injector > 0L) {
            return USSInfraBuild.INJECTOR;
        }
        if (lens > 0L) {
            return USSInfraBuild.LENS;
        }
        return -1;
    }

    /**
     * @return the built unit count of the star's non-Dyson infrastructure shell (0 when none)
     */
    long starInfraShellCount() {
        int type = starInfraShellType();
        if (type < 0) {
            return 0L;
        }
        return m.uss.getInfrastructure()
            .count(USSInfraBuild.key(type, USSInfraBuild.TARGET_STAR, -1));
    }

    /**
     * @return the build capacity of the star's non-Dyson infrastructure shell (0 when none)
     */
    long starInfraShellCapacity() {
        int type = starInfraShellType();
        if (type < 0) {
            return 0L;
        }
        return USSInfraBuild.starCapacity(type, starShellRenderSize());
    }

    List<float[]> rippleInfraShells() {
        List<float[]> out = new ArrayList<>();
        if (m.uss == null || !m.uss.isIgnited()) {
            return out;
        }
        USSRippleField field = m.getRippleField();
        if (field == null) {
            return out;
        }
        long capacity = USSInfraBuild.rippleCapacity();
        String ripplePrefix = USSInfraBuild.prefix(USSInfraBuild.STABILIZER) + "ripple:";
        for (Map.Entry<String, Long> entry : m.uss.getInfrastructure()
            .counts()
            .entrySet()) {
            String k = entry.getKey();
            if (!k.startsWith(ripplePrefix) || entry.getValue() <= 0L) {
                continue;
            }
            int index;
            try {
                index = Integer.parseInt(k.substring(ripplePrefix.length()));
            } catch (NumberFormatException e) {
                continue;
            }
            if (index < 0 || index >= field.size()) {
                continue;
            }
            if (!m.uss.getScannedRipples()
                .contains(index)) {
                continue;
            }
            USSPosition p = field.positionOf(index);
            out.add(
                new float[] { (float) p.x(), (float) p.y(), (float) p.z(), (float) entry.getValue(),
                    (float) capacity });
        }
        return out;
    }

    void syncOrbitClock() {
        IGregTechTileEntity base = m.getBaseMetaTileEntity();
        if (base == null) {
            return;
        }
        World world = base.getWorld();
        if (world == null || world.isRemote || m.uss == null || !m.uss.isIgnited()) {
            return;
        }
        long orbitTime = m.uss.getVirtualTime();
        long worldTime = world.getTotalWorldTime();
        int sx = (int) (base.getXCoord() + 32 * m.getExtendedFacing()
            .getRelativeBackInWorld().offsetX);
        int sy = (int) (base.getYCoord() + 32 * m.getExtendedFacing()
            .getRelativeBackInWorld().offsetY);
        int sz = (int) (base.getZCoord() + 32 * m.getExtendedFacing()
            .getRelativeBackInWorld().offsetZ);
        TileEntity starTe = world.getTileEntity(sx, sy, sz);
        if (starTe instanceof TileEntityEyeOfHarmony) {
            ((TileEntityEyeOfHarmony) starTe).setUssOrbitTime(orbitTime, worldTime);
            world.markBlockForUpdate(sx, sy, sz);
        }
        int[] anchor = m.shipAnchorPos(base);
        TileEntity fleetTe = world.getTileEntity(anchor[0], anchor[1], anchor[2]);
        if (fleetTe instanceof TileEntityVoidcraftShip) {
            ((TileEntityVoidcraftShip) fleetTe).setUssOrbitTime(orbitTime, worldTime);
            world.markBlockForUpdate(anchor[0], anchor[1], anchor[2]);
        }
    }

    float worldTimeTicks() {
        try {
            if (m.uss != null && m.uss.isIgnited()) {
                return (float) m.uss.getVirtualTime();
            }
        } catch (Throwable ignored) {}
        return 0.0f;
    }

    List<NBTTagCompound> buildFleetEntries(IGregTechTileEntity base) {
        List<NBTTagCompound> entries = new ArrayList<NBTTagCompound>(m.activeShips.size());
        if (base == null) {
            return entries;
        }
        int[] anchor = m.shipAnchorPos(base);
        for (VoidcraftActiveShip ship : m.activeShips) {
            if (ship.getAnchor() != null) {
                continue;
            }
            NBTTagCompound payload = ship.getPayload();
            if (payload == null) {
                continue;
            }
            NBTTagCompound entry = new NBTTagCompound();
            entry.setTag(TileEntityVoidcraftShip.TAG_ENTRY_PAYLOAD, payload);
            entry.setInteger(
                TileEntityVoidcraftShip.TAG_ENTRY_STATE,
                ship.getState()
                    .getId());
            entry.setInteger(TileEntityVoidcraftShip.TAG_ENTRY_SEED, ship.getSeed());
            entry.setString(TileEntityVoidcraftShip.TAG_ENTRY_FLIGHT_ID, ship.getFlightId());
            entry.setInteger(TileEntityVoidcraftShip.TAG_ENTRY_TARGET, ship.getTargetPlanet());
            if (ship.getDestination() != null) {
                NBTTagCompound destTag = new NBTTagCompound();
                ship.getDestination()
                    .writeToNBT(destTag);
                entry.setTag(TileEntityVoidcraftShip.TAG_ENTRY_DEST, destTag);
            }
            entry.setDouble(TileEntityVoidcraftShip.TAG_ENTRY_TDIST, ship.getTravelDistance());
            entry.setDouble(TileEntityVoidcraftShip.TAG_ENTRY_SPEED, ship.getLegSpeed());
            // The client renders the ship at the current fleet position
            if (ship.getPosition() != null) {
                NBTTagCompound posTag = new NBTTagCompound();
                ship.getPosition()
                    .writeToNBT(posTag);
                entry.setTag(TileEntityVoidcraftShip.TAG_ENTRY_POS, posTag);
            }
            entry.setBoolean(TileEntityVoidcraftShip.TAG_ENTRY_STATIC, ship.isBodyStatic());
            entry.setInteger(TileEntityVoidcraftShip.TAG_ENTRY_LEG_ID, ship.getLegId());
            entry.setInteger(TileEntityVoidcraftShip.TAG_ENTRY_WORK_KIND, ship.getLegWorkKind());
            int[] gatewayWorld = ship.getGatewayPos() != null ? ship.getGatewayPos()
                : new int[] { anchor[0], anchor[1], anchor[2] };
            entry.setIntArray(
                TileEntityVoidcraftShip.TAG_ENTRY_GW_REL,
                MTEUnstableSolarSystem.rel(anchor, gatewayWorld));
            entries.add(entry);
        }
        return entries;
    }

    List<NBTTagCompound> buildTransferEntries() {
        List<NBTTagCompound> entries = new ArrayList<NBTTagCompound>();
        for (Map.Entry<String, MTEUnstableSolarSystem.USSCargoTransferState> e : m.cargoTransfers.entrySet()) {
            MTEUnstableSolarSystem.USSCargoTransferState state = e.getValue();
            if (state == null) {
                continue;
            }
            VoidcraftActiveShip source = m.shipActions.findFleetShip(e.getKey());
            if (source == null) {
                continue;
            }
            NBTTagCompound entry = new NBTTagCompound();
            entry.setString(TileEntityVoidcraftShip.TAG_TRANSFER_SOURCE, e.getKey());
            if (state.starTarget) {
                // the client resolves a star target to the star center
                entry.setString(TileEntityVoidcraftShip.TAG_TRANSFER_TARGET, "");
                entry.setBoolean(TileEntityVoidcraftShip.TAG_TRANSFER_STAR, true);
            } else {
                VoidcraftActiveShip target = m.shipActions.findFleetShip(state.targetUuid);
                if (target == null) {
                    continue;
                }
                entry.setString(TileEntityVoidcraftShip.TAG_TRANSFER_TARGET, state.targetUuid);
            }
            entries.add(entry);
        }
        return entries;
    }

    List<NBTTagCompound> buildBaseSiteEntries() {
        List<NBTTagCompound> entries = new ArrayList<NBTTagCompound>();
        for (USSBaseSite site : m.baseSites) {
            if (site == null || site.blueprint() == null) {
                continue;
            }
            NBTTagCompound entry = new NBTTagCompound();
            writeAnchorTarget(entry, site.anchor());
            entry.setDouble(TileEntityVoidcraftShip.TAG_SITE_PROGRESS, site.progressFraction());
            entry.setInteger(TileEntityVoidcraftShip.TAG_SITE_CONSTRUCT_LEG, site.constructLegId());
            entry.setLong(TileEntityVoidcraftShip.TAG_SITE_CONSTRUCT_TOTAL, site.constructTotal());
            entry.setInteger(TileEntityVoidcraftShip.TAG_SITE_CONSTRUCT_SEED, site.constructSeed());
            VoidcraftBlueprint blueprint = site.blueprint();
            entry.setIntArray(
                TileEntityVoidcraftShip.TAG_SITE_DIMS,
                new int[] { blueprint.width, blueprint.height, blueprint.depth });
            entries.add(entry);
        }
        return entries;
    }

    List<NBTTagCompound> buildBaseEntries() {
        List<NBTTagCompound> entries = new ArrayList<NBTTagCompound>();
        for (int i = 0; i < m.activeShips.size(); i++) {
            VoidcraftActiveShip base = m.activeShips.get(i);
            if (base.getAnchor() == null || base.getPayload() == null) {
                continue;
            }
            NBTTagCompound entry = new NBTTagCompound();
            writeAnchorTarget(entry, base.getAnchor());
            entry.setTag(
                TileEntityVoidcraftShip.TAG_ENTRY_PAYLOAD,
                base.getPayload()
                    .copy());
            entry.setLong(TileEntityVoidcraftShip.TAG_BASE_INTEGRITY, base.getIntegrity());
            entry.setLong(TileEntityVoidcraftShip.TAG_BASE_INTEGRITY_MAX, base.maxIntegrity());
            entry.setInteger(TileEntityVoidcraftShip.TAG_BASE_SEED, base.getSeed());
            entry.setString(TileEntityVoidcraftShip.TAG_ENTRY_FLIGHT_ID, base.getFlightId());
            entry.setInteger(
                TileEntityVoidcraftShip.TAG_BASE_MINING_LEG,
                i < m.pilots.size() ? m.pilots.get(i)
                    .miningLegId() : 0);
            entries.add(entry);
        }
        return entries;
    }

    void writeAnchorTarget(NBTTagCompound entry, USSBaseAnchor anchor) {
        if (anchor != null && anchor.isRipple()) {
            entry.setBoolean(TileEntityVoidcraftShip.TAG_ENTRY_STATIC, true);
            entry.setInteger(TileEntityVoidcraftShip.TAG_ENTRY_TARGET, -1);
            USSPosition hover = m.fleet.anchorHoverPoint(anchor);
            if (hover != null) {
                NBTTagCompound dest = new NBTTagCompound();
                hover.writeToNBT(dest);
                entry.setTag(TileEntityVoidcraftShip.TAG_ENTRY_DEST, dest);
            }
            return;
        }
        entry.setInteger(
            TileEntityVoidcraftShip.TAG_ENTRY_TARGET,
            anchor != null && anchor.isPlanet() ? anchor.index() : -1);
    }

    long fleetRenderSignature() {
        long sig = m.activeShips.size();
        for (int i = 0; i < m.activeShips.size(); i++) {
            VoidcraftActiveShip base = m.activeShips.get(i);
            if (base.getAnchor() == null) {
                continue;
            }
            long mining = (i < m.pilots.size()) ? m.pilots.get(i)
                .miningLegId() : 0L;
            sig = sig * 31 + base.getIntegrity() * 31 + mining;
        }
        for (USSBaseSite site : m.baseSites) {
            sig = sig * 31 + (long) (site != null ? Math.round(site.progressFraction() * 1000.0) : 0.0);
            sig = sig * 31 + (site != null ? (long) site.constructLegId() * 31L + site.constructSeed() : 0L);
        }
        for (Map.Entry<String, int[]> gw : m.gatewayBlocks.entrySet()) {
            sig = sig * 31 + gw.getKey()
                .hashCode();
        }
        sig = sig * 31 + (m.uss != null && m.uss.isIgnited() ? 1L : 0L);
        return sig;
    }

    /** The whole fleet is synchronized through one render anchor. */
    void syncFleetRenderBlock() {
        IGregTechTileEntity base = m.getBaseMetaTileEntity();
        if (base == null) {
            return;
        }
        World world = base.getWorld();
        if (world == null || world.isRemote) {
            return;
        }
        int[] anchor = m.shipAnchorPos(base);
        List<int[]> gateways = m.modules.pruneGateways(anchor);
        if ((m.uss == null || !m.uss.isIgnited()) && m.activeShips.isEmpty()
            && m.baseSites.isEmpty()
            && gateways.isEmpty()) {
            if (world.getBlock(anchor[0], anchor[1], anchor[2]) == VoidcraftLoader.sBlockVoidcraftShipRender) {
                world.setBlockToAir(anchor[0], anchor[1], anchor[2]);
                try {
                    VoidcraftLog.info(
                        MTEUnstableSolarSystem.LOGGER,
                        "[Voidcraft] USS fleet anchor removed @ {},{},{}",
                        anchor[0],
                        anchor[1],
                        anchor[2]);
                } catch (Throwable ignored) {}
            }
            m.lastFleetRenderSignature = fleetRenderSignature();
            return;
        }
        Block atAnchor = world.getBlock(anchor[0], anchor[1], anchor[2]);
        if (atAnchor != VoidcraftLoader.sBlockVoidcraftShipRender) {
            if (atAnchor != Blocks.air) {
                m.lastFleetRenderSignature = fleetRenderSignature();
                return;
            }
            world.setBlock(anchor[0], anchor[1], anchor[2], VoidcraftLoader.sBlockVoidcraftShipRender);
        }
        TileEntity te = world.getTileEntity(anchor[0], anchor[1], anchor[2]);
        if (!(te instanceof TileEntityVoidcraftShip)) {
            m.lastFleetRenderSignature = fleetRenderSignature();
            return;
        }
        TileEntityVoidcraftShip fleetTe = (TileEntityVoidcraftShip) te;
        fleetTe.setShips(buildFleetEntries(base));
        // The client resolves mission targets from planet specs and star size without world lookups
        fleetTe.setSystem(planetSpecsFor(m.getPlanets()), USSPlanets.starRenderSize(m.uss.getStarSize()));
        if (m.uss.isIgnited()) {
            fleetTe.setUssOrbitTime(m.uss.getVirtualTime(), world.getTotalWorldTime());
        } else {
            fleetTe.setUssOrbitTime(0L, 0L);
        }
        fleetTe.setRevealedRipples(revealedRipplePositions());
        fleetTe.setRippleInfraShells(rippleInfraShells());
        fleetTe.setBaseSites(buildBaseSiteEntries());
        fleetTe.setBases(buildBaseEntries());
        fleetTe.setGateways(gateways);
        fleetTe.setTransfers(buildTransferEntries());
        m.lastFleetRenderSignature = fleetRenderSignature();
        // 1.7.10: updateEntity() is a tick hook, the real client push is markBlockForUpdate (see syncToClient).
        fleetTe.syncToClient();
    }

    /**
     * Legacy per-slot render anchors are cleaned up from older test worlds.
     *
     * <p>
     * The fleet anchor moved from 16 to 32 blocks behind the controller when the structure doubled.
     */
    void cleanupLegacyShipRender() {
        if (m.legacyShipRenderCleaned) {
            return;
        }
        m.legacyShipRenderCleaned = true;
        IGregTechTileEntity base = m.getBaseMetaTileEntity();
        if (base == null) {
            return;
        }
        World world = base.getWorld();
        int[] anchor = m.shipAnchorPos(base);
        int sideX = m.getExtendedFacing()
            .getRelativeBackInWorld().offsetZ;
        int sideZ = -m.getExtendedFacing()
            .getRelativeBackInWorld().offsetX;
        if (sideX == 0 && sideZ == 0) {
            sideX = 1;
        }
        ForgeDirection back = m.getExtendedFacing()
            .getRelativeBackInWorld();
        int oldAnchorX = (int) (base.getXCoord() + 16 * back.offsetX);
        int oldAnchorY = (int) (base.getYCoord() + 16 * back.offsetY) + 2;
        int oldAnchorZ = (int) (base.getZCoord() + 16 * back.offsetZ);
        for (int slot = 0; slot <= 2; slot++) {
            int px = oldAnchorX + sideX * 2 * slot;
            int pz = oldAnchorZ + sideZ * 2 * slot;
            if (world.getBlock(px, oldAnchorY, pz) == VoidcraftLoader.sBlockVoidcraftShipRender) {
                world.setBlockToAir(px, oldAnchorY, pz);
                try {
                    VoidcraftLog.info(
                        MTEUnstableSolarSystem.LOGGER,
                        "[Voidcraft] USS removed pre-pass-12 ship-render anchor (slot {}) @ {},{},{}",
                        slot,
                        px,
                        oldAnchorY,
                        pz);
                } catch (Throwable ignored) {}
            }
        }
        for (int slot = 1; slot <= 2; slot++) {
            int px = anchor[0] + sideX * 2 * slot;
            int pz = anchor[2] + sideZ * 2 * slot;
            if (world.getBlock(px, anchor[1], pz) == VoidcraftLoader.sBlockVoidcraftShipRender) {
                world.setBlockToAir(px, anchor[1], pz);
                try {
                    VoidcraftLog.info(
                        MTEUnstableSolarSystem.LOGGER,
                        "[Voidcraft] USS removed legacy ship-render anchor (slot {}) @ {},{},{}",
                        slot,
                        px,
                        anchor[1],
                        pz);
                } catch (Throwable ignored) {}
            }
        }
        if (m.activeShips.isEmpty() && (m.uss == null || !m.uss.isIgnited())) {
            if (world.getBlock(anchor[0], anchor[1], anchor[2]) == VoidcraftLoader.sBlockVoidcraftShipRender) {
                world.setBlockToAir(anchor[0], anchor[1], anchor[2]);
                try {
                    MTEUnstableSolarSystem.LOGGER
                        .info("[Voidcraft] USS removed stray fleet anchor @ {},{},{}", anchor[0], anchor[1], anchor[2]);
                } catch (Throwable ignored) {}
            }
        } else {
            syncFleetRenderBlock();
        }
    }
}
