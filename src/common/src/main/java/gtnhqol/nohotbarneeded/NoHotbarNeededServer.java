package gtnhqol.nohotbarneeded;

import gtnhqol.nohotbarneeded.api.ActivatableFromInventoryServerSide;
import gtnhqol.nohotbarneeded.api.NoHotbarNeededApi;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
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

    /** Items left swapped while the menu the activated item opened is still on screen. */
    private record Swapped(AbstractContainerMenu menu, int selected, int slot, Item used, ItemStack other) {
    }

    private static final Map<UUID, Swapped> SWAPPED = new HashMap<>();

    private NoHotbarNeededServer() {
    }

    /** Activates the item at {@code slotIdx} in {@code player}'s inventory. Must run on the server thread. */
    public static void activate(ServerPlayer player, int slotIdx) {
        if (player == null || !player.isAlive() || player.isSpectator()) return;
        if (slotIdx < MIN_SLOT || slotIdx > MAX_SLOT) return;

        Swapped open = SWAPPED.get(player.getUUID());
        if (open != null) {
            if (player.containerMenu == open.menu()) return;
            restore(player);
        }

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

        useFromSlot(player, slotIdx,
                held -> player.gameMode.useItem(player, player.level(), held, InteractionHand.MAIN_HAND));
    }

    /**
     * Holds the stack at {@code slotIdx} in the selected hotbar slot while {@code use} runs. If {@code use} opened a
     * menu, the two stacks stay swapped until it closes, because such a menu works on the held item.
     */
    public static void useFromSlot(ServerPlayer player, int slotIdx, Consumer<ItemStack> use) {
        Inventory inventory = player.getInventory();
        int selected = selectedSlot(inventory);
        if (selected < 0 || selected > 8) return;

        if (slotIdx == selected) {
            try {
                use.accept(inventory.getItem(selected));
            } finally {
                if (player.isUsingItem()) player.stopUsingItem();
                syncInventory(player);
            }
            return;
        }

        ItemStack stack = inventory.getItem(slotIdx);
        Item item = stack.getItem();
        ItemStack savedHand = inventory.getItem(selected);
        AbstractContainerMenu before = player.containerMenu;
        inventory.setItem(selected, stack);
        inventory.setItem(slotIdx, savedHand);
        // the client has to see the item in hand before a menu for it arrives, or it cannot build the screen
        syncInventory(player);
        try {
            use.accept(stack);
        } finally {
            if (player.isUsingItem()) player.stopUsingItem();
            AbstractContainerMenu now = player.containerMenu;
            if (now != before && now != player.inventoryMenu) {
                SWAPPED.put(player.getUUID(), new Swapped(now, selected, slotIdx, item, savedHand));
            } else {
                swap(inventory, selected, slotIdx);
            }
            syncInventory(player);
        }
    }

    /**
     * Puts the stacks back once the item's menu has closed, and before the player's inventory is saved or dropped.
     * Leaves them alone when the player or the menu moved them meanwhile.
     */
    public static void restore(ServerPlayer player) {
        Swapped open = SWAPPED.remove(player.getUUID());
        if (open == null) return;
        Inventory inventory = player.getInventory();
        ItemStack held = inventory.getItem(open.selected());
        ItemStack other = inventory.getItem(open.slot());
        boolean otherSame = other == open.other() || (open.other().isEmpty() && other.isEmpty());
        if (otherSame && (held.isEmpty() || held.getItem() == open.used())) {
            swap(inventory, open.selected(), open.slot());
            syncInventory(player);
        }
    }

    private static void swap(Inventory inventory, int first, int second) {
        ItemStack a = inventory.getItem(first);
        ItemStack b = inventory.getItem(second);
        inventory.setItem(first, b);
        inventory.setItem(second, a);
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
