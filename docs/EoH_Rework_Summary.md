# Eye of Harmony rework: project summary

*Status as of 2026-11-16. Everything is creative-only. Recipes are not yet implemented, and the latest work has not been tested in
game or committed.*

## The idea

The Eye of Harmony is a giant machine. The rework makes the Eye of Harmony a **simulator of
small, temporary solar systems**. The machine ignites a star with planets around the star, and the system lives for a
limited time before the system dies.

The machine does not produce output independently. Everything the player gets out of a system comes from **Voidcraft**:
spacecraft the player designs block by block, programs, and launches into the system. Voidcraft mine planets,
harvest the star, scan for spacetime anomalies and build space stations.

The aim is to replace randomness with planning and automation:

- **Ship design:** what to build, and how big.
- **Fleet programming:** what each ship does.
- **Timing:** how to get the most out of a system before the system collapses, and what the system turns into next.

## How it works

### 1. The star system (the new Eye of Harmony)

- **Ignition:** the player builds the large spherical multiblock and inserts a **star controller** item. There
  are 16 star classes, from red dwarfs to neutron stars, black holes and gravastars, and the controller decides
  which one ignites.
- **What's in a system:**
  - **Planets:** many star classes come with planets. There are 12 planet types (rocky, ocean, volcanic, gas giant,
    rare-earth and so on), each with separate ores, and the orbits are drawn live around the star.
  - **The star:** the star has stellar materials that can be siphoned off as fluids.
  - **Ripples:** a hidden field of spacetime ripples that explorers can find.
- **Lifetime:** every system has a limited life. When the system runs out, the star expires and the machine outputs
  **Molten Spacetime** and, depending on what the player prepared, **Universium**. The outputs are delivered to the docked Storage
  Bays. Universium is the rework's main
  endgame reward.
- **Stellar evolution:** at expiry the star may evolve into another class instead of dying. A red supergiant goes
  supernova, a supernova becomes a neutron star or a black hole, and so on. The outcome depends on how much of
  the star was harvested and whether the star was fed. If the star evolves, a new system ignites automatically on the same
  controller with fresh planets and ripples, and everything from the system before evolution is wiped. If the star does not, the
  system ends and the controller is consumed.
- **Speeding up time:** pouring Tachyon Rich Temporal Fluid into the machine shortens the star's life and makes
  the planets orbit faster. The catch is that every ship and station in the system is destroyed when the player
  accelerates time.
- **Visuals:** the star renders with animated surfaces, a glowing corona, halos for exotic stars, and a full
  supernova show with a shock wave when a star explodes.

### 2. Building Voidcraft

- **Assemblers:** ships are built in a **Voidcraft Assembler** and stations in a **Voidbase Assembler**. Each is an
  assembly bay with a control room and a bay that comes in three sizes:

  | | Tier 1 | Tier 2 | Tier 3 |
  |---|---|---|---|
  | Ship | 1×1×3 | 3×3×6 | 5×5×10 |
  | Station | 7×7×7 | 11×11×11 | 15×15×15 |

  A hologram of the build floats over the control room table while the build is digitized.
