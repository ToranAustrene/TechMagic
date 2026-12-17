# TechMagic

A Minecraft Java Edition mod for **1.21.1** on **NeoForge** (21.1.268+). It adds medical tech to the game: nanites that speed up healing, cybernetic implants that replace body parts, and the FE-powered machines that run them.

> Early development. Many textures are placeholders, marked with a magenta-and-black checker border.

## Nanites

Nanites are a resource stored in your body. The Medical Scanner shows how many you have.

- **Faster healing.** Whenever vanilla natural regeneration (from a full hunger bar) heals you, nanites heal you the same amount again, so you regenerate twice as fast. Each half-heart of bonus healing costs 5 nanites. When you run out, healing goes back to normal speed.
- **Nanite Generator.** Makes nanites from copper ingots and redstone, using FE. Put a Nanite Injector in its injector slot and switch it on. Each copper + redstone pair makes 10 nanites, delivered into the injector one per second at 100 FE each.
- **Nanite Injector.** Holds up to 50 nanites. Use it to inject everything it holds into yourself.
- **Nanite Shrines.** The Nanite Generator can't be crafted; you find it in Nanite Shrines. By default about half of all villages have a shrine. The config can make shrines spawn on their own across the world instead (find them with `/locate structure techmagic:nanite_shrine`).

## Cybernetic implants

Implants replace a body part and give a permanent bonus. You have eight slots: left and right eye, left and right arm, left and right leg, heart and stomach. Each slot holds one implant, and two of the same implant in a pair of slots (two Hydraulic Arms, say) stack.

| Implant | Replaces | Effect (default) |
|---|---|---|
| Night Vision Eye | Eye | Permanent night vision, with no particles or HUD icon |
| Hydraulic Arm | Arm | +2 attack damage |
| Excavator Arm | Arm | +25% mining speed |
| Tempered Arm | Arm | Tools harvest as if one tier higher (a stone pickaxe can mine diamond ore) |
| Servo Leg | Leg | +10% movement speed |
| Spring Leg | Leg | Higher jumps, and +1 block of safe fall distance so they don't hurt |
| Synthetic Heart | Heart | +5 hearts of max health |
| Bio-Reactor Stomach | Stomach | Food gives 50% more nutrition and saturation |

Implants are **rare chest loot**: about an 8% chance per chest in dungeons, mineshafts, desert and jungle temples, strongholds, ancient cities, woodland mansions, pillager outposts, shipwreck and buried treasure, Nether fortresses, bastions and End cities. You keep them through death and between sessions.

### The Surgery Bed

Implants are installed and removed in a Surgery Bed, a multiblock built around any bed:

```
  # H #     H = bed head, F = bed foot
  # F #     # = Surgical Frame
```

1. Craft four **Surgical Frames** and place two along each long side of a bed.
2. Right-click one of them with a **Medical Scanner** to build the Surgery Bed. The frames light up once it's built.
3. Power it: any frame accepts FE, and all four share a 200,000 FE store.
4. Right-click a frame to open the operation menu:
   - **Installed** (left) shows your current implants. Click one to mark it for removal, and click again to keep it.
   - **Staged** (right) is where you put the implants you want installed. Each slot only takes the matching body part. An implant staged in an occupied slot swaps out the old one.
   - The bar at the bottom shows stored FE. A white tick marks what the operation will cost.
5. Right-click the bed to lie down. After 3 seconds the operation runs and you're stood back up. Removed and swapped-out implants go to your inventory.

Each implant installed, swapped or removed costs 20,000 FE. Surgery works at any time of day and never skips the night. To sleep in the bed normally, sneak while right-clicking it. Breaking a frame or the bed takes the Surgery Bed apart and drops anything staged.

The Medical Scanner on its own shows your nanites and installed implants, but can't change them.

## Machines

Simple FE machines to get started:

- **Combustion Generator** (blue, lightning bolt): burns any furnace fuel for 40 FE/t and stores up to 100,000 FE. It pushes power into every adjacent block that accepts FE, split evenly between them.
- **Electric Furnace** (orange, flame): smelts at twice the speed of a vanilla furnace using 40 FE/t, and stores 20,000 FE. It only accepts items that can be smelted. Power it by placing it next to a generator.
- **Creative Power** (creative only): an endless FE source for testing.

All TechMagic machines work with FE from other mods' generators and cables.

## Crafting

Use the recipe book (or a recipe viewer such as JEI) for exact layouts. Tuff is the main building material for machines.

| Item | Ingredients |
|---|---|
| Medical Scanner | Iron ingots, glass pane, redstone, copper ingot |
| Nanite Injector | Iron ingots, redstone, copper ingot |
| Combustion Generator | Tuff, furnace, copper ingots, redstone |
| Electric Furnace | Tuff, furnace, iron ingots, redstone |
| Surgical Frame | Tuff, iron ingots, glass pane, redstone |

## Configuration

Settings are in `config/techmagic-common.toml`, and you can also change them from the in-game Mods → TechMagic → Config screen.

- **`[shrine]`**: where Nanite Shrines spawn (`VILLAGE` or `FREE`) and how common they are. Changes only affect newly generated chunks.
- **`[implants]`**: the chest loot chance, the strength of each implant's effect, and the Surgery Bed's FE cost per implant. Strength changes apply to online players straight away.

## Building from source

Requires JDK 21.

```sh
./gradlew build              # builds the mod jar into build/libs/
./gradlew runClient          # starts a dev client with the mod loaded
./gradlew runGameTestServer  # runs the automated game tests
```

The project started in MCreator (`techmagic.mcreator`, `elements/`), but the code in `src/` is now edited directly.

## License

All Rights Reserved.
