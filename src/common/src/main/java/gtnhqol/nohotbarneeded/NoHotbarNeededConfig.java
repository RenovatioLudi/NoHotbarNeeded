package gtnhqol.nohotbarneeded;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Properties;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/** Settings stored in {@code config/nohotbarneeded.properties}. */
public final class NoHotbarNeededConfig {

    /**
     * When true, pressing the key over any usable item runs a server-side right-click use even when the item does not
     * implement {@code ActivatableFromInventoryServerSide}. Set false for strict GTNH API-only mode.
     */
    public static boolean ALLOW_GENERIC_ITEM_USE = true;

    /** Minimum server ticks between activations per player (0 matches GTNH; vanilla item cooldowns still apply). */
    public static int ACTIVATION_COOLDOWN_TICKS = 0;

    private static final String CLIENT_OPENED_DEFAULT = "ftbquests:book,ae2:guide,guideme:guide";

    /** Registry IDs (e.g. {@code minecraft:ender_pearl}) blocked from generic activation. */
    public static Set<String> BLACKLISTED_ITEMS = Collections.emptySet();

    /**
     * Items whose right-click only opens a screen on the client (quest and guide books). The server can't open those, so
     * the client runs their use itself.
     */
    public static Set<String> CLIENT_OPENED_ITEMS = parseSet(CLIENT_OPENED_DEFAULT);

    private NoHotbarNeededConfig() {
    }

    public static void load(Path configDir) {
        Path file = configDir.resolve(NoHotbarNeeded.MODID + ".properties");
        Properties p = new Properties();
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file)) {
                p.load(r);
            } catch (IOException e) {
                NoHotbarNeeded.LOGGER.warn("Could not read {}", file, e);
            }
        }
        ALLOW_GENERIC_ITEM_USE = getBool(p, "AllowGenericItemUse", true);
        ACTIVATION_COOLDOWN_TICKS = Math.max(0, getInt(p, "ActivationCooldownTicks", 0));
        BLACKLISTED_ITEMS = parseSet(p.getProperty("BlacklistedItems", ""));
        CLIENT_OPENED_ITEMS = parseSet(p.getProperty("ClientOpenedItems", CLIENT_OPENED_DEFAULT));
        save(file);
    }

    public static boolean isBlacklisted(Item item) {
        if (item == null || BLACKLISTED_ITEMS.isEmpty()) return false;
        return BLACKLISTED_ITEMS.contains(BuiltInRegistries.ITEM.getKey(item).toString());
    }

    public static boolean isClientOpened(Item item) {
        return CLIENT_OPENED_ITEMS.contains(BuiltInRegistries.ITEM.getKey(item).toString());
    }

    private static Set<String> parseSet(String raw) {
        if (raw == null || raw.isBlank()) return Collections.emptySet();
        Set<String> set = new LinkedHashSet<>();
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) set.add(trimmed);
        }
        return Collections.unmodifiableSet(set);
    }

    private static int getInt(Properties p, String key, int def) {
        try {
            return Integer.parseInt(p.getProperty(key, Integer.toString(def)).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static boolean getBool(Properties p, String key, boolean def) {
        String v = p.getProperty(key);
        return v == null ? def : Boolean.parseBoolean(v.trim());
    }

    private static void save(Path file) {
        String text = "# NoHotbarNeeded settings\n"
                + "# Allow activating any usable item via server-side right-click use (false = GTNH API-only mode)\n"
                + "AllowGenericItemUse=" + ALLOW_GENERIC_ITEM_USE + "\n"
                + "# Minimum server ticks between activations per player (0 = no extra cooldown)\n"
                + "ActivationCooldownTicks=" + ACTIVATION_COOLDOWN_TICKS + "\n"
                + "# Comma-separated item IDs blocked from generic activation (e.g. minecraft:ender_pearl)\n"
                + "BlacklistedItems=" + String.join(",", BLACKLISTED_ITEMS) + "\n"
                + "# Comma-separated item IDs that open a screen on the client only, such as quest and guide books\n"
                + "ClientOpenedItems=" + String.join(",", CLIENT_OPENED_ITEMS) + "\n";
        try {
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file)) {
                w.write(text);
            }
        } catch (IOException e) {
            NoHotbarNeeded.LOGGER.warn("Could not write {}", file, e);
        }
    }
}
