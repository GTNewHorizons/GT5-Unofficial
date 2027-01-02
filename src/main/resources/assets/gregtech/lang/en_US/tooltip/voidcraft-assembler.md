The Voidcraft Assembler (part of the Eye of Harmony rework) reads a ship built from
Voidcraft component blocks in the build volume of the assembly bay. The ship is validated,
is digitized into a single non-stackable Voidcraft item, and the component blocks are cleared.
{gold:{hr:87}}
{blue}Assembly bay:
- The machine is an assembly bay: a fixed control room (the controller is in the window wall of the control room, facing the
  bay) and a bay that wraps the build volume in front of the control room.
- The bay comes in three tiers. The build volume is set by the largest complete bay:
  T1 1x1x3, T2 3x3x6, T3 5x5x10.
- Upgrade by removing the bay shell and building the bigger one around the same control room.
  The bay grows outward from the controller, so the bay floor drops one block per tier.
- The bay's far end stays open. Walk in to build. Hatches go in the hatch slots of the control room's back wall.
- The hologram of the build floats over the control room's hologram table.
- Use a hologram projector with a stack of 1, 2 or 3 to preview tier 1, 2 or 3.
{gold:{hr:87}}
{blue}How it works:
- Build a ship out of Voidcraft components inside the assembly bay's build volume.
- Exactly one Controller and at least 3 components are required. At least one engine cover is on the ship's BACK (+Z).
- The volume is scanned, the ship is validated, and then the ship is digitized.
{blue}Validation:
- Exactly one Controller (required).
- Engine covers are on the ship's BACK (+Z). The nose is on the model's −Z side.
- Exhaust plume: the blocks directly behind each back-facing thruster must be clear of Voidcraft blocks for the plume length (3 to 10 blocks by family).
  The Light Sail and Field Drive have a plume length of zero. An engine is "Engine blocked" when the required blocks are not clear.
- At least 3 components total.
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
  the ship's stats, and digitization problems.
{gold:{hr:87}}
{blue}Output:
- Each ship has one non-stackable Voidcraft item as output. The item has the blueprint, stats, role set and
  hybrid efficiency in the item's NBT. The Unstable Solar System gateway consumes the item later.
- If the output bus cannot accept the item, the operation aborts and the component blocks remain.
{gold:{hr:87}}
This machine is a parallel to the legacy Eye of Harmony. The legacy Eye of Harmony is unchanged.
