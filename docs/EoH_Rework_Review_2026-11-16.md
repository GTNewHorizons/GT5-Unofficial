# Eye of Harmony rework (Voidcraft / USS): code review, 2026-11-16

Branch `eoh-rework` at `a47a3ea278` ("Supernova visuals"), plus uncommitted work (`USSStarFX`, edits to
`ClientProxy`, `EOHTileEntitySR`, `TileEntityEyeOfHarmony`). The branch is about 184 changed files and about
30k lines of Java, almost all of it under `tectech/voidcraft/`.

**Build and tests:** `gradlew test --tests 'tectech.voidcraft.*'` compiles (including the uncommitted
changes) and runs **858 tests: 0 failures, 0 errors, 0 skipped**. The plan doc reports about 1035 tests. The
gap is probably scaffolding tests that were deleted, but check it.

Severity: **P0** = loses or duplicates player items, or wipes saved state. **P1** = visible bug or real lag
risk. **P2** = smaller correctness issue or cleanup.

---

## 1. Bugs to fix

### P0: item loss, duplication and state wipes

> **Status (2026-11-16):** items 1–6 are fixed in the working tree, not yet committed. Each one was fixed as
> suggested below. Five new unit tests cover the reserve fix (item 5) and the flight IDs (item 6), and the
> suite passes (863 tests). Items 1–4 are machine and world code that unit tests can't reach, so they still need
> an in-game check.

