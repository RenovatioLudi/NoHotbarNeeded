package gtnhqol.nohotbarneeded.fabric;

import gtnhqol.nohotbarneeded.NoHotbarNeeded;
import gtnhqol.nohotbarneeded.NoHotbarNeededConfig;
import gtnhqol.nohotbarneeded.NoHotbarNeededServer;
import gtnhqol.nohotbarneeded.Packets;
import net.fabricmc.api.ModInitializer;
//#if >=1.21.1
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
//#endif
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Common Fabric entrypoint (client and server): loads config and registers the optional serverbound activation packet.
 */
public final class FabricEntry implements ModInitializer {

    @Override
    public void onInitialize() {
        NoHotbarNeeded.configDir = FabricLoader.getInstance().getConfigDir();
        NoHotbarNeededConfig.load(NoHotbarNeeded.configDir);

        //#if >=26.1.2
        PayloadTypeRegistry.serverboundPlay().register(Packets.ActivateItem.TYPE, Packets.ActivateItem.CODEC);
        //#elif >=1.21.1
        PayloadTypeRegistry.playC2S().register(Packets.ActivateItem.TYPE, Packets.ActivateItem.CODEC);
        //#endif

        //#if >=1.21.1
        ServerPlayNetworking.registerGlobalReceiver(Packets.ActivateItem.TYPE,
                (payload, context) -> NoHotbarNeededServer.activate(context.player(), payload.slotIdx()));
        //#else
        ServerPlayNetworking.registerGlobalReceiver(Packets.ACTIVATE_ITEM, (server, player, handler, buf, sender) -> {
            Packets.ActivateItem packet = Packets.ActivateItem.read(buf); // read on netty thread before buffer release
            server.execute(() -> NoHotbarNeededServer.activate(player, packet.slotIdx()));
        });
        //#endif
    }
}