- **What a ship is made of:**
  - one **controller** block (the ship's brain).
  - **frame** blocks that make up the hull.
  - **covers** on the faces of the frames, which provide everything the ship can do: engines, cargo pods, fuel
    tanks, power cells, solar panels and reactors, mining arrays, star siphons, scanner dishes, fabricators,
    cargo drone bays, armour and repair bays.
  - Larger dedicated modules exist too: a heavy mining array, and station-only infrastructure builders.
- **Technology tiers** follow the endgame voltages: Mk I = UIV, Mk II = UMV, Mk III = UXV.
  - Utility covers come in all three marks. Each mark is roughly four times as strong.
  - Engines and power sources come as several families per tier, each with a separate trade-off:
    - **UIV:** Plasma Nozzle (fuel-free, slowest), Ion Drive (sips fuel, needs lots of power), Fusion Rocket
      (fast, thirsty). Power: Solar Panel and Fission Reactor (paid for with Uranium-238 at launch).
    - **UMV:** Magnetoplasma Drive (efficient, very power-hungry), Fusion Torch (very fast, wears the hull), Light
      Sail (free, but only as fast as the star is bright). Power: Stellar Concentrator, Fusion Reactor and Dyson
      Receiver (powered by the system's Dyson Swarm).
    - **UXV:** Antimatter Torch (fastest, ruinous fuel and hull wear) and Field Drive (speed ignores the ship's
      weight, enormous power draw). Power: Antimatter Reactor and Hawking Collector (only works at black holes
      and other collapsed stars).
    - Solar-type power and sails love bright stars. The Hawking Collector loves dead ones, so the right fleet
      depends on the system.
  - Frames have technology mark limits. The bay size limits which tier the assembler accepts, so a bigger bay
    is the upgrade path for both size and technology.
- **Digitizing:** the assembler checks the build (one controller, engines facing backwards, enough hull
  integrity, matching frame tiers and so on), removes the blocks, and turns the ship into a single item with
  the design and stats. A station becomes a reusable **Voidbase blueprint**.
- **Controller screen:** both assemblers have a live view of the build before digitization: a turning hologram, the build stats
  (each with a tooltip breaking the stats down by part) and every problem that would stop the digitize.

### 3. Programming

- Every ship and station runs a **program** in a block-based visual editor (similar to Scratch). The editor is opened by
  right-clicking the ship item or the controller.
- **Commands:**
  - **Flight:** move to a planet, the star, a ripple, another ship or home.
  - **Work:** mine, scan, siphon, build a station.
  - **Cargo:** send to or take from nearby ships.
  - **Data:** read and write shared variables.
  - **Waiting and stopping.**
  - **Station-only:** repair, stabilize.
  - **Loops:** IF, WHILE and REPEAT, which can check live ship stats such as "cargo full" or "integrity".
- **Presets** have ready-made programs: miner, starlifter, explorer, builder, stabilizer.
- **Capability gating:** the editor has command limits based on the ship's parts.

### 4. Launching and running missions

- **The modules:** a **Dimensional Gateway** is used for ships in and out of the system, and a **Storage Bay** receives
  what they bring back. Both dock on the Eye of Harmony's five free faces, in any mix.
- **Gateway sizes:** the Gateway comes with a 1×1, 3×3 or 5×5 opening. The opening limits how wide and tall a ship can
  be. Ships with room to spare enter and leave the system faster. The opening has a window into the system, with
  the star far inside.
- **Launching:** the player puts a ship item into the Gateway along with cargo and fuel. Fuel is consumed by most engines
  while flying (Xenon, Deuterium, Argon, Helium-3 or Antimatter). Reactors charge a one-time fuel fee at launch.
  A ship that runs short of power or fuel stalls mid-flight while flight time continues.
- **In the system:** the ship enters at the edge of the system, flies to the ship's targets and runs the ship's program. Ships
  working a planet orbit the planet.
- **Time limit:** a ship's **integrity** counts down every second the ship spends inside, and faster near hot stars.
  - A ship that finishes in time comes back out through the Gateway with full integrity and can be reused.
  - The ship's cargo (ores, stellar fluids) is delivered to the Storage Bay.
  - A ship that runs out of integrity is lost along with the ship's cargo.
  - This is the intended trade-off: reusable ships against cheap expendable swarms.
- **Roles** come from the parts that the ship has:
  - **Miners** strip planets of ores.
  - **Starlifters** siphon stellar plasma from the star.
  - **Explorers** scan for ripples.
  - **Constructors** have a station blueprint and the blueprint's parts. The station is built on site.
  - **Logistics ships** move cargo between ships.

### 5. Stations and infrastructure

- **Voidbases** are permanent stations (until the system ends) built around the star, a planet or a ripple.
  Planet stations orbit the planet. Stations run programs for mining, fleet repair, and
  station infrastructure.
- **Infrastructure** is built by stations that have the right builder module. Parts are required:
  - **Dyson Swarm:** satellite launchers fill the star's swarm with power satellites, which feed the fleet's Dyson
    Receivers.
  - **Stellar Injector:** feeds matter into the star. Star size increases, which influences how the star evolves (a fed supernova
    becomes a neutron star instead of a black hole).
  - **Continuum Stabilizer:** built around a ripple. When complete, the Universium yield is multiplied
    at expiry fifty times.
  - **Stellar Lens:** turns a neutron star's death into a gravastar.
  - **Stabilization Matrix:** a station module the player activates with the STABILIZE command, timed to land on
    the star's expiry and fed UMV or UXV field generators. The Universium yield is further multiplied by each active matrix
- **Universium in practice:** the endgame loop is to scan ripples, build stabilizers and time matrix windows to the
  natural expiry. Speeding up time conflicts with this, because acceleration causes station loss.

## What's done

- **The star system:** the full system with 16 star classes, planets, ores, star materials, the ripple field,
  lifetimes, expiry yields, stellar evolution, the time-acceleration mechanic, and visuals including the new
  shader-based star and supernova effects.
- **Ships:**
  - The complete design pipeline: component blocks, the covers, the Mk I–III and UIV–UMV–UXV tier system,
    validation and stats.
  - Both assemblers have the new three-tier assembly bay and the assembly bay's dedicated blocks.
  - 3D icons for ship and blueprint items.
- **Missions:**
  - The Gateway and Storage Bay loop: launches, fuel, integrity, cargo return, losses.
  - In-flight ship rendering, transfer beams, and ships and stations orbiting planets.
- **Programming:** the full language (commands, variables, conditions, loops, presets) and the new visual editor.
- **Stations:** constructor building, anchored stations, repair, cargo transfer between ships.
- **Infrastructure:** the Dyson Swarm, Injector, Stabilizer, Lens and Matrix, all built and working in the expiry
  and evolution rules.
- **Reliability fixes:**
  - The Gateway does not lose cargo.
  - The assembler duplication exploit is closed.
  - The system is paused by a broken structure. The system is not wiped.
  - The machine does not delete nearby world blocks.
  - Only resources that fit the cargo capacity are burned.
  - Copied ships do not interfere with each other.
- **Tests:** an automated suite of about 880 tests covers the game rules.

## What's missing

- **Features from the original proposal that aren't built:**
  - The **Dimensional Extractor**: pulling items, fluids and energy out of the system without ships returning.
  - **Ignition cost:** hydrogen and helium. Ignition currently only takes the controller item.
  - **Energy outside the system:** ships and stations use a real power budget. The power budget is not connected to
    the player's EU network. Power is not sent home by the swarm.
  - **Hyperlanes and rail accelerator stations** would provide faster travel and remote cargo drop-off.
  - **Trace Universium** from mid-tier stars. Universium currently only comes at expiry.
  - **Keeping ships out of normal storage:** ship items can currently be stored like any other item.
- **Before release:**
  - **Recipes** for every new block and item.
  - NEI pages and in-game documentation.
  - Translations beyond English.
  - **A balance pass:** most numbers are placeholders.
- **Housekeeping:** the test suite and planning docs aren't committed.
- **Untested in game:** the latest work: the new star visuals, the assembly bays, component tiers, planet orbits
  and the program editor.

## What's planned / open decisions

1. **Verify the latest work in game** and commit the work, including the tests.
2. **Decide the Star Igniter.** The proposal's idea, using Universium to force a white dwarf to go supernova
   early, is replaced in practice by stellar evolution, the injector and time acceleration. Either confirm the
   replacement and update the proposal, or build the Star Igniter.
3. **Finish the module loop:** the Dimensional Extractor (the last module for the free faces).
4. **Energy model and ignition cost:** what the Dyson Swarm produces, what costs power, and the hydrogen and helium
   to ignite. Both are needed before balancing.
5. **Remaining constructor infrastructure** (hyperlanes, rail accelerators) and the mid-tier Universium trickle.
6. **Release pass:** recipes, balance, Universium supply against the rest of the modpack's demand, NEI,
   translations and documentation.
