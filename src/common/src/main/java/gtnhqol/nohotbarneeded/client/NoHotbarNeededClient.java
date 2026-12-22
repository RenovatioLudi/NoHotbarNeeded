package gtnhqol.nohotbarneeded.client;

import gtnhqol.nohotbarneeded.NoHotbarNeeded;
import gtnhqol.nohotbarneeded.NoHotbarNeededConfig;
import gtnhqol.nohotbarneeded.NoHotbarNeededServer;
import gtnhqol.nohotbarneeded.Packets;
import gtnhqol.nohotbarneeded.api.ActivatableFromInventoryServerSide;
import gtnhqol.nohotbarneeded.api.NoHotbarNeededApi;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
//#if >=26.1.2
import net.minecraft.client.input.KeyEvent;
//#endif
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Client-side input handler for NoHotbarNeeded. Matches GTNH's {@code KeyboardEventHandler}: when the keybind is
 * pressed while hovering a player inventory slot ({@code 0..35}) in any container screen, sends an
 * {@link Packets.ActivateItem} packet to the server and consumes the key press.
 */
public final class NoHotbarNeededClient {

    /** Keybind: default G in Miscellaneous, GUI-only. Created and registered by each loader module. */
    public static KeyMapping activateKey;

    /** Returns the hovered {@link Slot} of an open container screen; filled in by each loader module. */
    public static Function<AbstractContainerScreen<?>, Slot> hoveredSlot = screen -> null;

    private NoHotbarNeededClient() {
    }

    /**
     * Handles a key press inside a container screen. Returns {@code true} when NoHotbarNeeded handled the press so the
     * loader cancels further propagation.
     */
    //#if >=26.1.2
    public static boolean onKey(Screen screen, KeyEvent event) {
    //#else
    public static boolean onKey(Screen screen, int keyCode, int scanCode) {
    //#endif
        if (!(screen instanceof AbstractContainerScreen<?> container)) return false;
        if (activateKey == null || activateKey.isUnbound()) return false;
        //#if >=26.1.2
        if (!activateKey.matches(event)) return false;
        //#else
        if (!activateKey.matches(keyCode, scanCode)) return false;
        //#endif
        if (isTyping(screen)) return false;
        if (!NoHotbarNeeded.serverHasChannel.getAsBoolean()) return false;

        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator()) return false;

        Slot slot = hoveredSlot.apply(container);
        if (slot == null) return false;

        int slotIdx = slot.getContainerSlot();
        if (slotIdx < NoHotbarNeededServer.MIN_SLOT || slotIdx > NoHotbarNeededServer.MAX_SLOT) return false;
        if (slot.container != player.getInventory()) return false;

        ItemStack stack = slot.getItem();
        if (!isActivatable(stack)) return false;

        if (opensOnClient(stack.getItem())) {
            openOnClient(player, screen, slotIdx);
            return true;
        }
        NoHotbarNeeded.sendToServer(new Packets.ActivateItem(slotIdx));
        return true;
    }

    private static boolean opensOnClient(Item item) {
        return !(item instanceof ActivatableFromInventoryServerSide) && NoHotbarNeededApi.get(item) == null
                && NoHotbarNeededConfig.isClientOpened(item);
    }

    /** Runs a screen-only item's use on the client, with the item in hand for the length of the call. */
    private static void openOnClient(LocalPlayer player, Screen screen, int slotIdx) {
        // a chest or machine stays open on the server unless it is closed first
        if (!(screen instanceof InventoryScreen)) player.closeContainer();
        Inventory inventory = player.getInventory();
        //#if >=26.1.2
        int selected = inventory.getSelectedSlot();
        //#else
        int selected = inventory.selected;
        //#endif
        ItemStack stack = inventory.getItem(slotIdx);
        ItemStack held = inventory.getItem(selected);
        inventory.setItem(selected, stack);
        inventory.setItem(slotIdx, held);
        try {
            stack.use(player.level(), player, InteractionHand.MAIN_HAND);
        } finally {
            // nothing was sent: the server never saw the swap
            inventory.setItem(selected, held);
            inventory.setItem(slotIdx, stack);
        }
    }

    /** True when the stack is eligible for inventory activation under current API registrations and config. */
    public static boolean isActivatable(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        Item item = stack.getItem();
        if (item instanceof ActivatableFromInventoryServerSide) return true;
        if (NoHotbarNeededApi.get(item) != null) return true;
        return NoHotbarNeededConfig.ALLOW_GENERIC_ITEM_USE && !NoHotbarNeededConfig.isBlacklisted(item);
    }

    private static boolean isTyping(Screen screen) {
        if (screen.getFocused() instanceof EditBox box && box.canConsumeInput()) return true;
        for (GuiEventListener child : screen.children()) {
            if (child instanceof EditBox box && box.canConsumeInput()) return true;
        }
        for (Object book : fieldValues(screen, RecipeBookComponent.class)) {
            // the recipe book's search box is private to the book; a closed book can keep a focused one
            if (!((RecipeBookComponent) book).isVisible()) continue;
            for (Object box : fieldValues(book, EditBox.class)) {
                if (((EditBox) box).canConsumeInput()) return true;
            }
        }
        return false;
    }

    /** Values of the fields of {@code owner} declared with {@code type}; looked up by type, so no mapped names. */
    private static List<Object> fieldValues(Object owner, Class<?> type) {
        List<Object> values = new ArrayList<>();
        for (Class<?> c = owner.getClass(); c != Object.class; c = c.getSuperclass()) {
            for (Field field : c.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || !type.isAssignableFrom(field.getType())) continue;
                try {
                    field.setAccessible(true);
                    Object value = field.get(owner);
                    if (value != null) values.add(value);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    // a field that cannot be read is not treated as a search box
                }
            }
        }
        return values;
    }
}
