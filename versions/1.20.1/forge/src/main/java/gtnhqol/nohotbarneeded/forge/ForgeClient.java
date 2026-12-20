package gtnhqol.nohotbarneeded.forge;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.nohotbarneeded.NoHotbarNeeded;
import gtnhqol.nohotbarneeded.client.NoHotbarNeededClient;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;

/** Forge 1.20.1 client setup: keybind, LOW-priority container key handler, and hovered slot lookup. */
final class ForgeClient {

    private ForgeClient() {
    }

    static void init(IEventBus modBus) {
        NoHotbarNeededClient.activateKey = new KeyMapping(NoHotbarNeeded.KEY_ACTIVATE, KeyConflictContext.GUI,
                InputConstants.Type.KEYSYM, InputConstants.KEY_G, KeyMapping.CATEGORY_MISC);
        modBus.addListener((RegisterKeyMappingsEvent e) -> e.register(NoHotbarNeededClient.activateKey));

        // Forge 1.20.1 exposes getSlotUnderMouse() directly, so no mixin is needed in this jar.
        NoHotbarNeededClient.hoveredSlot = AbstractContainerScreen::getSlotUnderMouse;

        NoHotbarNeeded.serverHasChannel = ForgeNet::serverHasChannel;
        NoHotbarNeeded.toServer = ForgeNet::sendToServer;

        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, (ScreenEvent.KeyPressed.Pre e) -> {
            if (e.getScreen() instanceof AbstractContainerScreen<?>
                    && NoHotbarNeededClient.onKey(e.getScreen(), e.getKeyCode(), e.getScanCode())) {
                e.setCanceled(true);
            }
        });
    }
}
