package gtnhqol.nohotbarneeded;

import gtnhqol.nohotbarneeded.api.ActivatableFromInventoryServerSide;
import gtnhqol.nohotbarneeded.api.NoHotbarNeededApi;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Server-side handler for {@link Packets.ActivateItem}. Validates player state and slot bounds strictly so a crafted
 * packet can never access armor, offhand, container, or out-of-bounds slots.
 */
public final class NoHotbarNeededServer {

    public static final int MIN_SLOT = 0;
    public static final int MAX_SLOT = 35;

    private static final Map<ServerPlayer, Long> LAST_ACTIVATION = new WeakHashMap<>();

    private NoHotbarNeededServer() {
    }

    /** Activates the item at {@code slotIdx} in {@code player}'s inventory. Must run on the server thread. */
    public static void activate(ServerPlayer player, int slotIdx) {
        if (player == null || !player.isAlive() || player.isSpectator()) return;
        if (slotIdx < MIN_SLOT || slotIdx > MAX_SLOT) return;

        int cooldown = NoHotbarNeededConfig.ACTIVATION_COOLDOWN_TICKS;
        if (cooldown > 0) {
            long now = player.level().getGameTime();
            Long last = LAST_ACTIVATION.get(player);
            if (last != null && now - last < cooldown) return;
            LAST_ACTIVATION.put(player, now);
        }

        Inventory inventory = player.getInventory();
        ItemStack stack = inventory.getItem(slotIdx);
        if (stack.isEmpty()) return;

        Item item = stack.getItem();

        // 1. Exact GTNH API: item implements ActivatableFromInventoryServerSide directly.
        if (item instanceof ActivatableFromInventoryServerSide activatable) {
            activatable.activateFromInventory(player, slotIdx);
            syncInventory(player);
            return;
        }

        // 2. Programmatic handler registered via NoHotbarNeededApi.
        ActivatableFromInventoryServerSide registered = NoHotbarNeededApi.get(item);
        if (registered != null) {
            registered.activateFromInventory(player, slotIdx);
            syncInventory(player);
            return;
        }

        // 3. Modern Minecraft generic right-click use (configurable; disabled in strict GTNH API-only mode).
        if (!NoHotbarNeededConfig.ALLOW_GENERIC_ITEM_USE) return;
        if (NoHotbarNeededConfig.isBlacklisted(item)) return;

        activateGeneric(player, inventory, slotIdx, stack);
    }

    private static void activateGeneric(ServerPlayer player, Inventory inventory, int slotIdx, ItemStack stack) {
        int selected = selectedSlot(inventory);
        if (selected < 0 || selected > 8) return;

        if (slotIdx == selected) {
            try {
                player.gameMode.useItem(player, player.level(), stack, InteractionHand.MAIN_HAND);
            } finally {
                if (player.isUsingItem()) player.stopUsingItem();
                syncInventory(player);
            }
            return;
        }

        ItemStack savedHand = inventory.getItem(selected);
        inventory.setItem(selected, stack);
        inventory.setItem(slotIdx, savedHand);
        try {
            player.gameMode.useItem(player, player.level(), inventory.getItem(selected), InteractionHand.MAIN_HAND);
        } finally {
            if (player.isUsingItem()) player.stopUsingItem();
            ItemStack afterHand = inventory.getItem(selected);
            ItemStack afterSlot = inventory.getItem(slotIdx);
            inventory.setItem(selected, afterSlot);
            inventory.setItem(slotIdx, afterHand);
            syncInventory(player);
        }
    }

    private static int selectedSlot(Inventory inventory) {
        //#if >=26.1.2
        return inventory.getSelectedSlot();
        //#else
        return inventory.selected;
        //#endif
    }

    private static void syncInventory(ServerPlayer player) {
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        if (player.containerMenu != player.inventoryMenu) {
            player.inventoryMenu.broadcastChanges();
        }
    }
}
