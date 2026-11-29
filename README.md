# Item Lock (Fabric, Minecraft 26.3)

Bedrock Edition's `item_lock` and `keep_on_death` for Java Edition, written in Kotlin.

Bedrock stores these in the `minecraft:item_lock` and `minecraft:keep_on_death` item NBT components. This mod adds
the same things as the `itemlock:item_lock` and `itemlock:keep_on_death` data components, with Bedrock's two lock
modes and its lock indicators.

```mcfunction
/give @p minecraft:stone[itemlock:item_lock="lock_in_inventory"]
/give @p minecraft:diamond_sword[itemlock:item_lock="lock_in_slot"]

# Bedrock's {"minecraft:keep_on_death":{}}
/give @p minecraft:diamond_pickaxe[itemlock:keep_on_death={}]

# Both together: a kit item that can't leave its slot and survives death
/give @p minecraft:compass[itemlock:item_lock="lock_in_slot",itemlock:keep_on_death={}]

# Bedrock's /replaceitem ... slot.hotbar 0 ... equivalent
/item replace entity @p hotbar.0 with minecraft:compass[itemlock:item_lock="lock_in_slot"]

# Remove the lock again (or simply /clear the item); "!itemlock:keep_on_death" works the same way
/item modify entity @p weapon.mainhand {"function":"minecraft:set_components","components":{"!itemlock:item_lock":{}}}

# Bedrock's "/gamerule showtags false": hide the triangles, the dark slot and the tooltip lines
/gamerule itemlock:show_tags false
```

## Behaviour

| Action                                                          | `lock_in_slot` | `lock_in_inventory` |
|-----------------------------------------------------------------|:--------------:|:-------------------:|
| Use it where it is (place, eat, throw, attack, mine, wear)      | yes            | yes                 |
| Move it inside the player's inventory (hotbar, main, armor, offhand, cursor) | no | yes      |
| Put it in a chest, furnace, ender chest, horse, ... (any non-player slot)    | no | no       |
| Drop it (Q, Ctrl+Q, Q in a menu, clicking outside the menu)     | no             | no                  |
| Craft with it (crafting grids, recipe book, crafter)            | no             | no                  |
| Rename / smith / enchant / grind / trade it (anvil and other workstation slots, villager auto-fill) | no | no |
| Put it in a bundle (both click directions)                      | no             | no                  |
| Swap it with the offhand (F) or by right-click equipping        | no             | yes                 |
| Hand it to a block: flower pot, campfire, lectern, chiseled bookshelf, decorated pot, shelf, jukebox, composter, cake | no | no |
| Hand it to an entity: item frame, armor stand, allay, piglin, saddle/armor/harness/chest on mobs, sulfur cube | no | no |
| Pick block replacing or displacing it                           | no             | no                  |
| Destroy it in the creative inventory (trash slot, palette, saved hotbars) | no   | no                  |
| Kept on death                                                   | only with `keep_on_death` | only with `keep_on_death` |
| Removed by `/clear`, `/item`                                    | yes            | yes                 |

This follows Bedrock's documented behaviour ("can't be dropped, removed from the player's inventory, crafted with,
placed in a bundle, or renamed in an anvil"; `lock_in_slot` additionally "can't be moved from its slot") and the
fixes Mojang has shipped for it (item frames MCPE-138479, decorated pots MCPE-184636, shelves MCPE-230341, pick block
MCPE-152556), plus the still-open reports (flower pots, campfires, lecterns, chiseled bookshelves). Like Bedrock,
the lock also applies in creative mode, and a lock on its own does not survive death: locked items drop unless the
item also has `keep_on_death` or `keepInventory` is on.

The block list is the data-driven tag `#itemlock:rejects_locked_items`, so data packs can add modded blocks.

When an item turns into a different item by being used (water bucket → bucket, stew → bowl, potion → bottle),
the result is a new item and is not locked. Signing a locked book and quill keeps the lock.

## Keep on death

`itemlock:keep_on_death={}` works like Bedrock's `minecraft:keep_on_death`:

