The Voidbase Assembler reads a station built out of Voidcraft component blocks from the
build volume of its assembly bay, validates it with the BASE rules (the ship rules minus
the thruster audit — a Voidbase is immobile), digitizes it into a single non-stackable Voidbase blueprint
item, and clears the component blocks.
{gold:{hr:87}}
{blue}Assembly bay:
- The machine is an assembly bay: a fixed control room (the controller sits in its window wall, facing the
  bay) and a bay that wraps the build volume in front of it.
- The bay comes in three tiers. The largest complete bay sets the build volume:
  T1 7x7x7, T2 11x11x11, T3 15x15x15.
- Upgrade by taking the old bay shell down and building the bigger one around the same control room.
  The bay grows outward from the controller, so its floor drops one block per tier.
- The bay's far end stays open: walk in to build. Hatches go in the hatch slots of the control room's back wall.
- The hologram of the build floats over the control room's hologram table.
- Use a hologram projector with a stack of 1, 2 or 3 to preview tier 1, 2 or 3.
{gold:{hr:87}}
{blue}How it works:
- Build a station out of Voidcraft components inside the assembly bay's build volume.
- The station must contain exactly one Controller, at least one Frame, and be at least 3 components.
- No engines or thruster nozzles are required — bases do not move. Nozzles are inert if placed.
- The Assembler scans the volume, validates the station, and then digitizes it.
{blue}Validation (base rules):
- Exactly one Controller (required).
- At least one Frame.
- At least 3 components total.
- Cover-only catalog entries (everything except Controller and Frame) must be placed as covers on hull faces.
- Component tier must be at or below the bay tier.
{gold:{hr:87}}
{blue}Component tiers:
- Components come in three tiers, one per voltage: Mk I (UIV), Mk II (UMV), Mk III (UXV).
- The bay tier is also the highest component tier the Assembler digitizes:
  T1 bay -> Mk I, T2 bay -> up to Mk II, T3 bay -> up to Mk III.
- Frames host covers of their own tier or lower, and every frame of a build must be the same tier.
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
- Shows the build in the volume live: a turning hologram (drag to turn it), the station's stats
  (hover a stat for the parts it comes from) and every problem that keeps it from being digitized.
{gold:{hr:87}}
{blue}Output:
- One non-stackable, REUSABLE Voidbase blueprint item per station, carrying the full blueprint,
  the derived stats and the controller's stored program (if any) in its NBT.
- The blueprint is NOT consumed: the gateway copies it into the Constructor's payload at launch, and the
  item stays in the gateway's blueprint slot for the next launch. Several Constructors can build the same
  base from the same blueprint — the first one creates the construction site, the rest fill it.
- If the output bus cannot accept the item the operation aborts and the component blocks are kept.
{gold:{hr:87}}
Bases are anchored to the star, a planet, or a ripple point and sit at that target's ship hover point,
which follows the target (planet orbits). A base loses integrity at 1 per second; at zero it is
decommissioned. Bases are powered by their own energy buffer and Solar Panel covers.
