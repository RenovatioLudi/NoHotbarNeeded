# Changelog

## 0.1.1
- The jars now include the license file.

## 0.1.0
- Items that open a menu from the hand, such as AE2 portable cells, now open from the inventory.
- Quest and guide books (FTB Quests, AE2, GuideME) open from the inventory too.
- Ported GTNH NoHotbarNeeded (`0.1.0`) to Minecraft 1.20.1 (Forge, Fabric) and 1.21.1, 26.1.2, 26.2, 26.3, and 26.4 (NeoForge, Fabric).
- Added the `Activate item in inventory` GUI-only keybind (default `G` in `Miscellaneous`), matching GTNH.
- Added the `ActivatableFromInventoryServerSide` interface and `NoHotbarNeededApi` programmatic handler registry.
- Added optional client/server networking (`nohotbarneeded:activate_item`) with strict `0..35` server-side validation.
- Added configurable generic server-side item activation (`AllowGenericItemUse`, `ActivationCooldownTicks`, `BlacklistedItems` in `config/nohotbarneeded.properties`).