1. **The gateway can destroy input items every tick.**
   `MTEVoidcraftGateway.attemptLaunch` loads cargo from the input bus or hatch first. That call removes the items
   from the input with `decrStackSize`, at [MTEVoidcraftGateway.java:312](../src/main/java/tectech/voidcraft/machine/MTEVoidcraftGateway.java#L312).
   Only after that does it call `targetUSS.launchShip(...)` at line 330. `targetUSS` comes from a scan cached for
   20 ticks (lines 665–680). The cached USS may have filled up (100 ships), gone cold through terminal death or a
   structure break, or been removed since the scan. In any of those cases `launchShip` returns false and the
   gateway reports `uss_busy`. The cargo it already pulled is gone, and this repeats **every tick** until the
   next rescan. The javadoc says this can "only happen on a capacity race", but the 20-tick cache makes it
   routine.
   *Fix:* build the hold from copies of the input stacks, and only call `decrStackSize` after `launchShip`
   succeeds. Also re-check `isStarIgnited() && hasFreeShipSlot()` and that the tile entity is still valid just
   before launching.

2. **The assembler has a duplication exploit (both assemblers).** `checkProcessing_EM` scans and stores the
   blueprint when digitizing starts
   ([MTEVoidcraftAssembler.java:315](../src/main/java/tectech/voidcraft/machine/MTEVoidcraftAssembler.java#L315)).
   `clearShipBlocks()` runs when digitizing ends (line 357) and clears *whatever component blocks are in the
   volume at that moment*. During the digitize time a player can mine the blocks back out and still receive a
   ship that contains them (a duplicate). A player can also add blocks, which are then deleted without being
   part of the blueprint. `MTEVoidbaseAssembler` (lines 305 and 371) has the same pattern.
   *Fix:* scan again in `outputAfterRecipe_EM`, compare the result with `pendingShip` (grid, facing and covers),
   and fail without clearing anything if they differ. Locking the volume is the other option.

3. **Any structure-check failure wipes the whole star system.**
   `MTEUnstableSolarSystem.stopMachine`
   ([MTEUnstableSolarSystem.java:1438](../src/main/java/tectech/voidcraft/uss/MTEUnstableSolarSystem.java#L1438))
   sets the USS to cold and calls `discardAllShips()`. `TTMultiblockBase` calls
   `stopMachine(STRUCTURE_INCOMPLETE)` whenever `checkMachine` fails. Breaking one hatch, swapping in an ME hatch,
   or a partial chunk load at the edge of the 65³ structure therefore deletes every ship, base, construction
   site, scan, ore reserve and piece of infrastructure. On the next valid check it re-ignites a *different* star,
   because the new `ignitedAt` gives new planets and ripples. Only star expiry was meant to wipe the system.
   *Fix:* on a structure failure, pause the USS (stop ticking the lifespan and ships) and keep its state. Reserve
   the wipe for real teardown (`onBlockDestroyed`) and for expiry.

4. **The render-block code overwrites world blocks without checking them.**
   `destroyRenderBlock` (line 1612) sets the blocks **16 *and* 32** behind the controller to air, every time it
   runs. That includes every `stopMachine` and every screwdriver toggle, even on a cold machine. The offset-16
   position was cleanup for pre-pass-12 test worlds. It sits inside the current 65³ shell, so any block a player
   puts there is deleted. `createRenderBlock` (line 1484) also replaces whatever is at offset 32 without
   checking.
   *Fix:* only set a position to air if the block there is `eyeOfHarmonyRenderBlock`, and drop the legacy 16
   offset.

5. **Mining and siphoning use up reserves that the ship cannot carry.**
   `buildMinerCargo` and `buildStarlifterCargo` (lines 2114 and 2137) take the *full* mined amount out of the
   planet or star reserve. `applyWorkCargo` (line 2219) then clamps the yield to the hold's free space
   (`USSShipCargo.fillHold`). Whatever does not fit is lost, and a ship with a full hold still depletes the
   planet.
   *Fix:* pass the hold's remaining units into `minePlanet` and `siphonStar`, and only take what is actually
   loaded out of the reserve.

6. **Ships with the same UUID share their SEND, TAKE, REPAIR and STABILIZE sessions.**
   `cargoTransfers`, `repairs` and `stabilizes` are keyed by `ship.getUuid()`, and `findFleetShip(uuid)` returns
   the first match. Copies of one ship item all carry the same `vc_uuid`. The proposal explicitly allows copying
   with the Matter Manipulator, and creative duplication does the same. `launchShip` already creates a
   per-flight `seed` for the same reason (comment at line 1849), but sessions are still keyed by UUID. Two copies
   in flight overwrite each other's sessions, and a reload re-attaches sessions to the wrong ship.
   *Fix:* give each flight its own ID (store it on `VoidcraftActiveShip`) and key all session maps on it.

### P1: visible bugs and lag

7. **Star systems with zero planets render as the legacy Eye of Harmony.** 12 of the 16 star classes have
   `planetRange(0, …)`
   ([USSStarCatalog.java:49](../src/main/java/tectech/voidcraft/uss/USSStarCatalog.java#L49) and others,
   including **supernova and hypernova**). With zero planets, `TileEntityEyeOfHarmony.setPlanets(empty)` leaves
   `explicitPlanets = false`. The renderer
   ([EOHTileEntitySR.java:88](../src/main/java/tectech/rendering/EOH/EOHTileEntitySR.java#L88)) then takes the
   **legacy** path: the orange EoH star, random IORE planets from `generateImportantInfo()`, and no class colour,
   halo, Dyson or infrastructure shell, or supernova show. **This is probably why the supernova sparks don't
   appear in some tests**, which the debug logging in `USSStarFX` looks like it is trying to diagnose.
   *Fix:* add a separate `isUSS` flag to the render tile entity (synced like `domeRadius`) and branch the renderer
   on that instead of `hasExplicitPlanets()`.

8. **Blue giants and blue supergiants can roll more planets than the renderer draws.** Their catalog range is
   `planetRange(4, 12)`. The orbit bands provide 11 slots (2 + 6 + 3), but `USSPlanets.MAX_PLANETS_PER_SYSTEM`
   and the renderer's `MAX_USS_PLANETS` are 9
   ([EOHRenderingUtils.java:1389](../src/main/java/tectech/rendering/EOH/EOHRenderingUtils.java#L1389)). Two
   things follow:
   - Planets 10 and 11 exist on the server (they can be mined and targeted) but are never drawn.
   - The `USS_ORBIT_RINGS` VAO cache also has 9 entries. A system with more than 9 orbit radii, or two USS
     machines in view, evicts and rebuilds ring VAOs **every frame**.

   *Fix:* make `planetRange`, the slot count and the render cap agree. Size the ring cache by visible machines ×
   planets, or key it per tile entity.

9. **The star's full state is re-sent to clients every tick.** `reapplyStarRenderState()` runs every machine tick
   (line 1226). Each call rebuilds the planet specs (`USSPlanets.generate(...)`), sets every field on the render
   tile entity, and calls `markBlockForUpdate`. That sends a full description packet, including the planet list,
   **20 times per second** to every player watching the chunk.
   *Fix:* send on change only, plus a slow heartbeat (for example every 5–10 s). Have the client estimate
   `lifespanRemaining` from a synced (value, world tick) pair, the same way `ussOrbitTime` is already handled.
   The `USSStarFX` progress calculation depends on this, so change both together.

10. **The gateway's target scan is expensive.** `findNearest` checks every position in a radius-32 sphere, about
    137k `getTileEntity` calls per scan. It runs twice per scan (once for the USS, once for the Bay), every 20
    ticks while a ship is waiting
    ([MTEVoidcraftGateway.java:739](../src/main/java/tectech/voidcraft/machine/MTEVoidcraftGateway.java#L739)).
    On an unloaded chunk, `getTileEntity` can also force the chunk to load.
    *Fix:* have USS and Bay machines register themselves in a per-dimension registry when they form or unload,
    and query that registry. Alternatively, link modules by face position as the plan describes (see gap B).

11. **`getPlanets()` and `getRippleField()` recompute everything on every call.**
    `USSPlanets.generate` and `USSRipples.generate` (343 points) rerun many times per tick: render sync, hover
    points, infodata, expiry, revealed ripples, and so on. Both results only depend on `(starType, ignitedAt)`.
    *Fix:* cache them on the MTE and invalidate on ignite, evolution or `toCold`.

12. **Assembler visuals don't work in multiplayer.** `AssemblerVisuals.SNAPSHOTS` is a static map that the
    **server** thread writes and the **client** render thread reads
    ([AssemblerVisuals.java:88](../src/main/java/tectech/voidcraft/render/AssemblerVisuals.java#L88)). This only
    works because singleplayer runs both in one JVM. On a dedicated server the scan wireframe and preview
    hologram never show. In singleplayer, snapshots for unloaded assemblers stay around, because `onRemoval` does
    not fire on chunk unload.
    *Fix:* sync the snapshot data to the client through the MTE (client-side `onPostTick` or the MUI sync), and
    keep the map client-only.

13. **Star-expiry output can be lost to a full output hatch.** `starExpires` pushes 4M–60M mB of Molten
    SpaceTime plus Universium through `addFluidOutputs` in one tick
    ([line 1392](../src/main/java/tectech/voidcraft/uss/MTEUnstableSolarSystem.java#L1392)). A normal output
    hatch voids whatever it cannot hold.
    *Fix:* either require an ME output hatch, or buffer the yield on the MTE and drain it over time, as the
    storage bay pool does.

### P2: smaller issues

14. **Storage Bay infodata format strings don't match their arguments.** `tt.voidcraft.bay.infodata.slots` and
    `…item` each have two `%s`, but the code passes one string (`"used / SLOTS"` or `"n × name"`) at
    [MTEVoidcraftStorageBay.java:347-358](../src/main/java/tectech/voidcraft/machine/MTEVoidcraftStorageBay.java#L347).
    The header lines are added as raw keys, not through `encode`.
15. **`USS_ORBIT_RINGS` is never released.** `releaseShaders()` frees the planet cubes and Dyson shells, but not
    the orbit-ring VAOs, so they are stale after a resource reload.
16. **The `lastPushedShipStates` and `lastPushedLegIds` arrays aren't shifted when a ship is removed**
    (`completeShip` and `loseShip`). After a removal, the later slots compare against the previous ship's values,
    so a state change can be missed. The signature resync hides most cases.
17. **Possible null dereference:** `syncFleetRenderBlock` calls `uss.getStarSize()` (line 4536) without a null
    check when ships are loaded but the USS tag is missing.
18. **Some state is not saved:** `accelerationTicks`, `accelPhase`, `orbitFractionalAccumulator`,
    `satelliteLaunchCountdowns`, `infraBuildCountdowns` and `gatewayBlocks` reset on reload. A save mid-second
    loses some of the acceleration ramp.
19. **The evolution roll isn't seeded:** `new Random()` at line 1359. If evolution should be reproducible (the
    plan treats determinism as a principle), seed it from `ignitedAt` and the type.
20. **Dead code:** `infrastructureCount(...)` (line 1423) is unused. It is left over from rev 4, when
    infrastructure was read from blueprints.
21. **The soft mallet does nothing.** The USS keeps burning and ticking ships when work is disabled
    (`isAllowedToWork` is never checked).
22. **Fuel preflight checks each fluid separately.** If an engine fuel and a reactor fee use the same fluid,
    each requirement is checked on its own, so the combined amount can be short. The launch then succeeds with
    a partial fill.

---

## 2. Uncommitted work (`USSStarFX` refactor)

Moving spark emission out of the TESR into a client tick handler makes sense: TESRs don't run when culled and
run many times per tick. Before committing:

- **Remove the debug logging.** `onClientTick` logs every 20 ticks *per active show*, and `registerShow` and the
  burst also log at INFO.
- **Clear `SHOWS` when the world unloads** (`WorldEvent.Unload` or a client disconnect). Today it keeps strong
  references to tile entities, and so to the world, while the player sits in the menu.
- Shows only register from the render pass. A star whose show starts while it is culled never registers. That is
  usually fine, but registering from `onDataPacket` when the render type changes would be more reliable.
- The particle constants still live in `EOHTileEntitySR`. Move them to `USSStarFX` (or `USSSupernovaExplosion`)
  now that the renderer no longer emits sparks.
- Show progress depends on the per-tick lifespan packets (item 9). Once that is throttled, extrapolate the
  lifespan on the client.
- Fix item 7 too; otherwise zero-planet supernovas still won't show sparks.

---

## 3. Gaps compared with the proposal and plans

| # | Feature (source) | State |
|---|---|---|
| A | **Dimensional Extractor** (proposal, plan Phase 6) | **Not started.** No class, ID or lang entries. Output only comes from ships returning to the Bay, plus the expiry fluids. |
| B | **Module faces**: modules attach to the 5 blank EoH faces (proposal, plan §2.4, risk #3) | Not done. Gateway and Bay link by a radius-32 scan instead (see item 10). |
| C | **Gateway size tiers** 1×1/3×3/5×5, gated by the spacetime-compression tier, with faster dock/undock for small ships (proposal; Phase 3 note says "tier-check vs the ignited USS") | **Missing.** The gateway has no ship-size or tier check, and docking speed doesn't depend on size. |
| D | **Ignition cost**: H₂ + He consumption (proposal, plan §4.4) | Missing. Ignition costs only the controller item. The structure still requires 2 input hatches + 1 input bus, which ignition doesn't use (acceleration fluid aside). |
| E | **Energy model** (risk #5, Phase 6): Dyson energy pool, extractable EU | Not done. The Dyson Swarm is built and rendered but produces nothing. `starDrawEUt` is still a placeholder. "No power draw yet — Phase 6" in `onPostTick`. |
| F | **Star Igniter**: forced white-dwarf supernova (proposal, plan Phase 5) | Dropped in favour of the evolution, injector and acceleration mechanics. If that's intended, update the proposal, since it is the proposal's main Universium-specialization path. |
| G | **Hyperlanes and rail accelerator stations** (proposal: Constructors) | Not implemented. Constructors build Voidbases and the Dyson, Injector, Stabilizer and Lens shells, but nothing that shortens travel or lets miners dump cargo without returning. |
| H | **Mid-tier Universium trace leak** (proposal) | Not implemented. Universium only comes from expiry. |
| I | **Voidcraft can't be held as normal items** (proposal) | Not enforced (deferred as risk #4). `ItemVoidcraft` is an ordinary item that can be stored in an ME system. |
| J | **Recipes** | None, by your standing directive. Everything is creative-only. Before release, this includes the USS controller, all component, cover and infrastructure items, sensors and satellites. |
| K | **NEI / tooltips / ru_RU** (Phase 7) | Partial. en_US is extensive. ru_RU has 184 lines against 314 for en_US, so some keys fall back. No NEI pages exist for the assemblers, the expiry and evolution table, or the star and planet catalog. |
| L | **Balance** | Placeholders throughout. The plan docs flag the yield table, `ORBIT_SPEEDUP_DIVISOR`, injector costs, the matrix's ~5000 EU/t and catalog weights. Universium supply (risk #6) isn't coordinated with the BEC, nanite and EIC consumers. |
| M | **Docs out of date** | The stellar-evolution plan says acceleration drains **Molten Spacetime**, but the code drains **Tachyon Rich Temporal Fluid** (`Materials.Time`). The plan also says the new machine "mirrors the EoH structure verbatim", but it is now a 2× 65³ shape, so one shell can no longer host either controller (plan decision #6). |

---

## 4. Code health and process

- **"Legacy EoH untouched" is no longer true.** The plan's hard constraint (§1.1) lists
  `TileEntityEyeOfHarmony.java` and `EOHTileEntitySR.java` as must-not-modify. Both, plus
  `EOHRenderingUtils.java` (+1635 lines), are heavily changed. `MTEEyeOfHarmony` and the recipe classes are
  untouched. The legacy path is still preserved behind `hasExplicitPlanets()`, but item 7 shows how fragile that
  branch is. Either update the constraint or move the USS rendering into its own tile entity and renderer.
- **The test suite isn't committed.** `.gitignore` excludes `/src/test/java/tectech/voidcraft/` (65 files, 858
  tests), and both plan docs are gitignored too. The tests only exist on this machine. Commit at least the tests
  the plan calls permanent (evolution table, expiry math, infrastructure geometry and builds, NBT round-trips,
  catalog invariants).
- **Logging is too verbose for production.** There are 41 `LOGGER.info` calls in voidcraft. Some run per state
  transition and per progress heartbeat for up to 100 ships, and the gateway sends chat diagnostics every 5 s
  to players within 16 blocks. Put these behind a `voidcraft.debug` config flag.
- **`MTEUnstableSolarSystem` is 5172 lines** and mixes structure, lifecycle, fleet, infrastructure, cargo
  transfer, repair, stabilize, render sync and NBT. Splitting out the fleet (pilots and sessions), the
  infrastructure tick, and the render sync would make items 3, 6, 9 and 11 easier to fix and test.
- **Leftover migration code.** Since backwards compatibility doesn't matter (directive 17a), remove the "pass 4"
  and "pass 12" legacy cleanup in `cleanupLegacyShipRender`, `destroyRenderBlock` (offset 16),
  `MTEVoidcraftGateway.cleanupLegacyDockAnchor` and `migrateLegacyShipSlot`. Part of it causes item 4.
- **Comments.** Javadocs are full of history ("pass 12", "Phase 4 pass 5.1", "rev 5", "user: …"). Before a PR,
  reduce them to what the code does now.

---

## 5. Suggested order

1. P0 items 1–6: gateway cargo, assembler duplication, structure-break wipe, block deletion, reserve loss,
   duplicate UUIDs.
2. Item 7 (zero-planet render) together with finishing the `USSStarFX` work. Item 9 (throttled render sync with
   client extrapolation) should land with it.
3. Performance items 8, 10 and 11.
4. Commit the permanent tests and put logging behind a config flag.
5. Decide the gaps: Extractor (A), module faces (B) and gateway tiers (C) are the proposal's core module loop.
   The ignition cost (D) and the energy model (E) are needed before any balance pass.
