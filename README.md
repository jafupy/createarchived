# Create: Archived

A [Create](https://github.com/Creators-of-Create/Create) addon for Minecraft 1.21.1 that adds a bulk item archive network — a shared, player-accessible inventory backed by rotational power.

## What it does

Archive networks let you store large quantities of items centrally and access them from anywhere using a handheld **Accessor**. Items flow in through **Uplinks**, the network is owned and powered by a **Network Controller**, and you interact with the contents through the Accessor's search UI or by binding hotbar slots to specific items for automatic replenishment.

## Blocks & Items

| Name | Role |
|---|---|
| **Network Controller** | Owns the archive network. Requires rotational input from below. |
| **Network Uplink** | Accepts items from adjacent inventories into the network. Output-only — items can't be pulled back out mechanically. |
| **Archive Reader** | Read-only stock display. Links to a network via right-click tuning. |
| **Archive Gauge** | Redstone output when a watched item type reaches a set threshold. Supports multiple panels on one block. |
| **Stockpile** | Passive bulk storage block that backs the archive network. |
| **Item Sink** | Converts items deposited into it into XP nuggets. |
| **Accessor** | Handheld item. Opens a searchable grid of everything in your archive network. Supports `@mod` and `#tag` search prefixes. Hotbar slots can be bound to items for live replenishment. |

## Accessor hotbar binding

Hold the **toolbelt key** (default: `V`) to open a radial menu. From there you can pick an item from your archive to bind to a hotbar slot — the mod will automatically keep that slot stocked up to a target count, pulling from and depositing back into the network as your inventory changes.

Pins (up to 8 favourites) can be set from the archive grid with `Alt+Click` and accessed from the radial menu.

## Building

Requires JDK 21.

```bash
./gradlew build
```

Output JAR is in `build/libs/`.

## Dependencies

- Minecraft 1.21.1
- NeoForge 21.1.224+
- Create 6.0.9

## License

AGPL-3.0 — see [LICENSE](LICENSE).  
Template files from [NeoForged/MDK](https://github.com/NeoForged/MDK) are MIT — see [TEMPLATE_LICENSE.txt](TEMPLATE_LICENSE.txt).
