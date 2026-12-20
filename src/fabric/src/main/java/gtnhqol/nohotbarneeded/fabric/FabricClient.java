package gtnhqol.nohotbarneeded.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.nohotbarneeded.NoHotbarNeeded;
import gtnhqol.nohotbarneeded.Packets;
import gtnhqol.nohotbarneeded.client.NoHotbarNeededClient;
import gtnhqol.nohotbarneeded.mixin.AbstractContainerScreenAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
//#if >=26.1.2
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
//#else
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
//#endif
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.event.Event;
//#if <=1.20.1
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;
//#endif
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
//#if >=26.1.2
import net.minecraft.client.input.KeyEvent;
import net.minecraft.resources.Identifier;
//#else
import net.minecraft.resources.ResourceLocation;
//#endif
import net.minecraft.world.inventory.Slot;

/** Fabric client entrypoint: keybind, GUI key hook, hovered slot lookup, and optional C2S networking. */
public final class FabricClient implements ClientModInitializer {

    //#if >=26.1.2
    private static final Identifier LATE_KEY_PHASE = NoHotbarNeeded.id("late_key");
    private static KeyEvent lastEvent;
    private static boolean lastResult;
    //#else
    private static final ResourceLocation LATE_KEY_PHASE = NoHotbarNeeded.id("late_key");
    /** Guards against duplicate listeners when a screen is re-initialized on resize. */
    private static final java.util.Map<net.minecraft.client.gui.screens.Screen, Integer> INITS =
            new java.util.WeakHashMap<>();
    //#endif

    @Override
    public void onInitializeClient() {
        //#if >=26.1.2
        NoHotbarNeededClient.activateKey = registerKey(NoHotbarNeeded.KEY_ACTIVATE, InputConstants.KEY_G,
                KeyMapping.Category.MISC);
        //#else
        NoHotbarNeededClient.activateKey = registerKey(NoHotbarNeeded.KEY_ACTIVATE, InputConstants.KEY_G,
                KeyMapping.CATEGORY_MISC);
        //#endif
        KeyTable.fix();
        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> KeyTable.fix());

        NoHotbarNeededClient.hoveredSlot = FabricClient::hoveredSlot;

        //#if >=1.21.1
        NoHotbarNeeded.serverHasChannel = () -> ClientPlayNetworking.canSend(Packets.ActivateItem.TYPE);
        NoHotbarNeeded.toServer = ClientPlayNetworking::send;
        //#else
        NoHotbarNeeded.serverHasChannel = () -> ClientPlayNetworking.canSend(Packets.ACTIVATE_ITEM);
        NoHotbarNeeded.toServer = packet -> {
            if (packet instanceof Packets.ActivateItem p) {
                FriendlyByteBuf buf = PacketByteBufs.create();
                p.write(buf);
                ClientPlayNetworking.send(Packets.ACTIVATE_ITEM, buf);
            }
        };
        //#endif

        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?>)) return;
            var event = ScreenKeyboardEvents.allowKeyPress(screen);
            event.addPhaseOrdering(Event.DEFAULT_PHASE, LATE_KEY_PHASE);
            //#if >=26.1.2
            event.register(LATE_KEY_PHASE, (s, keyEvent) -> {
                if (keyEvent != lastEvent) {
                    lastEvent = keyEvent;
                    lastResult = NoHotbarNeededClient.onKey(s, keyEvent);
                }
                return !lastResult;
            });
            //#else
            int mine = INITS.merge(screen, 1, Integer::sum);
            event.register(LATE_KEY_PHASE, (s, key, scan, mods) ->
                    INITS.getOrDefault(s, 0) != mine || !NoHotbarNeededClient.onKey(s, key, scan));
            //#endif
        });
    }

    private static Slot hoveredSlot(AbstractContainerScreen<?> screen) {
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) screen;
        //#if <=26.3
        return acc.nohotbarneeded$getHoveredSlot();
        //#else
        var widget = acc.nohotbarneeded$getHoveredSlotWidget();
        return widget == null ? null : widget.slot();
        //#endif
    }

    //#if >=26.3
    private static KeyMapping registerKey(String name, int keyCode, KeyMapping.Category category) {
        KeyMapping mapping = new KeyMapping(name, InputConstants.Type.KEYBOARD, keyCode, category);
        KeyTable.register(mapping);
        return KeyMappingHelper.registerKeyMapping(mapping);
    }
    //#elif >=26.1.2
    private static KeyMapping registerKey(String name, int keyCode, KeyMapping.Category category) {
        KeyMapping mapping = new KeyMapping(name, InputConstants.Type.KEYSYM, keyCode, category);
        KeyTable.register(mapping);
        return KeyMappingHelper.registerKeyMapping(mapping);
    }
    //#else
    private static KeyMapping registerKey(String name, int keyCode, String category) {
        KeyMapping mapping = new KeyMapping(name, InputConstants.Type.KEYSYM, keyCode, category);
        KeyTable.register(mapping);
        return KeyBindingHelper.registerKeyBinding(mapping);
    }
    //#endif
}
