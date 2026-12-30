The Voidbase Assembler reads a station built from Voidcraft component blocks in the
build volume of the assembly bay. The station is validated with the BASE rules (the ship rules minus
the thruster audit, because a Voidbase is immobile) and is digitized into a single non-stackable Voidbase blueprint
item. The component blocks are cleared.
{gold:{hr:87}}
{blue}Assembly bay:
- The machine is an assembly bay: a fixed control room (the controller is in the window wall of the control room, facing the
  bay) and a bay that wraps the build volume in front of the control room.
- The bay comes in three tiers. The build volume is set by the largest complete bay:
  T1 7x7x7, T2 11x11x11, T3 15x15x15.
- Upgrade by removing the bay shell and building the bigger one around the same control room.
  The bay grows outward from the controller, so the bay floor drops one block per tier.
- The bay's far end stays open. Walk in to build. Hatches go in the hatch slots of the control room's back wall.
- The hologram of the build floats over the control room's hologram table.
- Use a hologram projector with a stack of 1, 2 or 3 to preview tier 1, 2 or 3.
{gold:{hr:87}}
{blue}How it works:
- Build a station out of Voidcraft components inside the assembly bay's build volume.
- Exactly one Controller, at least one Frame, and at least 3 components are required.
- Engines and thruster nozzles are not required because bases do not move. Nozzles are inert if placed.
- The volume is scanned, the station is validated, and then the station is digitized.
{blue}Validation (base rules):
- Exactly one Controller (required).
- At least one Frame.
- At least 3 components total.
- Cover-only catalog entries (everything except Controller and Frame) must be placed as covers on hull faces.
- Component tier must be at or below the bay tier.
{gold:{hr:87}}
{blue}Component tiers:
- Components come in three tiers. Each tier corresponds to one voltage: Mk I (UIV), Mk II (UMV), Mk III (UXV).
- The bay tier is also the highest component tier supported by the Assembler:
  T1 bay -> Mk I, T2 bay -> up to Mk II, T3 bay -> up to Mk III.
- Frames host covers of the same tier or a lower tier. All frames in a build must be the same tier.
- The utility covers (armor, cargo, fuel, power cell, mining, siphon, scanner, fabricator, drone bay,
  repair bay) come in Mk I, Mk II and Mk III. Engines and power sources tier by family,
  several per tier with different trade-offs:
  UIV engines: Plasma Nozzle (no fuel, slowest), Ion Drive (sips Xenon, heavy power draw),
  Fusion Rocket (fast, burns Deuterium). UIV power: Solar Panel (scales with the star),
  Fission Reactor (flat output, Uranium-238 launch fee).
  UMV engines: Magnetoplasma Drive (efficient, very heavy power draw), Fusion Torch (very fast,
  burns Helium-3, wears the hull), Light Sail (free, scales with the star). UMV power: Stellar
  Concentrator (scales with the star), Fusion Reactor (flat), Dyson Receiver (scales with the swarm).
  UXV engines: Antimatter Torch (fastest, ruinous fuel and hull wear), Field Drive (speed ignores
  mass, enormous power draw). UXV power: Antimatter Reactor (flat), Hawking Collector (compact
  remnants only).
{gold:{hr:87}}
{blue}Controller screen:
- The controller screen has a live view of the build in the volume. The display includes a turning hologram,
  the station's stats, and digitization problems.
{gold:{hr:87}}
{blue}Output:
- Each station has one non-stackable, REUSABLE Voidbase blueprint item as output. The item has the full blueprint,
  the derived stats and the controller's stored program (if any) in the item's NBT.
- The blueprint is NOT consumed. The gateway copies the blueprint into the Constructor's payload at launch.
  The item stays in the gateway's blueprint slot for the next launch. Several Constructors can build the same
  base from the same blueprint. The first Constructor creates the construction site. The rest fill the site.
- If the output bus cannot accept the item, the operation aborts and the component blocks remain.
{gold:{hr:87}}
Bases are anchored to the star, a planet, or a ripple point. Each base sits at the ship hover point of the target.
Planet orbits move the hover point. A base loses integrity at 1 per second. When integrity reaches zero, the base is
decommissioned. Bases are powered by the energy buffer and Solar Panel covers of the base.
