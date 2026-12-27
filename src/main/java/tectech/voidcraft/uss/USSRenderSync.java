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

/**
 * The machine's render sync: the star render block (created, re-asserted on change, removed) and the fleet render
 * anchor (the ships, sites, bases, transfers and gateways the clients draw), plus the render data derived from the
 * infrastructure (the star and ripple shells).
 *
 * <p>
 * Split out of {@link MTEUnstableSolarSystem} (it owns the machine state; this class holds the behaviour and reads and
 * writes that state through {@link #m}).
 */
final class USSRenderSync {

    /** The machine this belongs to. */
    final MTEUnstableSolarSystem m;

    USSRenderSync(MTEUnstableSolarSystem m) {
        this.m = m;
    }

    // endregion

    /**
     * Place the render block 32 blocks behind the controller (pass 12: the legacy 16-block star offset scaled 2×
     * with the 65×65×65 shape). The shared {@link TileEntityEyeOfHarmony} render TE is used as-is, configured for
     * the star tier AND for the doubled space-shell radius (legacy EoH keeps the 12.95 default).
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

        // Only ever replace AIR or our own render block (re-created fresh so a previous star's shell state does
        // not leak into the new one) — any other block a player put there is left alone (the star just does not
        // render).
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
            // Star size: the USS's current size rendered ((2/3)·√(size) — see VoidcraftUSS.starSize).
            rendererTileEntity.setStarSize(USSPlanets.starRenderSize(m.uss.getStarSize()));
            // Star color: from the star's registered definition (null → the legacy orange fallback) — the shared
            // star mesh is a single texture, so the colors are what distinguish the star classes visually.
            rendererTileEntity.setStarColor(USSStarColor.colorFor(USSStarRegistry.byType(m.uss.getStarType())));
            rendererTileEntity
                .setStarShellColor(USSStarColor.shellColorFor(USSStarRegistry.byType(m.uss.getStarType())));
            // Halo stars (the near-black cores — black dwarf, black hole, gravastar): their shell layers render
            // outside-in as a glow ring — the flag rides the description packet like the colors so chunk reloads
            // keep it.
            rendererTileEntity.setStarHalo(USSStarColor.isHaloStar(m.uss.getStarType()));
            // Custom render treatment (the magnetar's magnetic field loops): the extra geometry the renderer draws
            // on top of the standard star body — rides the description packet like the halo flag so chunk reloads
            // keep it.
            rendererTileEntity
                .setStarRenderType(USSStarColor.renderTypeFor(USSStarRegistry.byType(m.uss.getStarType())));
            // Remaining lifespan — the client's supernova/hypernova show derives its lifetime progress from it
            // (re-asserted every machine tick by reapplyStarRenderState while the star burns).
            rendererTileEntity.setStarLifespanRemaining(
                m.uss.getLifespanRemaining(),
                gregTechTileEntity.getWorld()
                    .getTotalWorldTime());
            // Pass 12: the Voidcraft structure is 2× the legacy radius, so the space shell doubles with it
            // (star and planet sizes stay unchanged).
            rendererTileEntity.setDomeRadius(USSConstants.SPACE_SHELL_RADIUS);
            // Phase 4 pass 3: the system's PLANETS — deterministic (star type + ignition timestamp), so the legacy
            // orbit renderer draws exactly the bodies the miner works (see getPlanets / USSPlanets).
            rendererTileEntity.setPlanets(planetSpecsFor(m.getPlanets()));
            // Seed the virtual orbit clock so the client's first frame runs on it (0 virtual time at ignition).
            rendererTileEntity.setUssOrbitTime(
                m.uss.getVirtualTime(),
                gregTechTileEntity.getWorld()
                    .getTotalWorldTime());
        }
        // Push the TE data (tier/size/planets) to the client now — in 1.7.10 nothing else does until a chunk reload
        // (markBlockForUpdate sends the description packet to nearby players; see
        // TileEntityVoidcraftShip.syncToClient).
        world.markBlockForUpdate(sx, sy, sz);
    }

    /**
     * The star render block's world position: 32 blocks behind the controller (the 65×65×65 shell's center), or
     * null when the machine has no base tile.
     */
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
     * Re-assert the star render block's full client state (tier, rendered size, the star class's color/shell/halo/
     * render treatment, dome radius, planet specs, orbit clock) and push the description packet to the chunk's
     * watchers. The client render TE's star class and planets have no other source than the description packet —
     * createRenderBlock's push is one-shot, so a client TE that misses it renders the default star until the next
     * re-assert converges it.
     */
    /** Re-send the star's render state at least this often (ticks), even when nothing changed. */
    static final long STAR_SYNC_HEARTBEAT_TICKS = 200L;

    /** Re-send when the client's extrapolated lifespan is off by more than this (a stellar-acceleration drain). */
    static final long STAR_SYNC_LIFESPAN_DRIFT = 20L;

    /** Re-send when the client's extrapolated orbit clock is off by more than this (an accelerated clock). */
    static final long STAR_SYNC_ORBIT_DRIFT = 2L;

    /** The render tile entity, signature and world tick of the last star sync (see {@link #reapplyStarRenderState}). */
    TileEntityEyeOfHarmony lastStarSyncTe;

    long lastStarSyncSignature;

    long lastStarSyncTick = Long.MIN_VALUE;

    /**
     * Re-assert the star's render state on its render tile entity — but only send it to the clients when something
     * changed: the star itself (class, size, tier, a new system), a stellar-acceleration drain the client cannot
     * extrapolate, a new render block, or the slow heartbeat. In between, the client extrapolates the lifespan and the
     * orbit clock from the last sync.
     */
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

    /**
     * Convert the system's planets into render specs (hologram texture + orbit parameters + fallback tint + ring
     * texture) for the shared EoH render TE. The texture is the planet's bundled {@code stitched.png} (the renderer
     * binds it and draws the shared cube); the ring texture is the planet's orbit-ring image when it has one
     * (empty otherwise). The color from {@link USSPlanetColor} is the tinted-sphere fallback tint if a texture is
     * missing. The specs keep the exact orbit math the ship hover/beam track (USSFleetOrbit).
     */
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

    /**
     * Remove the star render block — only when OUR render block stands at {@link #starRenderPos()}; any other block
     * there is left untouched.
     */
    void destroyRenderBlock() {
        IGregTechTileEntity gregTechTileEntity = m.getBaseMetaTileEntity();
        if (gregTechTileEntity == null || gregTechTileEntity.getWorld() == null) return;

        int[] pos = starRenderPos();
        if (pos != null && hasRenderBlock()) {
            gregTechTileEntity.getWorld()
                .setBlockToAir(pos[0], pos[1], pos[2]);
        }
        // The gateways belong to the dome: without it there is nothing for them to sit in (they re-register on the
        // gateways' next launch-target scan once the star is ignited again).
        m.gatewayBlocks.clear();
        m.bayBlocks.clear();
        syncFleetRenderBlock();
    }

    /**
     * The REVEALED spacetime-ripple positions (the Explorer pass): the ripple points that have been SCANNED (revealed)
     * and ARE ripples, as {@code [x, y, z]} in fleet-anchor blocks (the same frame the client star/ship renderer
     * draws in). Hidden ripples (not yet scanned) and revealed NON-ripples are absent — only revealed ripples render.
     *
     * @return the revealed ripple positions (never null; empty when nothing is revealed)
     */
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

    /**
     * Push the star's Dyson Swarm state (satellite count + capacity) to the star's render block — the client's
     * shell redraws from the description packet (markBlockForUpdate, the same mechanism createRenderBlock uses).
     */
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
        // The star's rendered size (the Stellar Injector grows the star — the star TE is the one render that
        // needs it; the fleet TE gets the same value with its system specs).
        te.setStarSize(USSPlanets.starRenderSize(m.uss.getStarSize()));
        te.setInfraShell(starInfraShellType(), starInfraShellCount(), starInfraShellCapacity());
        te.setUssOrbitTime(
            m.uss.getVirtualTime(),
            mte.getWorld()
                .getTotalWorldTime());
        mte.getWorld()
            .markBlockForUpdate(sx, sy, sz);
        // The ripple-scale infrastructure shells ride the fleet anchor (the same frame as the revealed ripples).
        int[] anchor = m.shipAnchorPos(mte);
        TileEntity fleetTe = mte.getWorld()
            .getTileEntity(anchor[0], anchor[1], anchor[2]);
        if (fleetTe instanceof TileEntityVoidcraftShip) {
            ((TileEntityVoidcraftShip) fleetTe).setRippleInfraShells(rippleInfraShells());
            mte.getWorld()
                .markBlockForUpdate(anchor[0], anchor[1], anchor[2]);
        }
    }

    /**
     * The star's ORIGINAL sampled render size (the Stellar Evolution pass): the Stellar Injector and Stellar
     * Gravitational Lens shells are built ONCE around the ignition-size star (the star never outgrows its 1.5x cap),
     * so their geometry and capacity stay pinned to the ignition size — a live-size capacity would grow behind the
     * built shell and read it as incomplete (the Dyson Swarm keeps the LIVE size: the swarm tracks the star).
     */
    double starShellRenderSize() {
        double original = USSPlanets.sampleStarSize(m.uss.getStarType(), m.uss.getIgnitedAt());
        return USSPlanets.starRenderSize(original > 0.0 ? original : m.uss.getStarSize());
    }

    /**
     * The star's non-Dyson infrastructure shell (the infrastructure-builder pass): the Stellar Injector or the
     * Stellar Gravitational Lens built on the star — at most one (the star's shell slot is exclusive) — as the
     * shell TYPE to render (-1 when the star's shell is the Dyson Swarm or none).
     */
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

    /** @return the built unit count of the star's non-Dyson infrastructure shell (0 when none) */
    long starInfraShellCount() {
        int type = starInfraShellType();
        if (type < 0) {
            return 0L;
        }
        return m.uss.getInfrastructure()
            .count(USSInfraBuild.key(type, USSInfraBuild.TARGET_STAR, -1));
    }

    /** @return the build capacity of the star's non-Dyson infrastructure shell (0 when none) */
    long starInfraShellCapacity() {
        int type = starInfraShellType();
        if (type < 0) {
            return 0L;
        }
        return USSInfraBuild.starCapacity(type, starShellRenderSize());
    }

    /**
     * The ripple-scale infrastructure shell state (the infrastructure-builder pass): each
     * {@code [x, y, z, count, capacity]} — one entry per revealed ripple carrying a built Stabilizer shell
     * (fleet-anchor blocks, the same frame as the revealed ripples; hidden ripples stay absent).
     */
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
        // The progress key of a ripple target is "<name>:ripple:<index>" (USSInfraBuild.key) — strip the whole
        // target part before parsing the index, not just the type prefix.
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

    /**
     * Push the virtual orbit clock pair to both render TEs (the star block + the fleet anchor): the client
     * extrapolates at the normal rate (1 tick/tick) from the last sync, so a push is only needed while the clock
     * runs faster than the world (a stellar-acceleration second) — everything else keeps the world-clock phase.
     */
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

    /**
     * The shared orbit clock in TICKS for the orbit math — the USS's virtual orbit clock (it advances +1 per
     * machine tick and proportionally faster during a stellar-acceleration second). The SAME time base the client
     * render and {@code USSFleetOrbit.planetAnchorPosition} expect (the client renders at the synced
     * {@code ussOrbitTime} advanced from the last sync, + partialTicks — see the render TEs). The total world tick
     * count is NOT usable: it does not include the acceleration seconds, so the server's planet positions would
     * drift off the rendered ones while the star is being accelerated.
     */
    float worldTimeTicks() {
        try {
            if (m.uss != null && m.uss.isIgnited()) {
                return (float) m.uss.getVirtualTime();
            }
        } catch (Throwable ignored) {}
        return 0.0f;
    }

    /**
     * Build the fleet entry list for the render TE: one entry per ship in flight — payload (blueprint + stats +
     * UUID) + state + seed (the per-launch identity key, pass 5.1) + mission target (pass 7) + the
     * anchor-relative gateway (each mission routes back to its own launcher/bay, Phase 4 pass 4).
     *
     * <p>
     * Pass 7: the DESTINATION is no longer in the entry — it is derived CLIENT-side from the target: a planet
     * index → that planet's live rendered position (the system specs + star size ride along in the TE, see
     * {@link #syncFleetRenderBlock}); {@code -1} → the star center (Starlifters hover 2.5 above it). The
     * per-ship swarm spread around the hover point is computed CLIENT-side from the seed
     * ({@link USSFleetOrbit}).
     */
    List<NBTTagCompound> buildFleetEntries(IGregTechTileEntity base) {
        List<NBTTagCompound> entries = new ArrayList<NBTTagCompound>(m.activeShips.size());
        if (base == null) {
            return entries;
        }
        int[] anchor = m.shipAnchorPos(base);
        for (VoidcraftActiveShip ship : m.activeShips) {
            // Anchored Voidbases have their own entry list (buildBaseEntries) — the ship list stays flying-ships-only.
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
            // Pass 5.1: per-launch identity — the client keys m ship's animation phase + swarm spread on it
            // (duplicated ship items share the item UUID; the seed does not).
            entry.setInteger(TileEntityVoidcraftShip.TAG_ENTRY_SEED, ship.getSeed());
            entry.setString(TileEntityVoidcraftShip.TAG_ENTRY_FLIGHT_ID, ship.getFlightId());
            // Pass 7: the mission target — a planet index, a ripple-point index (the Explorer pass), or -1 (the
            // star). The client resolves it against the system specs m TE carries.
            entry.setInteger(TileEntityVoidcraftShip.TAG_ENTRY_TARGET, ship.getTargetPlanet());
            // The Explorer pass: the ship's RESOLVED destination (the planet shell point, the star center, or the
            // ripple point's position). The client uses it directly — an Explorer's target is a ripple-point index,
            // not a planet index, so the client's targetBody() cannot resolve it (the server already did).
            if (ship.getDestination() != null) {
                NBTTagCompound destTag = new NBTTagCompound();
                ship.getDestination()
                    .writeToNBT(destTag);
                entry.setTag(TileEntityVoidcraftShip.TAG_ENTRY_DEST, destTag);
            }
            // Pass 26 (the travel-time rendering fix): the ACTUAL travel distance, so the client animates each
            // OUTBOUND/RETURNING leg for the ship's real duration instead of the minimum floor (the client used to
            // read vc_tdist off the payload, where it was never written → distance 0 → minimum time).
            entry.setDouble(TileEntityVoidcraftShip.TAG_ENTRY_TDIST, ship.getTravelDistance());
            // The ship's speed in THIS system (the Light Sail's scales with the star) — the client animates its legs
            // with the same speed the server ticks them with.
            entry.setDouble(TileEntityVoidcraftShip.TAG_ENTRY_SPEED, ship.getLegSpeed());
            // Phase C (the programming framework): the ship's CURRENT position (fleet-anchor coordinates — its
            // launch origin, then the last leg's endpoint). The client renders the ship EXACTLY here while it
            // HOLDS (a fresh ship at the gateway, or a finished program at its last body).
            if (ship.getPosition() != null) {
                NBTTagCompound posTag = new NBTTagCompound();
                ship.getPosition()
                    .writeToNBT(posTag);
                entry.setTag(TileEntityVoidcraftShip.TAG_ENTRY_POS, posTag);
            }
            // Phase C: static hover — true when the ship's hover body is a FIXED point (ripple / ship rendezvous)
            // and the client must hover the resolved DESTINATION exactly (not the body's live position).
            entry.setBoolean(TileEntityVoidcraftShip.TAG_ENTRY_STATIC, ship.isBodyStatic());
            // Phase C: the leg identity — the client resets its leg-progress phase when m changes, so legs of
            // the SAME state (MOVE → MOVE) animate from their own start.
            entry.setInteger(TileEntityVoidcraftShip.TAG_ENTRY_LEG_ID, ship.getLegId());
            // The command-split pass: the current leg's WORK KIND (owned by the work command) — the client
            // derives the SAME work-leg duration the server ticks.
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

    /**
     * The in-flight ship-to-ship cargo transfers (SEND / TAKE) for the fleet render anchor: one entry per transfer,
     * pairing the executing ship's uuid with the target ship's uuid (the client draws a gray beam between the two
     * rendered ships). A transfer whose executing or target ship is no longer in the fleet is skipped here; the
     * executing ship's own completion/loss drops it on the next transfer tick.
     */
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
                // The star's injector buffer: the client resolves the endpoint to the star center itself.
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

    /**
     * The construction-site entries for the fleet render anchor (Phase D): each site's anchor target (the
     * ship-entry protocol — the client resolves the star/planet hover live and renders a ripple site exactly at
     * the resolved fixed point), the site's fill progress and the blueprint dimensions (the client wireframe
     * box size), and the active CONSTRUCT leg (leg id / duration / Constructor seed - the client's constructor
     * beam + its fade).
     */
    List<NBTTagCompound> buildBaseSiteEntries() {
        List<NBTTagCompound> entries = new ArrayList<NBTTagCompound>();
        for (USSBaseSite site : m.baseSites) {
            if (site == null || site.blueprint() == null) {
                continue;
            }
            NBTTagCompound entry = new NBTTagCompound();
            writeAnchorTarget(entry, site.anchor());
            entry.setDouble(TileEntityVoidcraftShip.TAG_SITE_PROGRESS, site.progressFraction());
            // The active CONSTRUCT leg (the client's constructor beam: leg id 0 = no beam, the seed pairs the
            // beam's ship endpoint, the total is the beam fade's duration).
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

    /**
     * The standing-base entries for the fleet render anchor (Phase D): each anchored fleet member's anchor target
     * (the ship-entry protocol), the full base payload (the client renders its blueprint as a static model from it)
     * and the current/max integrity (the client tints the model red as integrity drops).
     */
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
            // The active mining-leg id (0 = not mining) - the client animates the mining beam from it.
            entry.setInteger(
                TileEntityVoidcraftShip.TAG_BASE_MINING_LEG,
                i < m.pilots.size() ? m.pilots.get(i)
                    .miningLegId() : 0);
            entries.add(entry);
        }
        return entries;
    }

    /**
     * Write the anchor target of a render entry (Phase D, shared by sites and bases): STAR — target -1 (the
     * client resolves the star center live); PLANET i — target i (the client tracks the planet's live orbit
     * position); RIPPLE j — the static flag + the server-resolved hover point (the client renders the fixed
     * point exactly).
     */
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

    /**
     * The render-visible fleet signature (Phase D): the fleet count + every base integrity + every base
     * mining-leg id + every site progress (quantized to 0.1%) + every site CONSTRUCT leg identity (leg id + seed)
     * + the system's gateway set + the star's ignition state (the anchor is born on ignition and dies on burnout).
     * The fleet tick resyncs the anchor exactly when it changes (integrity decay or
     * repair, a site advancing, a mining leg or a construction leg starting or ending, a gateway registering or
     * being destroyed, the star igniting or going cold) — never per tick (the client animates the beams locally
     * from the leg ids + durations).
     */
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
            // The CONSTRUCT leg identity (resync exactly when a leg starts or ends; the per-part progress above
            // already resyncs the deposit ticks).
            sig = sig * 31 + (site != null ? (long) site.constructLegId() * 31L + site.constructSeed() : 0L);
        }
        for (Map.Entry<String, int[]> gw : m.gatewayBlocks.entrySet()) {
            sig = sig * 31 + gw.getKey()
                .hashCode();
        }
        sig = sig * 31 + (m.uss != null && m.uss.isIgnited() ? 1L : 0L);
        return sig;
    }

    /**
     * Push the WHOLE fleet to its one render anchor (Phase 4 pass 5 — replaces pass 4's per-slot blocks): creates
     * or adopts the anchor block, rebuilds its entry list, and syncs it ONCE; it clears the anchor only when the
     * star is cold and the fleet, the sites and the gateways are all empty — while the star burns, the anchor is
     * the system view's host (revealed ripples, gateways, sites) and stays up. Called at most once per MTE tick
     * (launch / state change / completion / discard / one-time cleanup) — one full-fleet description packet
     * instead of one per ship.
     */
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
        // The anchor hosts the whole system view (revealed ripples, gateways, sites, ships) — it stays up for the
        // star's whole life, not only while ships fly; only a cold star with nothing to show loses it.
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
                return; // occupied by something else — the fleet is invisible (rare; missions still run)
            }
            world.setBlock(anchor[0], anchor[1], anchor[2], VoidcraftLoader.sBlockVoidcraftShipRender);
        }
        // else: a (possibly stale) fleet anchor from an earlier state already sits here — adopt it below.
        TileEntity te = world.getTileEntity(anchor[0], anchor[1], anchor[2]);
        if (!(te instanceof TileEntityVoidcraftShip)) {
            m.lastFleetRenderSignature = fleetRenderSignature();
            return;
        }
        TileEntityVoidcraftShip fleetTe = (TileEntityVoidcraftShip) te;
        fleetTe.setShips(buildFleetEntries(base));
        // Pass 7: the system's planet specs + star size ride with the fleet so the client can resolve each ship's
        // mission target to the planet's live rendered position (no world lookups client-side).
        fleetTe.setSystem(planetSpecsFor(m.getPlanets()), USSPlanets.starRenderSize(m.uss.getStarSize()));
        // The virtual orbit clock pair (0/0 when the star is not ignited — the client falls back to the world
        // clock, and a stale clock from a previous life never survives a burnout).
        if (m.uss.isIgnited()) {
            fleetTe.setUssOrbitTime(m.uss.getVirtualTime(), world.getTotalWorldTime());
        } else {
            fleetTe.setUssOrbitTime(0L, 0L);
        }
        // The Explorer pass: the REVEALED ripple positions (the ripple field ∩ the scanned set) — the client renders
        // each as a pulsating dark-blue transparent triangle. Only ripples that have been scanned ride here (hidden
        // ripples + revealed non-ripples stay absent).
        fleetTe.setRevealedRipples(revealedRipplePositions());
        // The infrastructure-builder pass: the ripple-scale shells (one entry per revealed ripple carrying a built
        // Continuum Stabilizer) ride the same anchor.
        fleetTe.setRippleInfraShells(rippleInfraShells());
        // Phase D: the Voidbase construction sites (wireframe + fill) and the standing bases (static models) —
        // rendered by the client from m same anchor.
        fleetTe.setBaseSites(buildBaseSiteEntries());
        fleetTe.setBases(buildBaseEntries());
        // The system's gateways — a permanent part of the system view (they render even with an empty fleet).
        fleetTe.setGateways(gateways);
        // Ship-to-ship cargo transfers (SEND / TAKE) — the client's gray transfer beams (absent when none in flight).
        fleetTe.setTransfers(buildTransferEntries());
        m.lastFleetRenderSignature = fleetRenderSignature();
        // 1.7.10: updateEntity() is a tick hook — the real client push is markBlockForUpdate (see syncToClient).
        fleetTe.syncToClient();
    }

    /**
     * Once per MTE lifetime (in-memory; the check is idempotent):
     * <ul>
     * <li>clear legacy per-slot anchors from pass 4 (slots 1–2 of the old 2-blocks-per-slot lateral geometry —
     * still present in older test worlds; pass 5 uses ONE fleet anchor at the old slot-0 position), and any
     * stray anchor left with the fleet empty AND the star cold (older builds could leave one behind with stale
     * state, rendering a frozen ship forever and blocking future launches);</li>
     * <li>pass 12: the fleet anchor moved 16 → 32 behind the controller (the structure doubled) — clear the
     * old 16-offset anchor and its lateral slots from pre-pass-12 test worlds;</li>
     * <li>make sure the fleet anchor EXISTS and holds the current fleet (covers a load-time edge case where the
     * anchor block was lost while the MTE's NBT survived).</li>
     * </ul>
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
        // Pass-4 lateral slot anchors: side = up × back = (back.offsetZ, 0, -back.offsetX); 2 blocks per slot.
        int sideX = m.getExtendedFacing()
            .getRelativeBackInWorld().offsetZ;
        int sideZ = -m.getExtendedFacing()
            .getRelativeBackInWorld().offsetX;
        if (sideX == 0 && sideZ == 0) {
            sideX = 1; // back is parallel to up (facing straight down) — any fixed horizontal axis works
        }
        // Pass 12: the fleet anchor now sits 32 behind the controller; pre-pass-12 test worlds have the old
        // 16-offset anchor (and its lateral slots) orphaned — clear them (one-time, idempotent).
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
            syncFleetRenderBlock(); // ensure the anchor exists and holds the current fleet
        }
    }
}
