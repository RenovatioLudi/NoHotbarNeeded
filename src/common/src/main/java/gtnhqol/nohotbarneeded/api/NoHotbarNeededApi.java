package gtnhqol.nohotbarneeded.api;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.item.Item;

/**
 * Programmatic registry for custom server-side inventory activation handlers, for mods that want to support items
 * without implementing {@link ActivatableFromInventoryServerSide} on the {@link Item} class itself.
 */
public final class NoHotbarNeededApi {

    private static final Map<Item, ActivatableFromInventoryServerSide> HANDLERS = new ConcurrentHashMap<>();

    private NoHotbarNeededApi() {
    }

    /** Registers a custom activation handler for {@code item}. */
    public static void register(Item item, ActivatableFromInventoryServerSide handler) {
        HANDLERS.put(Objects.requireNonNull(item, "item"), Objects.requireNonNull(handler, "handler"));
    }

    /** Removes a previously registered handler for {@code item}. */
    public static void unregister(Item item) {
        if (item != null) HANDLERS.remove(item);
    }

    /** Returns the registered handler for {@code item}, or {@code null} if none was registered. */
    public static ActivatableFromInventoryServerSide get(Item item) {
        return item == null ? null : HANDLERS.get(item);
    }
}
