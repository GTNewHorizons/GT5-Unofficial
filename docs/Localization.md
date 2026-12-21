# Localization Guide

This document is the canonical reference for all localization work in GT5-Unofficial.
If you are touching the lang file, adding translatable strings in Java, or doing a localization
rework, read this first.

---

## 1. Java API - Which Method to Use

### 1.1 `StatCollector.translateToLocal(key)`
Use for any text that is **generated on the client side**, such as item tooltips, item names, GUI labels,
WAILA/NEI output, anything inside a `@SideOnly(Side.CLIENT)` context, or any time when `world.isRemote` is true.

```java
import net.minecraft.util.StatCollector;

String name = StatCollector.translateToLocal("gt.item.item_name.name");
```

> **Server-only logging**: It's fine to call `StatCollector.translateToLocal` on the server for text that is
> only ever written to the server log, since sometimes you need to log user-visible text.
>
> However, do not introduce translation keys for the sole purpose of server-only logging - dedicated servers
> only ever load `en_US.lang`, so there is no localization benefit to justify it.
>
> (Do note that server threads on LAN & Singleplayer will use the host client's language instead.)

### 1.2 `StatCollector.translateToLocalFormatted(key, args...)`
Same as above but with format substitution. Use when the translated string contains `%s`
placeholders.

> **Never use these two methods in code that runs server-side for chat output.** On a server, the loaded
> language may differ from the client's, so the message will be translated to the wrong language. Use
> `GTUtility.sendChatTrans` or `ChatComponentTranslation` instead.

### 1.3 `GTUtility.sendChatTrans(player, key, args...)` - Chat Messages
Use for sending a single translated message to a player. Internally wraps `ChatComponentTranslation`,
which ships the raw key over the network and lets the **client** translate it. This works correctly
in both singleplayer and multiplayer.

```java
import gregtech.api.util.GTUtility;

// Server-side (inside a TileEntity, Command, Event handler, etc.)
GTUtility.sendChatTrans(player, "gt.chat.error.machine_broken", machineName);
// lang: gt.chat.error.machine_broken=Your machine %s has broken!
```

> **Singleplayer vs. Multiplayer:**
>
> `sendChatTrans` is safe in both environments. In singleplayer, the integrated server sends the
> `ChatComponentTranslation` to the local client. On a dedicated server, it is sent over the network.
> Either way, translation happens on the client in the player's own language.
>
> Never pre-translate the string with `StatCollector` before passing it to chat - this breaks multiplayer
> because translation would happen with the server's (possibly wrong) lang file.

> **Placeholders**: Like all lang keys, chat keys should use `%s` (or positional `%1$s`) for every
> argument, with numbers formatted in Java first. To show a literal percent sign, write `%%`.
> See [section 3](#3-format-placeholders) for why.

> **Translating arguments (nesting)**: If an argument itself needs to be translated (e.g. a machine or mode
> name), pass a `ChatComponentTranslation` as the argument instead of a pre-translated string.
> `ChatComponentTranslation` accepts other `IChatComponent`s as arguments, so each nested key is also
> translated on the client. This works with `sendChatTrans` too, since it passes its arguments straight through.
>
> ```java
> GTUtility.sendChatTrans(
>     player,
>     "gt.chat.info.mode_changed",
>     new ChatComponentTranslation("gt.mode.fast"));
> // lang: gt.chat.info.mode_changed=Mode changed to %s
> // lang: gt.mode.fast=Fast
> ```

### 1.4 `GTUtility.sendChatComp(player, component)` - Complex Chat Messages
Use when a single message needs multiple independently-formatted parts (e.g. a colored item name
followed by plain text). Build an `IChatComponent` manually and pass it in.

```java
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;

IChatComponent msg = new ChatComponentTranslation("gt.chat.info.found_item")
    .appendSibling(
        new ChatComponentText(itemName)
            .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)));
GTUtility.sendChatComp(player, msg);
```

### 1.5 MUI2 - `IKey.lang(key, args...)`
For widgets inside **ModularUI 2** GUIs (`modularui2` package):

```java
import com.cleanroommc.modularui.api.IKey;

// Simple key
IKey.lang("gt.gui.my_label").asWidget()

// Key with placeholders
IKey.lang("gt.gui.tick_rate", tickRate)

// As tooltip line
tooltip.addLine(IKey.lang("gt.gui.my_tooltip"))
```

> **MUI2 color note:**
> Using `.color()` in ModularUI2 GUIs hardcodes the color. Instead, use one of these, from most to least preferred:
> 1. **First:** a [Theme](https://github.com/GTNewHorizons/GT5-Unofficial/blob/master/src/main/java/gregtech/api/modularui2/GTWidgetThemes.java) key.
> 2. **Then:** `EnumChatFormatting` in Java.
> 3. **Last:** `§` codes in the lang file (only for multi-color sequences).

### 1.6 Scanner & Sensor Info Data - `IGregTechDeviceInformation`
Machines show info to scanners, sensor cards and metrics covers through `getInfoData(List<IChatComponent> info)`.
It runs on the server, but the lines are read on the client. So anything that depends on the reader's language,
number format or fluid unit must go in as a chat component, never as a string built on the server.
Don't call `StatCollector`, `formatNumber`, `formatFluid` or `getFluidUnit` in it.

- **Text** - `new ChatComponentTranslation(key, args...)`, with `%s` for every argument (see [section 3](#3-format-placeholders)).
- **Numbers** - `new ChatComponentNumber(value)` (GTNHLib). The reader's client formats it.
- **Fluid amounts** - `new ChatComponentFluid(amount)` (GTNHLib) shows the number with the reader's unit (L or mB).
  Use `ChatComponentFluidUnit.amount(value, colour)` when only the number should be coloured and the unit left plain.
- **Names** - nest a `ChatComponentTranslation` for a lang key, `ChatComponentItemName(stack)` for an item and
  `ChatComponentFluidName(stack)` for a fluid, so they're named in the reader's language.
- **True / False** - `IGregTechDeviceInformation.trueFalse(value)`.
- **Extra lines** - `getExtraInfoData(List<IChatComponent> info)` follows the same rules. The scanner shows
  these under their own heading.

```java
@Override
public void getInfoData(List<IChatComponent> info) {
    info.add(new ChatComponentTranslation("GT5U.infodata.hatch.output"));
    info.add(
        new ChatComponentTranslation(
            "GT5U.infodata.hatch.output.fluid",
            (mFluid == null ? new ChatComponentTranslation("GT5U.infodata.hatch.output.fluid.none")
                : new ChatComponentFluidName(mFluid))
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GOLD))));
    info.add(
        new ChatComponentTranslation(
            "GT5U.infodata.progress",
            new ChatComponentNumber(mProgresstime / 20)
                .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
            new ChatComponentNumber(mMaxProgresstime / 20)
                .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
}
// lang: GT5U.infodata.hatch.output=§9Output Hatch§r
// lang: GT5U.infodata.hatch.output.fluid=Stored Fluid: %s
// lang: GT5U.infodata.hatch.output.fluid.none=No Fluid
// lang: GT5U.infodata.progress=Progress: %s s / %s s
```

> **Colours:**
> - `§` codes in a lang string only colour the lang string's own text, not a component passed in as an argument.
>   Colour the argument in code with `setChatStyle(new ChatStyle().setColor(...))` instead.
> - Give each component its own `new ChatStyle()`. Vanilla rewires a style's parent when the component is used,
>   so sharing one style between components can change their colours.
>
> **Plain arguments:** an argument that isn't a chat component is shown with `String.valueOf`, so a raw number
> skips number formatting (a `double` shows as `123456.78901234`). Only pass plain values for things that should
> never be formatted, like IDs, tiers and coordinates.
>
> **Reading the lines:** sensor cards and metrics covers store the components and draw them on the client.
> Mods that need plain text (such as OpenComputers) can use `IGregTechDeviceInformation.toPlainText(lines)`, which
> translates on the side it runs on.

---

## 2. Text Formatting

Use `EnumChatFormatting` constants. Concatenate them directly with strings.

```java
import net.minecraft.util.EnumChatFormatting;

String text = EnumChatFormatting.RED + "Warning: " + EnumChatFormatting.WHITE + "do not touch";
```

In lang file values you may use `§` codes directly (e.g. `§c` for red, `§r` for reset), but
prefer generating formatting via `EnumChatFormatting` in Java to avoid hard-coded codes.

---

## 3. Format Placeholders

**Use `%s` for every argument, and format numbers in Java before passing them in.**

| Placeholder | Use for |
|---|---|
| `%s` | Any value: text, and numbers you have already formatted in Java |
| `%1$s`, `%2$s` | Positional placeholders, so other languages can reorder the arguments |
| `%%` | A literal percent sign (e.g. `Progress: %s%%` shows `Progress: 50%`). Not a placeholder, uses no argument |

> **Why not `%d` or `%.2f`?** When Minecraft loads a lang file, it rewrites every numeric placeholder
> (`%d`, `%f`, `%.2f`, `%5d`, `%1$d`, etc.) into `%s` (or `%1$s`) using a regular expression (a text-matching
> pattern). By the time the text is formatted, `%d` and `%.2f` no longer exist. So precision, widths and
> padding are silently ignored: a value meant for `%.2f` is printed in full (e.g. `3.14159265` instead of `3.14`).
> This means the full [`java.util.Formatter`](https://docs.oracle.com/javase/8/docs/api/java/util/Formatter.html)
> syntax does not apply to lang files.
>
> Instead, format the number in Java first (e.g. with GTNHLib's `NumberFormatUtil.formatNumber(...)`)
> and pass the result to `%s`.

Examples in the lang file:

```properties
gt.capacity.tooltip=Capacity: %s L
gt.chat.welcome=Welcome, %s!
gt.transfer.tooltip=Transfer rate: %1$s / %2$s ticks
```

---

## 4. Lang File Key Naming

### 4.1 Prefix
All new keys must use the `gt.` prefix.

```
gt.<category>.<subcategory>.<identifier>
```

**Exceptions**
Some keys must follow a fixed format set by Minecraft, Forge or another mod we integrate with
(e.g. Thaumcraft), so they do not use the `gt.` prefix:

- **Item names**: `item.<unlocalizedName>.name`
- **Block names**: `tile.<unlocalizedName>.name`
- **Fluids**: `fluid.<fluidName>`
- **Entities**: `entity.<name>.name`
- **Enchantments**: `enchantment.<name>`
- **Item groups (creative tabs)**: `itemGroup.<registryName>.<tabName>`
- **Achievements**: `achievement.<name>` and `achievement.<name>.desc`
- **Thaumcraft research**: `tc.research_name.<KEY>` and `tc.research_text.<KEY>`
- **Thaumcraft aspects**: `tc.aspect.<name>`

If another mod expects keys in its own format, follow that mod's format.

`<unlocalizedName>` is the name passed to `setUnlocalizedName(...)` on the item or block.

```properties
item.gt.comb.name=Comb
tile.quantumGlass.name=Quantum Glass
itemGroup.GregTech.Main=Main
itemGroup.GregTech.Materials=Materials
achievement.tools=Tool Up
achievement.tools.desc=Craft a GregTech hard hammer.
```

Lang keys live in a single global namespace shared by every mod (and vanilla) that's loaded.

### 4.2 Case & Separators
- All lowercase, except the class scope segment from [4.5](#45-file-scoped-keys), which uses `camelCase`.
- Use `.` as separator between segments.
- Use `_` as separator within a segment word (snake_case within a segment).

```properties
# Good
gt.chat.error.machine_broken=Your machine %s has broken!
gt.gui.cover.fluid_filter.title=Fluid Filter

# Bad - wrong case, wrong separator
gt.Chat.MachineBroken=...
gt.chat.machine-broken=...
```

### 4.3 Suffix Conventions
Suffixes always come **last** in the key. `.tooltip` in particular must never appear in the
middle of a key. The only things allowed after it are a line number (`.tooltip.1`, `.tooltip.2`, ...)
and the `.s` marker for replaced keys (see [4.7](#47-changing-renaming-or-removing-keys)).

| Suffix | Meaning |
|---|---|
| `.name` | Display name of an item or block |
| `.tooltip` | Tooltip line(s). Nothing comes after it except a line number. |
| `.tooltip.N` | Numbered tooltip lines when there are multiple (N = 1, 2, 3…). The number is always the final segment. |
| `.title` | GUI window / panel title |
| `.structure_error` | Multiblock structure error / reason it isn't formed |
| `.shutdown_reason` | Reason a machine stopped or cannot run |
| `.recipe_result` | Result or status text of a recipe or processing step |

The following segments are **not** suffixes. They are followed by one more segment that names the
specific element (e.g. `gt.gui.cover.fluid_filter.button.whitelist`):

| Segment | Meaning |
|---|---|
| `.button.<name>` | Button label |
| `.label.<name>` | Static text label in a GUI |
| `.info.<name>` | Informational line in GUI or WAILA |

```properties
# Good - .tooltip is always at the end
gt.item.my_item.tooltip=Some tooltip text.
gt.item.my_item.tooltip.1=First extra line.
gt.item.my_item.tooltip.2=Second extra line.
gt.gui.cover.fluid_filter.title=Fluid Filter

# Bad - .tooltip buried in the middle
gt.item.my_item.tooltip.name=...
gt.item.tooltip.my_item.name=...
```

### 4.4 `\n` vs Numbered `.tooltip.N` Keys
Both approaches can produce multi-line tooltips. Choose based on whether the lines are always shown
together or can vary independently.

> **`\n` is not a real line break on its own.**
>
> In a lang file, `\n` is read as the two literal characters `\` and `n`, so it shows up as-is in a tooltip.
> Use `GTSplit` to translate, format and split the text into separate lines in one step:
>
> ```java
> GTSplit.splitLocalizedFormatted(tooltip, "gt.item.cable.tooltip", voltage, amperage, loss);
> ```
>
> For keys without placeholders, use `GTSplit.splitLocalized(key)`, which returns the lines as an array.

| Approach | When to use |
|---|---|
| `\n` inside one key | Lines are always shown as a fixed block and will never be shown separately |
| `.tooltip.N` separate keys | Lines may be shown conditionally, reordered, or translated differently per language |

```properties
# \n - fixed multi-line block, lines always appear together
gt.item.cable.tooltip=Max Voltage: %s\nMax Amperage: %s\nLoss/m/A: %s

# .tooltip.N - independent lines, easier to extend or conditionally include
gt.item.battery.lv.tooltip=Stores up to %d EU.
gt.item.battery.lv.tooltip.1=Right-click to check charge.
gt.item.battery.lv.tooltip.2=Discharge rate: %d EU/t.
```

### 4.5 File-Scoped Keys
When a lang key is **only used inside a single source file**, include the class name as a scope
segment immediately after the category. Strip the common prefixes (`MTE`, `GT`, `GT5U`) and
write the remainder in `camelCase`.

File-scoped keys still go under their **normal functional section** in the lang file (GUI keys
under `# GUI`, info data under `# Scanner & Info Data`, etc.). The class scope is only
part of the key name - it is not a separate section.

```
gt.<category>.<classScope>.<identifier>
```

| Class | Scope segment |
|---|---|
| `MTEBasicBatteryBuffer` | `basicBatteryBuffer` |
| `MTEMultiBlockBase` | `multiBlockBase` |
| `GTCoverFluidFilter` | `coverFluidFilter` |
| `CoverConveyor` | `coverConveyor` |

**Example** - keys in `MTEBasicBatteryBuffer.java`:

```properties
gt.infodata.basicBatteryBuffer.stored_items=Stored: %s / %s EU
gt.infodata.basicBatteryBuffer.average_input=Avg. Input: %s EU/t
```

If the same key is needed by **more than one file**, drop the class scope segment and use only
the category, making the key shared:

```properties
# shared across multiple machine files
gt.infodata.average_input=Avg. Input: %s EU/t
```

### 4.6 Choosing the Category: GUI vs Tooltip

**Where the text is shown decides its category, not what it describes.**

- If a string is rendered **inside a GUI**, it **must** use the `gui` category and go under the "GUI"
  section of the lang file. This applies even if it describes an error or status
  (e.g. `gt.gui.machine.structure_error`).
- The `tooltip` category is **only** for item/block hover tooltips and the multiblock tooltip builder.
  Do not use it for general GUI status text.

```properties
# Good - shown in the machine GUI, so it is a GUI key
gt.gui.machine.structure_error=Structure is incomplete

# Bad - shown in the machine GUI, but filed as a tooltip
gt.tooltip.machine.structure_error=Structure is incomplete
```

### 4.7 Changing, Renaming or Removing Keys

**Changing the text of an existing key is fine** (e.g. fixing a typo or updating a description after
a machine's behavior changes). Translators will see the change, but other languages keep showing the
old translation until someone re-translates it.

**Do not change the placeholders of an existing key.** This includes:
- the **number** of placeholders (`%s`, `%1$s`, etc.),
- the **order of the arguments** the code passes for them.

Translations that haven't been updated yet will still use the old placeholders, and many methods in our
mods throw an exception when formatting fails. If the placeholders or arguments need to change, add a new
key and remove the old one in the same PR, across all shipped lang files.

If you can't think of a better name for the new key, the convention is to reuse the old key's name and
append `.s`. `.s` always goes **last**, after every other segment, including `.tooltip` and line numbers:

```properties
# Before (old key, removed in the same PR)
gt.machine.ebf.heat=Heat capacity: %s K
# After (one more placeholder, so a new key is needed)
gt.machine.ebf.heat.s=Heat capacity: %s K (max %s K)

gt.item.cable.tooltip.s=...
gt.item.battery.lv.tooltip.1.s=...
```

---

## 5. Lang File Structure & Section Headers

Comments in `.lang` files start with `#`. Use the following heading depth to organize sections.
This structure uses Markdown heading levels and makes the file easier to navigate.

```
# (1 hash)      - Top-level / main group
## (2 hashes)   - Sub-group level 1
### (3 hashes)  - Sub-group level 2
#### (4 hashes) - Sub-group level 3
```

### 5.1 Canonical Section Order

New keys must be added under the section that matches their purpose. The full hierarchy is listed
below. Use this as the reference when deciding where a new key belongs and which heading depth
to create it under.

```
# Creative Tab

# Items
## Meta Items
### Batteries
### Battery Hulls
### Circuits
### Circuit Boards & Parts
### Electronic Components (SMD / XSMD)
### Wafers & Chips
### Electric Motors
### Electric Pistons
### Electric Pumps
### Robot Arms
### Conveyor Modules
### Sensors
### Emitters
### Field Generators
### Cover Items
### Solar Panels
### Electromagnets
### Wireless Energy Covers
### Quantum Items
### Black Hole Items
### Shapes (Mold / Extruder / Slicer)
### Steam Valves & Regulators
### Fluid Filters & Regulators
### Item Filters
### Fuel Cans
### Spray Cans
### Thermos
### Large Fluid Cells
## Tools
### Hand Tools
### Chainsaw
### Drill
### Wrench
### Vajra
## Armor
### Modular Armor
### Power Goggles
### Charger Packs
### Healing Bauble
### Mob Killing Baubles
### Mag-Lev Harness
### Wireless Headphones
## Food
### Drinks
### Snacks & Fast Food
### Bread & Sandwiches
### Baguettes & Large Sandwiches
### Pizzas
### Misc Food
## Misc Items
### Sensor Cards
### Neutron Reflector
### Coolant Cells
### Breeder Cells
### Depleted Cells
### Radioactive Cells
### Drones
### Volumetric Flask
### Circuit Components (Fake / Integrated)
### Quark Catalysts
### Optical CPU
### Timepiece
### Transdimensional Alignment Matrix
### Thermal Items
### Netherite Items
### Manafly
### Match & Lighter
### Manuals & Books

# Blocks
## Machines
### Basic Machines
### Multiblock Machines
### Hatches & Buses
### Transformers & Cables
### Pipes (in-world blocks)
### Frame Boxes
## Special Machines
### NAC (Nano-scale Assembly Complex)
### LHC & Beamcrafting
### Exo-Foundry
### Void Miner
### BEC Machines
### Spinmatron
### Test Factory
## Casings
## Misc Blocks
### Granites
### Concretes
### Reinforced Blocks
### Stone Variants
### Long Distance Pipe

# Elements / Materials
## Ore Prefixes & Components
## Fluids
### Standard Fluids
### Fission Fuels
### Condensate Fluids
## Dyes
## Potions
## BEC Material System

# GUI
## Machine GUI
## Cover GUI
### Redstone Receiver
### Arm
### Machine Controller
### Conveyor
### EU Meter
### Facade
### Fluid Filter
### Fluid Regulator
### Item Filter
### Item Meter
### Liquid Meter
### Player Detector
### Pump
### Redstone Wireless
### Shutter
### Wireless Activity
### Wireless Fluid Detector
### Wireless Item Detector
### Energy Detector
### Overflow Valve
## NEI GUI
## WAILA
## Space Projects GUI
## Armor Config GUI
## BEC GUI

# Tooltips
## Multiblock Tooltip Builder Keywords
## Machine Types
## Recipe Categories & Maps
## Structure Hints
## Tool Tooltips
## Generic / Shared Tooltips
### Generic Words
### Time Words

# Scanner & Info Data

# Chat
## Errors
## Warnings
## Info

# Entities

# Achievements

# Config
```

### 5.2 Example Structure

```properties
# Items
## Meta Items
### Batteries
gt.item.battery.lv.name=Small Lithium Battery
gt.item.battery.lv.tooltip=Stores %d EU

### Circuits
gt.item.circuit.basic.name=Basic Electronic Circuit
gt.item.circuit.basic.tooltip=The humble beginning.
gt.item.circuit.basic.tooltip.1=Required for most early-game recipes.

## Tools
### Wrench
gt.item.wrench.name=Wrench
gt.item.wrench.tooltip=Right-click machines to disassemble.
gt.item.wrench.tooltip.1=Hold Shift to pick up with inventory contents.

### Vajra
gt.item.vajra.name=Vajra
gt.item.vajra.tooltip=The legendary mining tool.

## Armor
### Power Goggles
gt.item.power_goggles.name=Power Goggles
gt.item.power_goggles.tooltip=Displays EU/t and machine status.

# Blocks
## Machines
### Basic Machines
gt.block.machine.electric_furnace.lv.name=Basic Electric Furnace
gt.block.machine.electric_furnace.lv.tooltip=Smelts items using electricity.
gt.block.machine.electric_furnace.lv.tooltip.1=Power: %d EU/t

### Multiblock Machines
gt.block.machine.ebf.name=Electric Blast Furnace
gt.block.machine.ebf.tooltip=Requires a heat-proof casing structure.

## Casings
gt.block.casing.heat_proof.name=Heat Proof Machine Casing
gt.block.casing.heat_proof.tooltip=Used in high-temperature multiblocks.

# Elements / Materials
## Ore Prefixes & Components
gt.oreprefix.material_ingot=%s Ingot
gt.oreprefix.material_plate=%s Plate

## Fluids
gt.fluid.molten_iron.name=Molten Iron

# GUI
## Machine GUI
gt.gui.machine.progress=Progress: %s%%
gt.gui.machine.energy_stored=Energy: %s / %s EU

### Structure errors
gt.gui.machine.structure_error=Missing: %s casing(s) in the required layer.

### Shutdown reasons
gt.gui.machine.shutdown_reason=Stopped: not enough %s EU/t.

### Recipe results
gt.gui.machine.recipe_result=Output: %s

## Cover GUI
### Fluid Filter
gt.gui.cover.fluid_filter.title=Fluid Filter
gt.gui.cover.fluid_filter.button.whitelist=Whitelist
gt.gui.cover.fluid_filter.button.blacklist=Blacklist
gt.gui.cover.fluid_filter.label.mode=Filter Mode

### Conveyor
gt.gui.cover.conveyor.title=Conveyor Module
gt.gui.cover.conveyor.button.import=Import
gt.gui.cover.conveyor.button.export=Export

# Tooltips
## Multiblock Tooltip Builder Keywords
gt.tooltip.multiblock.structure_ok=Structure: OK
gt.tooltip.multiblock.structure_bad=Structure: Incomplete
gt.tooltip.multiblock.structure_error=Missing %s in the structure.
gt.tooltip.multiblock.shutdown_reason=Last shutdown: %s
gt.tooltip.multiblock.recipe_result=Last output: %s

## Machine Types
gt.machine_type.electric_blast_furnace=Electric Blast Furnace, EBF

# Scanner & Info Data
gt.infodata.basicBatteryBuffer.stored_items=Stored: %s / %s EU
gt.infodata.basicBatteryBuffer.average_input=Avg. Input: %s EU/t

# Chat
## Errors
gt.chat.error.machine_broken=Your machine %s has broken down!
gt.chat.error.no_power=Not enough power to run %s.

## Info
gt.chat.info.recipe_complete=Recipe finished in %s ticks.
gt.chat.info.structure_formed=Multiblock structure successfully formed.

# Entities
gt.entity.lava_monster.name=Lava Monster

# Achievements
achievement.gettingstartedwithgt=Getting Started with GregTech
achievement.gettingstartedwithgt.desc=Craft a wooden pickaxe... wait, you already know how.
achievement.tools=Tool Up
achievement.tools.desc=Craft a GregTech hard hammer.
achievement.brrrr=Brrrr
achievement.brrrr.desc=Build a chainsaw. Watch your fingers.

# Config
gt.config.pollution.enabled=Pollution Enabled
```

---

## 6. Summary Table - Which Method When

| Situation | Method |
|---|---|
| Item / block display name (client) | `StatCollector.translateToLocal(key)` |
| Tooltip lines (client) | `StatCollector.translateToLocal(key)` / `translateToLocalFormatted` |
| NEI / WAILA display text | `StatCollector.translateToLocal(key)` |
| Chat message to player (server code) | `GTUtility.sendChatTrans(player, key, args...)` |
| Complex chat message (multi-component) | `GTUtility.sendChatComp(player, component)` |
| MUI2 GUI widget text / tooltip | `IKey.lang(key, args...)` |
| MUI2 standalone text widget | `IKey.lang(key).asWidget()` |
| Scanner / sensor info data (`getInfoData`) | `ChatComponentTranslation` lines with `ChatComponentNumber` / `ChatComponentFluid` values (see [1.6](#16-scanner--sensor-info-data---igregtechdeviceinformation)) |
| Info data as plain text (e.g. for OpenComputers) | `IGregTechDeviceInformation.toPlainText(lines)` |

---

## 7. Checklist for Adding a New Translatable String

1. [ ] Determine the correct method from the table above.
2. [ ] Choose the key using `gt.<category>.<subcategory>.<identifier>` convention.
3. [ ] Add the key to `en_US.lang` under the correct section header.
4. [ ] Use `%s` (or positional `%1$s`) placeholders where values are substituted, and format numbers in
   Java first (see [section 3](#3-format-placeholders)). Never concatenate raw strings.
5. [ ] Use `EnumChatFormatting` constants for color in Java. Hard-coded `§` codes are acceptable in the
   lang file itself, and also in Java when building multi-color sequences (e.g. rainbow strings) where
   constants would be impractical.
6. [ ] For chat messages, use `sendChatTrans` (or `sendChatComp` for messages built from multiple
   components); never pre-translate on the server.
