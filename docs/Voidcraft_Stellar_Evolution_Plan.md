# Voidcraft Stellar Evolution: Phased Implementation Plan

Branch: `eoh-rework`. Working loop: creative mode + `gradle runClient`. Correctness gates: `gradlew compileJava` + full test suite (baseline ~1000 tests 0F). Backwards compatibility is not required by the standing directive. Migration paths are not needed for new NBT tags. Recipes out of scope until asked.

**Rev 3**: incorporates the user's architecture corrections: Voidbases are Voidships (wiped by acceleration). The Injector/Stabilizer/Lens are true *infrastructure* built via new multiblock components (Dyson-Swarm-like infrastructure). The Matrix is a Voidbase component whose activation is a new ship-program command. D1 auto-ignite, D2 injector-fed, D6 7×7×12 lens, D8 proportional orbit speedup confirmed. **Rev 3**: stellar evolution (and terminal death) clears ALL infrastructure too. The new system recreates voidcraft slots, planets, star and all ripples from scratch.

**Rev 4 (user correction)**: the infrastructure model does not use world behaviour. The new multiblocks are plain **Voidcraft Multiblock Components, exactly like the Satellite Rail Launcher**. Dormant in-world structures (MTEs with structure checks only) are digitized by the assemblers into Voidbase blueprints. The infrastructure itself (injector / stabilizer / lens / matrix *capability*) is an **internal of the USS** (state + system-view rendering, like ships and gateways). A separate functional MTE does not exist in-world. Consequently: the "world-only" classification does not apply. All four components are **station-only** (rejected in ship builds with `voidcraft_launcher_station_only`, allowed + digitized in Voidbase builds). The self-registration scan / USS position map / MUI registration panel / `USSInfraKind` / ripple-binding helper from the first Phase-2 pass is not present. MTE IDs are **32085–32092** (renderer contract `32058 + meta`). The rev-3 "32076+" range was stale. Frame2/3/4 occupy 32076–32078. The wipe is limited to USS internal state. World blocks are not destroyed.

