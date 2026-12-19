{light_purple:Dimensions not included!}
Converts protomatter into antimatter
Use screwdriver to disable rendering
Passively consumes {var:base_consumption} + ({dark_aqua:Antimatter} * 1000)^(1.5 - {green:{bold:{underline:M}}}) {EU/t}
The consumption decays by 1% every tick when empty
Actively uses ({dark_aqua:Antimatter} * {var:active_base_mult})^(1.5 - {dark_purple:{bold:{underline:G}}}) {EU} per cycle to produce antimatter
{hr}
Cycles every second
Every cycle, the lowest amount of antimatter in the 16 antimatter hatches is recorded
All hatches with more than the lowest amount {red:lose half the difference!}
{red:Voids 10% of antimatter} if it runs out of energy/protomatter during a cycle
Base production per hatch is (1/16) * ({dark_aqua:Antimatter}^(0.5 + {gold:{bold:{underline:C}}})) of antimatter each cycle
Each hatch multiplies the base production per hatch with a random number pulled from
a normal distribution with a mean of 0.2 + {aqua:{bold:{underline:A}}} and a variance of 1
The total gain of antimatter can be negative!
{hr}
Can be supplied with stabilization fluids to improve antimatter generation
Each stabilization can only use one of the fluids at a time
{green:{bold:{underline:M}}}{green:agnetic Stabilization} (Consumes {dark_aqua:Antimatter}^0.5 {L} of fluid per cycle)
1. {fluid:fluidmolten.tengampurified} = {green:0.1}
2. {fluid:fluidliquid.temporalfluid} = {green:0.2}
3. {fluid:fluidmolten.magmatter} = {green:0.3}
{dark_purple:{bold:{underline:G}}}{dark_purple:ravity Stabilization} (Consumes {dark_aqua:Antimatter}^0.5 {L} of fluid per cycle)
1. {fluid:fluidmolten.spacetime} = {dark_purple:0.05}
2. {fluid:fluidliquid.spatialfluid} = {dark_purple:0.10}
3. {fluid:fluidmolten.eternity} = {dark_purple:0.15}
{gold:{bold:{underline:C}}}{gold:ontainment Stabilization} (Consumes {dark_aqua:Antimatter}^(2/7) {L} of fluid per cycle)
1. {fluid:fluidmolten.shirabon} = {gold:0.05}
2. {fluid:fluidmolten.magnetohydrodynamicallyconstrainedstarmatter} = {gold:0.10}
{aqua:{bold:{underline:A}}}{aqua:ctivation Stabilization} (Consumes {dark_aqua:Antimatter}^(1/3) {L} of fluid per cycle)
1. {fluid:fluidliquid.naquadahbasedliquidfuelmkv(depleted)} = {aqua:0.05}
2. {fluid:fluidliquid.naquadahbasedliquidfuelmkvi(depleted)} = {aqua:0.10}
