# Water purification with OpenComputers

Place one adapter next to the purification plant controller. The adapter exposes the whole line, including T1 and T2. You don't need Computronics or a transposer to read or control the machines.

Look for the method because another driver may name the component `gt_machine` instead of `gt_waterline`. If you have multiple plants, select one by its component address.

```lua
local component = require("component")
for address in component.list() do
  local methods = component.methods(address)
  if methods and methods.getWaterLineData ~= nil then
    local plant = component.proxy(address)
    local line, err = plant.getWaterLineData()
    assert(line, err)
    print(address, line.progressTicks, line.durationTicks)
    for _, unit in ipairs(line.units) do
      print(unit.tier, unit.x, unit.y, unit.z, unit.active, unit.workAllowed)
    end
  end
end
```

## getWaterLineData()

Version 1 returns a table with numeric `version`, `progressTicks` and `durationTicks`, boolean `active` and `workAllowed`, and an array of loaded linked `units`. Both tick counts are zero while idle. Progress starts at zero each cycle. Polling can miss a cycle boundary.

Each unit has a numeric `tier` (1 to 8), integer block coordinates `x`, `y`, `z`, and two booleans. `active` means the unit participates in the current cycle. `workAllowed` controls permission to run. Use coordinates to distinguish units of the same tier. Array order can change.

Each unit reports a string `state`. Older drivers omit it. Use `unit.state or "unknown"` when reading older snapshots.

| State | Meaning |
| --- | --- |
| `active` | The unit is running. Disabling it does not cancel the current cycle. |
| `disabled` | The unit is idle and work is off. |
| `incomplete_structure` | The structure is incomplete now or failed the check at cycle start. |
| `plant_idle` | The plant has no active cycle. |
| `waiting_next_cycle` | The plant skipped the unit because work was off at cycle start. Work is now on. |
| `insufficient_fluid` | Every candidate recipe lacked at least one required fluid at cycle start. |
| `no_recipe` | No recipe matched. The driver could not confirm a fluid shortage. |
| `fluid_output_full`, `item_output_full` | The corresponding output lacked space at cycle start. |
| `unknown` | No reliable reason is available, for example after reloading an idle unit mid-cycle. |

The plant records recipe failures once per cycle. Adding supplies or clearing outputs does not change that result until the next check. A newly linked unit has no selection history for the current cycle.

Active units report `successChance` as a number in percent, using the same calculation as the scanner. Idle units omit the chance and all fields below.

| Tier | Additional fields |
| --- | --- |
| 1, 2 | None |
| 3 | `reagentConsumed` counts mB of polyaluminium chloride consumed this cycle. |
| 4 | `ph` is the current numeric pH. |
| 5 | `temperature` gives kelvin. `phase` is `"heating"` or `"cooling"`. |
| 6 | `lensRequested` and `removedTooEarly` are booleans. When a lens cycle exists, `lens.name` gives the item registry name and `lens.damage` gives its numeric metadata. Wait for a request before swapping lenses. |
| 7 | `signal` is the four-bit control value. Zero is a valid instruction. |
| 8 | `pairFound` is true once the unit finds the correct pair. |

## Work permission

- `plant.setWaterLineWorkAllowed(allowed)` sets the plant's work permission.
- `plant.setWaterUnitWorkAllowed(x, y, z, allowed)` targets one loaded unit linked to this plant.

Pass a boolean for `allowed`. Both methods return the resulting permission, so `false` means disabled. The plant chooses participants at cycle start. Enabling a unit mid-cycle does not enroll it in that cycle.

All three methods return `nil` and an error string if the plant is unavailable. The unit setter also returns this pair if the target is missing or unlinked.