**Rev 5 (user correction: infrastructure is BUILT, like the Dyson)**: the three shell infrastructures are built capabilities. The components (Stellar Injector / Continuum Stabilizer / Stellar Gravitational Lens) are **infrastructure builders**, exactly like the Satellite Rail Launcher. A Voidbase standing at a target (the base's `USSBaseAnchor`: the star or ripple `i`) has builder components that consume the builder's **component item** (new: three items, `ItemVoidcraftInfraComponent`, special cargo for gateway retrieval and delivery to the build site + finished base cargo buffer) ONE UNIT per `INFRA_BUILD_INTERVAL` (10 ticks) into the target's shell. Progress is tracked in the existing `USSInfrastructure` string-key ledger under typed keys (`injector:star` / `injector:ripple:<i>` / `stabilizer:ripple:<i>` / `lens:star`), with CAPACITY = the shell's triangle count (pure geometry, `USSInfraShell`). The server's capacity and the client's mesh share the one formula. **Exclusivity (one structure per target)**: the star has at most one of Dyson Swarm / Injector / Lens (the builders are inactive while a Dyson exists, and Satellite Rail Launchers are inactive while an injector/lens shell exists). A ripple has at most one of Stabilizer / Injector. **Functional = fully built** (count = capacity): partial shells are rendered (triangle shells fill fractionally: light-gray/orange injector around the star, dark-gray/light-green lens around the star, small gray/dark-purple stabilizer around the ripple point) but are inactive until complete. The **Matrix remains the only dormant component** (no builder, N from the blueprint count, 0 at expiry until the STABILIZE legs land in Phase 5). The decay pass is limited to the Dyson key. The new shells never decay. The expiry reads use a fully-built stabilizer on a scanned ripple and the star's fully-built lens shell.

## 1. Spec (resolved into formulas)

### 1.1 Stellar acceleration (USS controller)
- At a 20-tick interval (1 s): drain **all** Molten Spacetime (`Materials.SpaceTime.getMolten()`) from the two input hatches.
- Lifetime reduction = `max(1, (long) sqrt(consumedMB))` machine ticks ("cannot be zero").
- **All Voidships (flying ships AND Voidbases) are wiped** on that tick when `consumed > 0` (the existing full `discardAllShips()` is used. A selective variant is not used). True infrastructure is preserved: the Dyson Swarm and the Stellar Injector / Continuum Stabilizer / Gravitational Lens (USS internal state, section 2.2).
- Orbits run faster while accelerating: the USS virtual orbit clock (section 2.4) advances **proportionally** to the consumption (D8): during an active second, per-tick advance = `1 + sqrt(consumedMB) / ORBIT_SPEEDUP_DIVISOR` (placeholder constant, e.g. 200 → 10 000 mB/s ≈ ×10 orbit speed).

### 1.2 Star expiry (replaces the current `starBurnsOut()`)
1. **Spacetime yield**: the USS outputs `Y = USSConstants.spacetimeYieldForType(type)` mB of Molten Spacetime (new per-star placeholder table) to the output hatch/buses.
2. **Universium conversion** (from the yielded Spacetime, using the expiring system's scanned ripples):
   - `R` = count of ripple points that are **both** scanned and actual ripples (`uss.isRippleScanned(i) && rippleField.isRipple(i)`).
   - Denominator `D = 200_000` mB/litre if any Continuum Stabilizer structure is **fully built (count = capacity) at expiry** (a partial shell is inactive), else `10_000_000` (50×).
   - `L = (Y / D) × R` litres of Universium. Spacetime consumed `= L × 100_000` mB (the 100000:1 ratio).
   - Matrix multiplier: `N` = sum of effective weights of **active STABILIZE legs at the exact expiry tick** (UMV-fed = 1, UXV-fed = 2, section 2.5). Multiplier `= fib(N+2)` with `fib(1)=fib(2)=1` → N=0: ×1, N=1: ×2 (F3), N=2: ×3, N=3: ×5, N=4: ×8, …
   - Final: output `(Y − L×100_000)` mB Spacetime + `(L × multiplier) × 1000` mB Molten Universium (`Materials.Universium.getMolten()`).
   - **Pinned example**: Y = 100 000 000 mB, R = 8, no stabilizer → L = 80 → out: 92 000 000 mB Spacetime + 80 000 mB Universium.
3. **Evolution outcome** (section 1.3). If an outcome exists, a **new star system auto-ignites** in the same controller (D1). Otherwise the system terminates (current burnout behaviour). **Both paths clear the entire system**: all Voidships (full `discardAllShips()`), all infrastructure (USS internal state is cleared. Injector buffer cargo is lost), and star, planets and all ripples are recreated as fresh system data (new seed, fresh field, Dyson count reset).

### 1.3 Evolution outcome table
`F` = primary-material remaining fraction (0…1, unsiphoned reserve = 1.0). `sizeFactor` = current star size / original sampled size (sampled at ignition with a minimum of 1.0). The Stellar Injector only grows the star up to the 1.5 cap. `atMax` = sizeFactor ≥ 1.5 (ε). `fed` = sizeFactor > 1.0 (ε). `depleted` = F == 0.

| Star (id) | Outcome | Condition |
|---|---|---|
| red_dwarf, yellow_dwarf, red_giant, white_dwarf (dwarf chain / main sequence, "cool down") | catalog target (white_dwarf / red_giant / white_dwarf / black_dwarf) | `roll < (1 − F)` (0% at full, 100% at empty) |
| blue_giant / blue_supergiant ("explode") | red_supergiant / hypernova | `atMax && roll < (F > 0.75 ? 1.0 : F/0.75)` (100% above 75% full → 0% at empty) |
| red_supergiant | supernova | deterministic |
| supernova | neutron_star if **fed** (size boosted above original by the injector (D2 confirmed)), else black_hole | N/A |
| hypernova | neutron_star | deterministic |
| neutron_star | gravastar if a Stellar Gravitational Lens infrastructure stands around the neutron star (priority) · magnetar if `depleted && atMax` · quark_star if `depleted` · terminal otherwise | N/A |
| black_dwarf, black_hole, quasi_star, magnetar, gravastar, quark_star | terminal | N/A |

The catalog's `evolutionTarget` field stays as nominal-chain data (pinned by `testCatalogEvolutionTable`). The resolver is the mechanic's source of truth.

### 1.4 Infrastructure model (rev 5)
**True infrastructure**: preserved during acceleration and cleared by evolution/terminal death (Dyson-Swarm-like lifecycle). The infrastructure is an **internal of the USS** (state + system-view rendering). The three shell infrastructures are **BUILT** by station-only components (the Satellite-Rail-Launcher pattern, section 2.2). The Matrix is the only dormant one. **A separate functional MTE does not exist in-world** (the four in-world structures stay dormant. Structure check only).

| Infrastructure | Component (station-only) | Target | Effect |
|---|---|---|---|
| Stellar Injector | Infrastructure Builder (7×7×12 in-world, dormant) | the star or a spacetime ripple point (the base's anchor) | star scale-boost / matter-feed (D2) |
| Spacetime Continuum Stabilizer | Infrastructure Builder (5×5×7 in-world, dormant) | the base's anchor ripple point | passive, with active state iff the stabilizer shell is fully built. The 50× Universium rate is applied once at expiry (any active stabilizer) |
| Stellar Gravitational Lens | Infrastructure Builder (7×7×12 in-world, dormant) | the star | passive. At neutron-star expiry the outcome is gravastar (overrides depletion rules) |
| Hyperdimensional Stabilization Matrix | Voidbase component (7×7×10 in-world, dormant, no builder) | the base with the component | The matrix is inactive without the STABILIZE ship command (section 2.5). Weight counts at expiry |

- **Construction**: a base standing at a target (the base's `USSBaseAnchor` is the star or ripple `i`) runs the base's builder components in the USS machine tick. One structure unit per builder component per `INFRA_BUILD_INTERVAL` (10 ticks) is consumed from the base's cargo buffer as the builder's **component item**. The component items (three new items, `ItemVoidcraftInfraComponent`) are special cargo: the items are retrieved from the input buses by the gateway (like Power Satellites), are transported to the build-site cargo by the constructor, and are received by the finished base's cargo buffer at spawn. Progress = the target's key in `USSInfrastructure` (`injector:star` / `injector:ripple:<i>` / `stabilizer:ripple:<i>` / `lens:star`). CAPACITY = the shell's triangle count (`USSInfraShell`), pure geometry shared by the server's capacity and the client's mesh.
- **Exclusivity (one structure per target)**: the star's shell slot has at most one of Dyson Swarm / Injector / Lens. Built counts use the slot (even a partial shell), and Satellite Rail Launchers are inactive while an injector/lens shell exists. A ripple has at most one of Stabilizer / Injector.
- **Functional = fully built**: partial shells render (the triangle shell fills fractionally as units join: light-gray panels / orange cores for the injector, dark gray / light green for the lens, a small gray / dark-purple shell at the ripple for the stabilizer) but are inactive until count = capacity.
- **All four components are station-only**: rejected from ship blueprints (`voidcraft_launcher_station_only`). Digitized by the Voidbase Assembler (15×15×15 scan volume) into a Voidbase blueprint. The in-world structures are dormant. The structures are built via survival construct / creative, validated by the structure check of each component, and digitized like the launcher.
- Sensor cargo uses the cargo buffer **special** axis (new keys `sensor_umv` / `sensor_uxv`, pattern: `USSInfra.KEY_POWER_SATELLITE`). Sensor cargo is retrieved by the Gateway for bases with a matrix (extend the launcher cargo pull at `MTEVoidcraftGateway` ~L489).
- **Lifecycle**: infrastructure is per-star-system. Infrastructure is preserved during stellar acceleration (ships/bases are cleared, the USS internal state persists, and built shell counts are preserved). On stellar evolution or terminal death the entire system is cleared. The internal state (shell counts, stabilizer bindings, lens presence, injector buffer cargo) is cleared and the new system has an empty infrastructure state (D12/D13 resolved). The dormant in-world component blocks are ordinary blocks. Evolution leaves them unchanged.

## 2. Architecture decisions (grounded in the codebase)

### 2.1 Wipe semantics
Two distinct wipes:
- **Acceleration** uses the **existing full** `discardAllShips()` (ships + bases + sites + transfers + countdowns). Infrastructure is preserved because the infrastructure is USS data on `VoidcraftUSS` (star size, Dyson count, injector buffer, the internal infrastructure state). `discardAllShips()` does not touch these values. (The in-world component structures are ordinary blocks and are untouched as well.)
- **Evolution / terminal death** clears EVERYTHING: `discardAllShips()` + the fresh system model. The model swap IS the wipe (`ignite` on the evolution path or `toCold()` on the terminal path). The injector buffer, star size, Dyson count and scan state are reset with the previous system. World blocks are not destroyed. Star, planets and ripples (fresh `USSRipples.generate(type, ignitedAt)`) are also reset as fresh system data.

### 2.2 Components → built infrastructure (rev 5)
The four new components are plain dormant multiblock components (the launcher pattern: `MTEVoidcraftMultiblockBase` subclass. Each component has a separate structure check. Hatches and energy are not used. The check interval is about 50 ticks). Built in-world, digitized by the Voidbase Assembler into a Voidbase blueprint. The in-world structure shape is preserved for the assembler. The structure has only a structure check. The three shell components are also **infrastructure builders**. Exactly like the Satellite Rail Launcher (the machine tick on a standing base consumes the builder's cargo from the base's cargo buffer, one unit per interval, into the USS infrastructure ledger). The Matrix is the only component that does not build.

The constructed shells are **internal state of the USS** (progress + rendering in the system view, never separate world MTEs). The existing `USSInfrastructure` string-key ledger, extended with typed keys (`USSInfraBuild`): `injector:star` / `injector:ripple:<i>` / `stabilizer:ripple:<i>` / `lens:star` (the Dyson's `dyson_swarm:star` unchanged). Builder target = the base's `USSBaseAnchor` (star anchor → the star's shell slot, ripple anchor `i` → ripple `i`, planet anchor → inactive). Build capacity = the shell's triangle count (`USSInfraShell`), pure geometry. The client bakes the same mesh that is rendered, so count/capacity = the rendered fill.

Per-kind state (USS data). The infrastructure ledger is stored in `VoidcraftUSS`'s NBT:
- **Injector**: the built shell on the star (or a ripple) + the star's cargo buffer (`CargoHold`, `vc_uss_injector_buffer`) + star size (section 2.3).
- **Stabilizer**: the built shell on the anchor ripple of the stabilizer. **active** at expiry iff fully built (drives the 50× denominator).
- **Lens**: the built shell on the star (neutron-star expiry → gravastar when fully built).
- **Matrix**: count (STABILIZE eligibility + expiry weights via the live legs). The matrix is dormant.
- **Wipe**: the expiry pipeline's model swap (`ignite` / `toCold`) clears all of the above (world destruction does not occur, and the new system is a fresh model).
- **Rendering**: the star's shells (Dyson / injector / lens, exclusive, at most one) are rendered by the star render TE (`TileEntityEyeOfHarmony`: `setDysonSwarm` + `setInfraShell(type, count, capacity)`) and are drawn in `EOHTileEntitySR` via the shared triangle-shell path (`EOHRenderingUtils.renderUSSInfraShell`, edge + tints parameterized per type). The ripple shells are rendered by the fleet TE (`TileEntityVoidcraftShip.setRippleInfraShells`, one `[x, y, z, count, capacity]` per built stabilizer on a revealed ripple) and are drawn in `RenderVoidcraftShip` at the ripple positions. The decay pass (`tickStarInfrastructure`) touches only the Dyson key. The new shells never decay.

### 2.3 New data on `VoidcraftUSS`
- `starSize` (double): set from `USSPlanets.sampleStarSize(type, ignitedAt)` at ignition. The injector raises starSize up to 1.5× the original. The static `starSizeFor(type, ignitedAt)` call sites (render TE, fleet TE, orbits, satellite capacity) are replaced with `uss.getStarSize()`. New NBT tag `vc_uss_star_size`.
- `virtualTime` (long): the USS orbit clock. Advances by 1 per machine tick, or by `1 + sqrt(consumedMB)/ORBIT_SPEEDUP_DIVISOR` during an active accelerating second (D8). Server orbit math (`worldTimeTicks()` → `ussOrbitTime()`) and client render both use the USS virtual orbit clock. The current implementations both use `getTotalWorldTime()`. See `worldTimeTicks()` javadoc. New NBT tag `vc_uss_virtual_time`.
- `injectorBuffer` (`CargoHold`): the star injector's cargo buffer. New NBT tag `vc_uss_injector_buffer`. (Fate at evolution: D12.)
- `USSInfrastructure` keys (rev 5, landed): the existing string-key ledger gains the typed builder keys (`USSInfraBuild`): `injector:star` / `injector:ripple:<i>` / `stabilizer:ripple:<i>` / `lens:star` alongside `dyson_swarm:star`. The infrastructure NBT round-trips as before. The ledger is generic over keys. Only the Dyson key is decayed (`tickStarInfrastructure`).
- NBT format version bump. Migration is not required.

### 2.4 Acceleration tick (in `MTEUnstableSolarSystem.onPostTick`)
Per machine tick while ignited:
1. Increment `accTicks`. When `accTicks` reaches 20, drain all Molten Spacetime from `mInputHatches` (hatch pattern: Gateway `pullLaunchFuel`).
2. If `consumed > 0`, set `uss = uss.withLifespan(remaining − max(1, sqrt(consumed)))` and call `discardAllShips()` (full wipe). The virtual clock uses the proportional rate for that second.
3. normal `-1/tick` lifespan continues. `lifespan ≤ 0` → expiry pipeline (1.2).

Client: `TileEntityEyeOfHarmony` has `ussOrbitTime` (0 = legacy world time) included in the description packet. `EOHTileEntitySR` + ship-hologram hover math use `syncedTime + partialTicks` when set. Sync points: existing `syncStarRenderBlock` / `syncFleetRenderBlock`.

### 2.5 The STABILIZE command (D4)
New work action in the programming framework: `USSWorkKind.STABILIZE` + `USSCommandStabilize` + registry/MUI-editor/preset entries + USS handler (`stabilizeTick(ship)`, pattern `constructTick`).
- **Eligibility (else SKIP)**: the ship's blueprint has the STABILIZATION_MATRIX component. The ship is a base anchored to a ripple (anchor kind RIPPLE). The anchor ripple is scanned and an actual ripple. An internal Stabilizer instance is active and bound to that ripple.
- **Leg**: fixed duration from the node argument (the user times the window against the expected expiry. Acceleration causes base loss, so the window must land on the *natural* expiry). While the leg is active (server ticks):
  - energy: the base's energy buffer is drained per tick (stall-on-shortfall, travel semantics).
  - sensors: at a 2000-tick interval, one sensor is consumed from the cargo buffer special axis (UXV preferred over UMV). The leg's **weight** = tier of the last sensor consumed (UMV = 1, UXV = 2). A leg cannot start when a sensor is unavailable (SKIP).
- **At expiry**: `N` = Σ weights over currently active STABILIZE legs. Persistent matrix state is not needed (query live ships).
- Multiple ripple-anchored bases can run STABILIZE concurrently (each base uses a bound stabilizer). Weights sum (D10).

### 2.6 Injector behaviour
USS tick (while the system has a FULLY BUILT star injector shell. Rev 5 uses the built count, and a blueprint read is not used): drain `injectorBuffer` at a fixed pace (units per interval, placeholder constant), cost per size step `= INJECTOR_COST_PER_SIZE_UNIT × currentSize² × Δs` (monotone in size, "material required depends on the size of the star"), raising `uss.starSize` toward the 1.5× cap. Render + fleet TE sync on change. Energy is not used (the injector is USS-internal state, with cargo and time only).

**Cargo delivery: `SEND`/`TAKE` to the star** (the "in-system mining logistics / external supply" axis):
- New target constant `USSProgramDefaults.TARGET_STAR` for SEND/TAKE: the destination is the **injector buffer** (`uss.getInjectorBuffer()`). A ship's cargo buffer is not the destination. The buffer is resolved in `cargoTransferStart` (new branch before the fleet-target resolution. Preconditions: a formed injector is registered, otherwise the leg is skipped with a log line. The pattern is based on existing `cargoTransferStart` error paths).
- The transfer leg is the existing cargo-buffer transfer engine (`USSCargoTransfer.arm(filter, amount, transferTicksPerUnit(power))`, one cargo unit per `transferTicksPerUnit` per logistics power, `amount` default = ALL, `filter` default = `*`): `leg.tick(sourceShip.getHold(), injectorBuffer)`. The injector buffer is a `CargoHold`. Only the destination resolution is new.
- **Location rule**: SEND/TAKE require a SHARED location between the two endpoints (`sharesLocation`). The star is already a first-class location (`USSLocation.shared`: planet orbit, the star, a ripple site). A ship hovers at the star via `MOVE target=star`. `SEND target=star` delivers to the buffer. `TAKE target=star` retrieves from the buffer. Over-delivered cargo can be reclaimed through the symmetric leg before evolution causes system loss.
- **In-system mining logistics**: a mining ship extracts on a planet (`EXTRACTION` → cargo buffer), travels to the star, hovers, `SEND target=star` (optional `filter`/`amount` to pick which ores are fed to the star).
- **External supply**: the player pipes material into the Gateway input hatches. A launched ship has the material in the ship's cargo buffer. The material is delivered in the same way using the existing launch-loadout path.
- The injector buffer is USS state. The injector buffer is cleared on evolution/terminal death (section 2.2) and is preserved during acceleration (D12 resolved: cargo is cleared with the system).

### 2.7 Component catalog
New `VoidcraftComponent` entries appended at the END (meta==ordinal invariant): `STELLAR_INJECTOR` + `_CASING`, `CONTINUUM_STABILIZER` + `_CASING`, `STELLAR_LENS` + `_CASING`, `STABILIZATION_MATRIX` + `_CASING` (metas 27–34). Four structure shape classes (`SatelliteLauncherStructure` pattern) + four DORMANT MTEs (`MTEVoidcraftMultiblockBase` subclasses, launcher pattern, dormant behaviour only) + `MetaTileEntityIDs` **32085–32092** (renderer contract `32058 + meta`) + `CustomItemList` + `VoidcraftLoader` registration (lang, icons, `COMPONENT_ENTRIES`). Validation (rev 4): all four are **station-only**. Rejected in SHIP blueprints (`voidcraft_launcher_station_only`), allowed + digitized in Voidbase builds by the 15×15×15 voidbase assembler (the rev-3 "world-only" classification and the rev-3 error key is absent).

## 3. Core math (bare-JVM, unit-tested first)

1. **`USSStellarEvolution`**: `resolve(USSStarType starType, double primaryFraction, double sizeFactor, boolean lensPresent, java.util.Random rng) → Optional<USSStarType>` implementing the 1.3 table. Seeded `Random` → deterministic tests.
2. **Expiry yield / Universium** (pure helpers): yield table `spacetimeYieldForType`, `universiumLiters(yield, denominator, ripples)`, `spacetimeConsumed(liters)`, `fibonacci(int n)`, `matrixMultiplier(int weightSum)`.
3. **Acceleration** (pure): `lifespanReductionPerSecond(consumedMB) = max(1, (long) sqrt(consumedMB))`. `orbitAdvancePerTick(consumedMB) = 1 + sqrt(consumedMB)/ORBIT_SPEEDUP_DIVISOR` (D8).
4. **Injector** (pure): `sizeCap(original) = 1.5 × original`. `cargoUnitsForSizeDelta(currentSize, delta)`.
5. **Ripple counting / binding** (pure over `USSRippleField` + scanned set): `activeScannedRipples(field, scanned)`. Nearest-ripple binding for the stabilizer.

## 4. Phases

Each phase ends at a gate: `gradlew compileJava` + full suite green. Phases 1, 2, 3, 4, 5 additionally end with a user playtest via `gradle runClient` (playtest results are for the current source).

### Phase 0: Core data + math (bare JVM, no machine code)
- `USSStellarEvolution` + tests: outcome table. Chance boundaries for cooling (0% at full, 100% at empty), explosion (100% at or above 75% full, 0% at empty), and seeded rolls. Priority (lens > magnetar > quark). Deterministic rows. Terminals.
- Yield/Universium/Fibonacci helpers + tests: **pinned example** (100M, 8 ripples → 80 L, 92M remaining). 50× rate. Multiplier table (N=0…6 → 1,2,3,5,8,13,21).
- Acceleration helpers + tests (1 mB → 1 tick, 10 000 mB → 100 ticks, and proportional orbit advance).
- Injector size/cost helpers + tests (cap 1.5×, monotone cost).
- `VoidcraftUSS`: `starSize`, `virtualTime`, `injectorBuffer` + NBT roundtrip tests.
- `USSConstants`: new tunables (yield table, ratios, `ORBIT_SPEEDUP_DIVISOR`, intervals, costs).
- **Gate:** compile + suite green.

### Phase 1: Stellar acceleration (machine + client)
- `MTEUnstableSolarSystem`: per-second spacetime drain, sqrt lifespan reduction, **full** `discardAllShips()` wipe (all Voidships incl. bases), virtual clock advance (proportional), fleet/render sync.
- Client: `TileEntityEyeOfHarmony.ussOrbitTime` + packet. `EOHTileEntitySR` + ship hover use the synced clock.
- MUI: acceleration panel (spacetime rate, ticks/s reduction, orbit rate) + ship-loss log line.
- **Tests:** clock advance while active/inactive (pure portion). MTE wiring by compile + playtest.
- **Gate:** suite green + playtest (feed spacetime. The lifespan reduction is √, orbit speedup is proportional, ships AND bases are wiped, and the Dyson swarm count + star persist).

### Phase 2: Infrastructure components: catalog, structures, validation
- 8 new `VoidcraftComponent` metas (27–34) + station-only classification. 4 structure shape classes (7×7×12 injector, 5×5×7 stabilizer, 7×7×12 lens, 7×7×10 matrix). 4 DORMANT MTEs (launcher pattern, separate structure check, dormant behaviour only) + MTE IDs **32085–32092** + `CustomItemList` + loader registration (lang, icons). All four **station-only** like the launcher (ship builds rejected with `voidcraft_launcher_station_only`, digitized by the Voidbase Assembler).
- The in-world structures stay dormant (structure check only). The three shell components are **infrastructure builders**. Build behaviour lives in the USS machine tick (rev 5, section 2.2), like the launcher's.
- **Tests:** catalog invariants (meta==ordinal, placeable/multiblock, station-only classification). The four shape invariants (footprints, cell counts, anchors). The validation rules pinned.
- **Gate:** suite green + playtest (creative tab: the 8 blocks + icons. The four structures are built, audited, and left dormant. All four are digitized into a base blueprint. A ship build containing any of them is rejected).

### Phase 3: Expiry pipeline
- `starBurnsOut()` → `starExpires()` (landed): yield + Universium outputs (output hatch/buses, `addFluidOutputs`). Outcome resolution includes infrastructure reads (rev 5). A fully built stabilizer on a scanned ripple is active. A fully built lens shell on the star is present. Both reads use the `USSInfrastructure` ledger before `discardAllShips()`. Matrix N = 0 until the STABILIZE legs land in Phase 5. The fresh-system model swap (`ignite` / `toCold`) occurs on both evolution and terminal paths after `discardAllShips()`. Auto-ignite + controller UPGRADE (D1). The controller item's meta becomes the outcome's class. Only terminal death consumes the controller. The terminal path is unchanged (controller consumed). A log line is written. (Base re-anchors are moot: evolution causes base loss with the fleet. D5 retired.)
- **Tests:** expiry math integration (pinned example, 50× rate, Fibonacci via weights, and per-star yield table). The model reads cover primary fraction unsiphoned=1.0 / depleted=0 and size factor 1.0→1.5 at the cap. The blueprint component-count record is pinned.
- **Gate:** suite green + playtest (feed Molten Spacetime to force the expiry. Outputs and an evolved system with fresh planets/ripples are produced. The controller is upgraded in-slot. The new system has an empty infrastructure state).

### Phase 3.5: Infrastructure-builder pass (rev 5, landed)
The rev-4 "read the base's blueprint" design for the three shells is superseded: the shells are BUILT (section 2.2). The landed changes are:
- 3 new component items (`ItemVoidcraftInfraComponent`) with `VC_ITEM_INFRA_INJECTOR/STABILIZER/LENS` icons, special cargo keys `injector_component` / `stabilizer_component` / `lens_component` + `item.` loadout keys. The components are retrieved by the Gateway for blueprints with a builder (one pull block, like the satellites).
- `USSInfraBuild` (types/targets/keys/capacity/exclusivity/built) + `USSInfraShell` (triangle-shell geometry). Server capacity and client mesh share the same formula. `MTEUnstableSolarSystem.tickInfrastructureBuilder` (per-base per-type countdown, one unit / `INFRA_BUILD_INTERVAL` = 10 ticks, cargo-buffer draw, ledger update, render sync every unit). Exclusivity guards in BOTH directions (builders skip an occupied target. Satellite Rail Launchers are inactive while an injector/lens shell exists on the star).
- The decay pass is gated to the Dyson key (the new shells never decay).
- Render: the shared triangle-shell pass (`EOHRenderingUtils.renderUSSInfraShell`) uses edge + tints per type. The Dyson uses the shared triangle-shell path. Star shells use `TileEntityEyeOfHarmony.setInfraShell` (star TE, `EOHTileEntitySR`). Ripple shells use `TileEntityVoidcraftShip.setRippleInfraShells` (fleet TE, `RenderVoidcraftShip` at the ripple positions, revealed ripples only).
- **Tests (permanent):** `USSInfraShellTest` (geometry pins/monotonicity), `USSInfraBuildTest` (keys, target matrix, exclusivity, built checks, builder mapping), `USSInfraTest` (component key/loadout contract).
- **Gate:** the suite is green with 1031 tests (0F/0E/0S) + playtest (build a star-anchored base with an injector or lens builder + a ripple-anchored base with a stabilizer builder. The component items are fed. The shells are filled fractionally around the star / at the ripple. A second shell on the same target and the Dyson launcher are blocked by exclusivity. A fully built shell is picked up by the expiry reads. See the Phase 3 playtest, which runs after this).

### Phase 4: Injector behaviour (LANDED, gate 1035/0/0/0)
The injector's SHELL is built in Phase 3.5 (rev 5). Landed:
- **Injector tick** (`MTEUnstableSolarSystem.tickInjector`, called from `onPostTick` while ignited): active = the star's Injector shell FULLY BUILT. On the `INJECTOR_STEP_INTERVAL_TICKS` = 1000-tick pace one size step is drawn from the injector buffer. Cost `cargoUnitsForSizeDelta(size, INJECTOR_SIZE_STEP)` = ceil(`INJECTOR_COST_PER_SIZE_UNIT` × size² × step), size +`INJECTOR_SIZE_STEP` = 0.01, capped at `sizeCap` = 1.5× the ORIGINAL sampled size. A step that the buffer cannot fund is skipped (partial consumption is not allowed). A step that would cross the cap is not started. The step is logged to the console + `syncStarRenderBlock`.
- **Star-shell geometry pinned to the ignition size** (`starShellRenderSize()`): the Injector/Lens shell capacity + render geometry + expiry lens read + builder pace + debug items all use the ORIGINAL star's render size. The star grows up to 1.5× behind the built shell, and a live-size capacity would read the finished shell as incomplete. The Dyson Swarm uses the LIVE size (the swarm tracks the star). The star size is also included in `syncStarRenderBlock` (`te.setStarSize`) so the star TE grows client-side.
- **`TARGET_STAR` SEND/TAKE**: a branch in `cargoTransferStart` resolves the star to the Stellar Injector's cargo buffer (the same `USSCargoTransfer` cargo-buffer leg, with SEND: ship cargo buffer → buffer and TAKE: buffer → ship cargo buffer. Energy stall model + filter/limit as ship-to-ship). Guards: ignited star, FULLY BUILT star Injector shell (else "not fully built - skipping"), ship settled (not in transit), ship's location IS the star (`USSLocation.Kind.STAR`). The leg persists through NBT (`vc_tr_star` flag, empty target uuid) and is resumed by a chunk reload. The fleet beam ends at the star center (`TAG_TRANSFER_STAR`, `USSFleetOrbit.STAR_CENTER_Y`).
- **Display**: `getInfoData` "Stellar Injector" section (star size current/cap, buffer used/capacity, shell count/capacity + ACTIVE/under-construction). `tt.voidcraft_uss.injector.*` lang keys.
- **Tests (permanent):** `CargoHold.removeUnits` pin (items-first insertion order, then full 100 mB fluid units, clamped, sub-unit remainders retained, and 0/negative input ignored). The injector's drain primitive. The cost formula + cap were already pinned (`USSStellarEvolutionTest`). MTE tick/resolution glue is server-only (not bare-JVM testable).
- **Gate:** the suite is green with 1035 tests (0F/0E/0S). A playtest is still required (a mining ship uses SEND to the star. Size is capped. The max-size explosion path is reachable).

### Phase 5: STABILIZE command
- `USSWorkKind.STABILIZE` + `USSCommandStabilize` + registry/MUI editor/presets + `stabilizeTick` handler. Eligibility (matrix in blueprint, ripple-anchored base, scanned active ripple, bound stabilizer → else SKIP). Duration from node argument. Per-tick energy (stall), 2000-tick sensor consumption (UXV-over-UMV), weight tracking. Expiry weight readout (already in Phase 3, wired to live legs). Gateway sensor-cargo retrieval for matrix bases.
- **Tests:** SKIP conditions pinned. Consumption pace (1 sensor/2000 ticks). Tier/weight rules (UMV=1, UXV=2, last-consumed tier). Fibonacci integration.
- **Gate:** suite green + playtest (base with a matrix: STABILIZE window timed to expiry. Universium is multiplied. Base is cleared if acceleration occurs during the STABILIZE window).

### Phase 6: Polish, debug tooling, handoff
- Debug effects: scan N random ripples, set star to max size, set lifespan (s), and force expiry. Landed (rev 5): three infrastructure-shell debug items (`ItemVoidcraftDebugInfraShell`, the Dyson debug-item pattern, item → effect registry, 10% of the shell's capacity per click, and resource cost is not applied). The star's shell is built by the Injector and Lens debug items. The first ripple whose shell is not fully built is selected and revealed (scanned) by the Stabilizer debug item, and the shell is built on the ripple. The next ripple is selected by a full shell via `USSInfraBuild.firstIncompleteStabilizerRipple`.
- Log/tooltip polish (component blocks: station-only semantics in the tooltip. Matrix: command requirements).
- Final playtest pass. Mnemon record of the mechanic decisions. Git handoff commands (user commits).

## 5. Decisions (confirmed / chosen defaults: flag if wrong)

| # | Decision | Status / default |
|---|---|---|
| D1 | Evolution auto-ignites. The controller slot is upgraded in place to the outcome-type controller item (consumed only at terminal death) | **confirmed** |
| D2 | Supernova "fed enough matter" = star size boosted above original by the injector | **confirmed** |
| D3 | The three shell infrastructures are BUILT by station-only builder components (Satellite-Rail-Launcher pattern: component item is consumed by the standing base into the `USSInfrastructure` ledger, one unit / interval, capacity = shell triangle count). The Matrix is the only dormant component. Shells = USS-internal state + system-view render. A functional world MTE does not exist. One structure per target (star: Dyson XOR Injector XOR Lens, ripple: Stabilizer XOR Injector). Functional = fully built (rev 5, user correction) | **revised per user** |
| D4 | Matrix activation = new STABILIZE ship-program command (duration node argument). The user synchronizes the base's window to the natural expiry (acceleration causes base loss) | **revised per user** |
| D5 | Ripple-anchored base after evolution: re-resolve anchor index in the new ripple field. If the anchor is not a ripple, re-anchor to the star | default |
| D6 | Lens footprint 7×7×12 | **confirmed** |
| D7 | Explosion chance ramp: `F > 0.75 → 100%`, else linear `F/0.75` | default |
| D8 | Orbit speedup proportional to √consumed: per-tick advance `1 + sqrt(consumedMB)/ORBIT_SPEEDUP_DIVISOR` (placeholder divisor 200) | **confirmed (proportional)** |
| D9 | Injector vs star fluid reserve: reserve is fixed at first-siphon initialization. Size boost is a separate axis | default |
| D10 | Stacking: stabilizer rate is applied once (any active stabilizer). Matrix weights sum across bases | default |
| D11 | Energy: the injector uses cargo and time only (world structure). Matrix placeholder ~5000 EU/t while the leg runs (balance pass later) | default |
| D12 | Injector buffer (and all infrastructure internal state) at evolution | **wiped**. The whole system is reset: internal state is cleared, buffer cargo is lost (per user, rev 4: world structures are not destroyed) |
| D13 | Stabilizer target = the base's ANCHOR ripple (the builder target is the anchor, and the shell is active at expiry iff fully built). Supersedes the rev-4 "nearest scanned ripple binding" (moot: evolution clears the system) | **revised per user (rev 5)** |
| D14 | Matrix weight at expiry = tier of the last sensor consumed by each active leg (UMV = 1, UXV = 2). A leg cannot start when a sensor is unavailable (SKIP) | default |
| D15 | Acceleration wipe = the existing full `discardAllShips()` (all Voidships incl. bases + sites). Infrastructure (USS internal state) is preserved | **confirmed per user** |
| D16 | Injector cargo delivery = new SEND/TAKE target `TARGET_STAR` resolving to the injector buffer. The star is a first-class shared location so `MOVE target=star` → `SEND target=star` delivers. `TAKE target=star` retrieves | default |

## 6. Test strategy (standing directive)
- **Permanent tests:** `USSStellarEvolutionTest` covers the outcome table and chance boundaries. Expiry math tests cover pinned values, ratios, and Fibonacci. Acceleration tests cover reduction and orbit advance. Injector tests cover cap and cost. Lifecycle tests cover acceleration preservation and evolution or terminal-death clearing. NBT roundtrip tests cover the new `VoidcraftUSS` fields. Component catalog tests cover station-only validation. STABILIZE tests cover SKIP conditions and consumption pace. **`USSInfraShellTest`** covers the shared shell-geometry formula, pinned values, and monotonicity. **`USSInfraBuildTest`** covers typed keys, targets, exclusivity, fully built state, and builder mapping. **`USSInfraTest`** covers component item loadout to cargo key routing and serialized keys.
- **Scaffolding (delete on landing):** tests that only validate a phase's wiring against the implementation of each phase. Playtest + compile cover those.

## 7. File map (expected)
- New: `uss/USSStellarEvolution.java` (landed), `uss/USSCommandStabilize.java` (+ `USSWorkKind` entry, `USSCommandRegistry`/`USSProgramDefaults`/MUI editor entries, Phase 5), `multiblock/{StellarInjectorStructure,ContinuumStabilizerStructure,StellarLensStructure,StabilizationMatrixStructure,MTEVoidcraftStellarInjector,MTEVoidcraftContinuumStabilizer,MTEVoidcraftStellarLens,MTEVoidcraftStabilizationMatrix}.java` (all landed, Phase 2. Dormant, launcher pattern), `uss/USSInfraShell.java` (shell geometry shared by server and client, rev 5), `uss/USSInfraBuild.java` (types/targets/keys/capacity/exclusivity/built, rev 5), `item/ItemVoidcraftInfraComponent.java` (the three builder component items, rev 5)
- Modified: `uss/{VoidcraftUSS,USSConstants,MTEUnstableSolarSystem (builder pass + launcher exclusivity + render sync + decay gate),USSInfrastructure (keys),USSInfra (component keys + mapping)}.java`, `ship/VoidcraftComponent.java`, `ship/VoidcraftBlueprint.java` (station-only validation), `machine/{MTEVoidcraftGateway (component + sensor pull),MTEVoidbaseAssembler}.java`, `loader/VoidcraftLoader.java`, `gregtech/api/enums/MetaTileEntityIDs.java`, CustomItemList, `thing/block/TileEntityEyeOfHarmony.java` (star shell state, rev 5), `render/TileEntityVoidcraftShip.java` (ripple shell state, rev 5), `render/EOH/EOHRenderingUtils.java` (parameterized triangle-shell pass, rev 5), `render/EOH/EOHTileEntitySR.java` (star shell draw, rev 5), `render/RenderVoidcraftShip.java` (ripple shell draw, rev 5), MUI sections of `MTEUnstableSolarSystem`
- Tests: `uss/USSStellarEvolutionTest.java` (landed), expiry-math tests (landed), `uss/VoidcraftUSSTest.java` (extended, landed), `ship/VoidcraftComponentTest.java` (extended, landed), `ship/VoidcraftBlueprintTest.java` (extended, landed), `multiblock/StarInfrastructureStructureTest.java` (landed, Phase 2), `uss/USSInfraShellTest.java` + `uss/USSInfraBuildTest.java` + `uss/USSInfraTest.java` (rev 5, landed), STABILIZE command tests (new, Phase 5)
