package gtnhqol.nohotbarneeded.api;

import net.minecraft.server.level.ServerPlayer;

/**
 * Any {@link net.minecraft.world.item.Item} can implement this interface to be activated directly from the player's
 * inventory by hovering it and pressing the NoHotbarNeeded keybind.
 *
 * <p>Port of {@code net.xonich.mc.nohotbarneeded.api.ActivatableFromInventoryServerSide} from GTNH NoHotbarNeeded.
 */
@FunctionalInterface
public interface ActivatableFromInventoryServerSide {

    /**
     * Trigger item usage on the server for the stack at {@code slotIdx} in {@code player.getInventory()}.
     *
     * @param player  the player activating the item
     * @param slotIdx player inventory index in {@code 0..35} (hotbar {@code 0..8}, main inventory {@code 9..35})
     */
    void activateFromInventory(ServerPlayer player, int slotIdx);
}
