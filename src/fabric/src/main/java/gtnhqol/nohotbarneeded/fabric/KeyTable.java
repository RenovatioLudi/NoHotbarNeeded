package gtnhqol.nohotbarneeded.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.nohotbarneeded.NoHotbarNeeded;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
//#if >=26.1.2
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
//#else
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
//#endif
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Keeps GUI-only key mappings out of vanilla's static key lookup table on Fabric so binding G for inventory activation
 * never steals an in-game keybind.
 */
public final class KeyTable {

    private static final List<KeyMapping> GUI_ONLY = new ArrayList<>();
    private static Map<Object, Object> table;
    private static boolean searched;

    private KeyTable() {
    }

    static void register(KeyMapping mapping) {
        GUI_ONLY.add(mapping);
    }

    @SuppressWarnings("unchecked")
    private static Map<Object, Object> table() {
        if (!searched) {
            searched = true;
            for (Field field : KeyMapping.class.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers()) || !Map.class.isAssignableFrom(field.getType())) continue;
                if (!(field.getGenericType() instanceof ParameterizedType p)) continue;
                Type[] args = p.getActualTypeArguments();
                if (args.length == 2 && args[0] == InputConstants.Key.class) {
                    try {
                        field.setAccessible(true);
                        table = (Map<Object, Object>) field.get(null);
                    } catch (ReflectiveOperationException | RuntimeException e) {
                        table = null;
                    }
                    break;
                }
            }
            if (table == null) {
                NoHotbarNeeded.LOGGER.info("NoHotbarNeeded: key table not found, GUI-only hotkey may share keys with the game");
            }
        }
        return table;
    }

    private static InputConstants.Key boundKey(KeyMapping mapping) {
        //#if >=26.1.2
        return KeyMappingHelper.getBoundKeyOf(mapping);
        //#else
        return KeyBindingHelper.getBoundKeyOf(mapping);
        //#endif
    }

    public static void fix() {
        try {
            Map<Object, Object> map = table();
            var options = Minecraft.getInstance().options;
            if (map == null || options == null || GUI_ONLY.isEmpty()) return;

            for (KeyMapping gui : GUI_ONLY) {
                InputConstants.Key key = boundKey(gui);
                Object current = map.get(key);
                if (current instanceof KeyMapping single) {
                    if (!GUI_ONLY.contains(single)) continue;
                    map.remove(key);
                    for (KeyMapping other : options.keyMappings) {
                        if (!GUI_ONLY.contains(other) && boundKey(other).equals(key)) {
                            map.put(key, other);
                            break;
                        }
                    }
                } else if (current instanceof List<?> list) {
                    List<Object> kept = new ArrayList<>();
                    for (Object o : list) if (!(o instanceof KeyMapping m && GUI_ONLY.contains(m))) kept.add(o);
                    if (kept.size() == list.size()) continue;
                    if (kept.isEmpty()) map.remove(key);
                    else map.put(key, kept);
                }
            }
        } catch (RuntimeException | LinkageError e) {
            NoHotbarNeeded.LOGGER.warn("NoHotbarNeeded: could not fix key table ({})", e.toString());
        }
    }
}
