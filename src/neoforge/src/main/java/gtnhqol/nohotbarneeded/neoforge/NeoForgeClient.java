package gtnhqol.nohotbarneeded.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.nohotbarneeded.NoHotbarNeeded;
import gtnhqol.nohotbarneeded.Packets;
import gtnhqol.nohotbarneeded.client.NoHotbarNeededClient;
import gtnhqol.nohotbarneeded.mixin.AbstractContainerScreenAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
//#if >=26.1.2
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
//#else
import net.neoforged.neoforge.network.PacketDistributor;
//#endif
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge client entrypoint: GUI-only keybind, LOW-priority container key handler, and optional C2S networking. */
@Mod(value = NoHotbarNeeded.MODID, dist = Dist.CLIENT)
public final class NeoForgeClient {

    public NeoForgeClient(IEventBus modBus) {
        NoHotbarNeededClient.activateKey = createKey();
        modBus.addListener((RegisterKeyMappingsEvent e) -> e.register(NoHotbarNeededClient.activateKey));

        NoHotbarNeededClient.hoveredSlot = NeoForgeClient::hoveredSlot;

        NoHotbarNeeded.serverHasChannel = () -> {
            var connection = Minecraft.getInstance().getConnection();
            //#if >=26.1.2
            return connection != null && connection.hasChannel(Packets.ActivateItem.TYPE);
            //#else
            return connection != null && connection.hasChannel(Packets.ActivateItem.TYPE.id());
            //#endif
        };
        //#if >=26.1.2
        NoHotbarNeeded.toServer = ClientPacketDistributor::sendToServer;
        //#else
        NoHotbarNeeded.toServer = PacketDistributor::sendToServer;
        //#endif

        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, (ScreenEvent.KeyPressed.Pre e) -> {
            //#if >=26.1.2
            if (e.getScreen() instanceof AbstractContainerScreen<?> && NoHotbarNeededClient.onKey(e.getScreen(), e.getKeyEvent())) {
            //#else
            if (e.getScreen() instanceof AbstractContainerScreen<?> && NoHotbarNeededClient.onKey(e.getScreen(), e.getKeyCode(), e.getScanCode())) {
            //#endif
                e.setCanceled(true);
            }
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

    private static KeyMapping createKey() {
        //#if >=26.3
        return new KeyMapping(NoHotbarNeeded.KEY_ACTIVATE, KeyConflictContext.GUI, InputConstants.Type.KEYBOARD,
                InputConstants.KEY_G, KeyMapping.Category.MISC);
        //#elif >=26.1.2
        return new KeyMapping(NoHotbarNeeded.KEY_ACTIVATE, KeyConflictContext.GUI, InputConstants.Type.KEYSYM,
                InputConstants.KEY_G, KeyMapping.Category.MISC);
        //#else
        return new KeyMapping(NoHotbarNeeded.KEY_ACTIVATE, KeyConflictContext.GUI, InputConstants.Type.KEYSYM,
                InputConstants.KEY_G, KeyMapping.CATEGORY_MISC);
        //#endif
    }
}
