The Dimensional Gateway is the module for Voidcraft flights into and out of the Eye of Harmony's
star system. The gateway docks on one of the Eye of Harmony's five free faces.
{gold:{hr:87}}
{blue}How it works:
- Feed a {gold}Voidcraft{gray} ship item (digitized by a Voidcraft Assembler) into
  the {gold}input buses{gray}. A launch consumes one ship from the input buses.
- Right-click the gateway with a {gold}Voidbase blueprint{gray} (from the Voidbase
  Assembler) to load the blueprint into the blueprint slot. The blueprint is KEPT. Each Constructor launch copies the blueprint data into the ship.
- The ship flies into the docked system through the gateway. The flight includes outbound travel, the ship's program, and return travel.
{blue}Docking:
- Build the gateway with the gateway's back plate against a free face of the Eye of
  Harmony (any face but the controller's), centered on the face's 3x3 opening.
- The scanner has the message "Docked on an Eye of Harmony" when the gateway is linked.
{blue}Sizes:
- Three sizes are picked by how you build the gateway (hologram projector stack 1, 2 or 3):
  a {gold}1x1{gray}, {gold}3x3{gray} or {gold}5x5{gray} opening in a 3x3x3, 5x5x4 or 7x7x5 body.
- A ship fits when the ship's width and height fit the opening. The ship's length is not a constraint. Larger ships are refused.
- Transit speed is x2 for each size step of headroom. A 1x1 ship through a 5x5 opening transits 4x faster.
- The controller sits in the frame directly below the opening. The opening runs
  back to the back plate and must stay clear. The opening has a window into the system.
{blue}Launch requirements:
- A mission role is required ({gold}Miner{gray}, {gold}Starlifter{gray},
  {gold}Explorer{gray} or {gold}Constructor{gray}). The role is set at digitization time.
- At least one {gold}input bus{gray} (the ship source) and one {gold}output
  bus{gray} (the return path) are required in the shaft walls. Input hatches are the fuel source.
- The docked Eye of Harmony must be running a star system with a free ship slot.
- A Storage Bay must be docked on the same Eye of Harmony. The Storage Bay receives the cargo.
{blue}Voidbase construction (the Constructor role):
- A Constructor launch requires a blueprint in the blueprint slot. The ship leaves
  with a copy of the blueprint and a partial parts loadout. Component blocks and covers are pulled from the input
  buses. The loadout is capped at the construction site remaining at the target anchor.
- In flight, the first Constructor creates the {gold}construction site{gray} (a gray
  wireframe at the anchor). Further Constructors fill the construction site. When construction is complete the
  Voidbase stands at the anchor. One base is allowed per anchor.
{gold:{hr:87}}
{blue}After the mission:
- A ship's {gold}integrity{gray} is the ship's {gold}time limit{gray}. Integrity drops by 1 every
  second while the ship is in the system. Integrity starts at the ship's maximum.
- A ship that finishes before the time runs out returns to the gateway's
  {gold}output bus{gray}. The ship has restored integrity and is ready to fly again.
- A ship that runs out of time is lost with the ship's cargo.
- Mined cargo lands in the Storage Bay's shared pool. Cargo is pulled from the pool with an output
  bus.
{gold:{hr:87}}
If the star burns out while a ship is away, the ship is lost with the ship's cargo. A ship that is already in flight
is not recovered. Voidbases and construction sites are lost with the star as well.
