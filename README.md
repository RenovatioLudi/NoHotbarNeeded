# NoHotbarNeeded

A quality of life mod ported from [GTNewHorizons/NoHotbarNeeded](https://github.com/GTNewHorizons/NoHotbarNeeded) (tag `0.1.0`, commit `57ff1d5`) for Minecraft 1.20.1 (Forge, Fabric) and 1.21.1, 26.1.2, 26.2, 26.3, and 26.4 (NeoForge, Fabric). Not affiliated with the GTNH team.

## Usage
Hover an item in your player inventory (slots `0..35`, hotbar or main inventory) inside any container screen and press **G** (`Controls > Miscellaneous > Activate item in inventory`) to activate or use it directly on the server without moving it to the hotbar.

- Runs on both client and server; the network channel is optional on both sides so clients and servers without the mod can still connect.
- Works standalone, with NEI Rewrite, or with JEI.
- Excludes non-player container slots (chests, furnaces, creative catalog), armor slots, and offhand slots.
- Does not fire while typing in text fields (`EditBox`) or NEI/JEI search bars.

## For Mod Authors
Implement `gtnhqol.nohotbarneeded.api.ActivatableFromInventoryServerSide` on your `Item`, or register a handler via `NoHotbarNeededApi.register(item, handler)`:

```java
void activateFromInventory(ServerPlayer player, int slotIdx);
```

## Configuration (`config/nohotbarneeded.properties`)
- `AllowGenericItemUse=true`: allows pressing the key on any usable vanilla or modded item via safe server-side right-click use (swaps the item with the selected hotbar slot, then swaps it back; if the item opens a menu, it stays in your hand until you close the menu). Set `false` for strict GTNH `ActivatableFromInventoryServerSide`-only mode.
- `ActivationCooldownTicks=0`: optional per-player server tick cooldown (`0` matches GTNH; vanilla item cooldowns always apply).
- `BlacklistedItems=`: comma-separated item IDs blocked from generic activation.
- `ClientOpenedItems=ftbquests:book,ae2:guide,guideme:guide`: items that open a screen on your own game only, such as quest and guide books.

## Differences from GTNH `0.1.0`
- Does not require NEI to be installed.
- Adds server-side `0..35` slot bounds and spectator/alive validation (GTNH trusted the client slot index).
- Adds generic right-click item activation (`AllowGenericItemUse=true`) and `NoHotbarNeededApi.register(...)` so vanilla and modern modded items work out of the box, plus `AllowGenericItemUse=false` for strict GTNH API-only behavior.
- Fixes GTNH's Creative hotbar slot index TODO via `Slot.getContainerSlot()`.
- Continuous-use items (food, potions, bows) cancel `startUsingItem` rather than allowing instant consumption.

## Building
`tools/build.sh all` builds every version and places dev jars in `dist/dev/`.

License: MIT.
