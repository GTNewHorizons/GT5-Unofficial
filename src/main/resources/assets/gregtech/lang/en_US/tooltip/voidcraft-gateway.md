The Dimensional Gateway: the module that sends Voidcraft into the Eye of Harmony's
star system and receives them back. It docks on one of the Eye of Harmony's five
free faces.
{gold:{hr:87}}
{blue}How it works:
- Feed a {gold}Voidcraft{gray} ship item (digitized by a Voidcraft Assembler) into
  the {gold}input buses{gray} — a launch consumes one ship from them.
- Right-click the gateway holding a {gold}Voidbase blueprint{gray} (from the Voidbase
  Assembler) to load it into the blueprint slot. The blueprint is KEPT — every
  Constructor launch copies its data into the ship.
- The gateway launches the ship into the system it is docked on: outbound
  flight, the ship's program, and the return flight.
{blue}Docking:
- Build the gateway with its {gold}back plate against a free face{gray} of the Eye of
  Harmony (any face but the controller's), centered on the face's 3x3 opening.
- The scanner shows "Docked on an Eye of Harmony" when it is linked.
{blue}Sizes:
- Three sizes, picked by how you build it (hologram projector stack 1, 2 or 3):
  a {gold}1x1{gray}, {gold}3x3{gray} or {gold}5x5{gray} opening in a 3x3x3, 5x5x4 or 7x7x5 body.
- A ship fits when its width and height fit the opening (its length does not
  matter). Larger ships are refused.
- A ship with room to spare {gold}enters and leaves the system faster{gray}: x2 per
  size step of headroom (a 1x1 ship through a 5x5 opening transits 4x faster).
- The controller sits in the frame directly below the opening; the opening runs
  back to the back plate and must stay clear. It shows a window into the system.
{blue}Launch requirements:
- The ship must carry a mission role ({gold}Miner{gray}, {gold}Starlifter{gray},
  {gold}Explorer{gray} or {gold}Constructor{gray}, set at digitization time).
- At least one {gold}input bus{gray} (the ship source) and one {gold}output
  bus{gray} (the return path) in the shaft walls; input hatches pay the fuel.
- The docked Eye of Harmony must be running a star system with a free ship slot.
- A Storage Bay must be docked on the same Eye of Harmony; it receives the cargo.
{blue}Voidbase construction (the Constructor role):
- A Constructor launch needs a blueprint in the blueprint slot. The ship leaves
  with a copy of the blueprint plus a partial parts loadout, pulled from the input
  buses (component blocks and covers) and capped at the construction site
  remaining at the target anchor.
- In flight the first Constructor creates the {gold}construction site{gray} (a gray
  wireframe at the anchor); further Constructors fill it. When it is complete the
  Voidbase stands there — one base per anchor.
{gold:{hr:87}}
{blue}After the mission:
- A ship's {gold}integrity{gray} is its {gold}time limit{gray}: it drops by 1 every
  second while the ship is in the system, starting at the ship's maximum.
- A ship that finishes before its time runs out comes back into the gateway's
  {gold}output bus{gray} with its integrity restored, ready to fly again.
- A ship that runs out of time is lost with its cargo.
- Mined cargo lands in the Storage Bay's shared pool; pull it off with an output
  bus.
{gold:{hr:87}}
If the star burns out while a ship is away, the ship is lost with its cargo —
the system cannot catch what is already in flight. Voidbases and their
construction sites are lost with the star as well.