* When the player dies, the item is not dropped. After respawning it is back in the **same slot** (hotbar, main
  inventory, armor or offhand), whether `keepInventory` is on or off. Everything else drops as usual.
* It wins over **Curse of Vanishing**: a kept item with the curse is not destroyed.
* As on Bedrock, only the inventory itself counts. A kept item that is on the cursor or in the crafting grid at the
  moment of death still drops.
* Mobs don't keep anything (they don't respawn), so the component only matters for players.
* It works on its own or together with `itemlock:item_lock`. It doesn't change how the item can be moved or dropped
  while the player is alive.
* Tooltip: "This item is not lost on death" (Bedrock's `item.itemLock.keepOnDeath`), below the lock lines.

## Lock indicators (copied from Bedrock)

* **Triangle** in the upper-left corner of the item: **red** for `lock_in_slot`, **yellow** for
  `lock_in_inventory`. Shown in every menu, on the hotbar and on the stack held by the cursor. Resource packs can
  replace `assets/itemlock/textures/gui/sprites/item_lock_red.png` / `item_lock_yellow.png` (Bedrock:
  `textures/ui/item_lock_red.png` / `item_lock_yellow.png`).
* **Darker slot** behind locked items in menus (Bedrock's `cell_image_lock`, #595959 instead of #8B8B8B).
* **Tooltip** lines at the bottom of the item tooltip:
  `☆ Can't Drop Items can't be:` / `- dropped` / `- removed` / `- crafted with`, or
  `★ Can't Move Items can't be:` / `- moved` / `- dropped` / `- removed` / `- crafted with`,
  followed by `This item is not lost on death` for `keep_on_death`.
  They respect the vanilla `tooltip_display` component (`hidden_components:["itemlock:item_lock"]`, or
  `"itemlock:keep_on_death"`).
* **Warning popup** at the top of a menu when a forbidden move is attempted
  (`★ Can't Move Items can't be: moved, dropped, removed, crafted with`), fading out over 2 seconds like Bedrock's
  `item_lock_notification`.

All texts use Bedrock's translation keys (`item.itemLock.*`); English and German are included.
`itemlock:show_tags false` hides the triangle, the dark slot and all tooltip lines (lock and keep on death); both
components keep working.

## Requirements

* Minecraft Java Edition **26.3**
* Fabric Loader 0.20.1+
* Fabric API 0.167.0+26.3
* Fabric Language Kotlin 1.14.2+kotlin.2.4.21
* Java 25

Install the mod on **both the server and the clients**: the data component is synced to clients, and the
indicators are drawn client-side. Singleplayer only needs the client.

## Building

```sh
./gradlew build        # jar in build/libs/itemlock-1.1.0+26.3.jar
./gradlew runClient    # development client
```

Gradle 9.8.2 (wrapper included), Fabric Loom 1.19 (`net.fabricmc.fabric-loom`, the non-remapping plugin for the
unobfuscated 26.x game), Kotlin 2.4.21, JDK 25.

## Code layout

* `src/main/kotlin/dev/itemlock/ItemLockRules.kt`: every lock decision (container clicks, cursor stacks,
  pick block, creative packets, blocks, armor). Mixins only call into it.
* `src/main/kotlin/dev/itemlock/KeepOnDeath.kt`: keep on death (death drop, Curse of Vanishing, respawn, tooltip).
* `src/main/kotlin/dev/itemlock/mixin`: server/common mixins (menus, slots, inventory, packets, bundles,
  equippables, villagers, blocks, entities, death and respawn).
* `src/client/kotlin/dev/itemlock/client`: indicators, warning popup, creative-inventory guard and client mixins.

Container clicks are additionally verified after they run: if a modded menu still manages to move a locked item
out of the inventory, the click is rolled back.

The mixins are written in Kotlin as well. They follow a few rules so the compiler never generates helper classes
inside the mixin packages: abstract classes, private handlers, no lambdas, no `when` over enums, no companion objects.
