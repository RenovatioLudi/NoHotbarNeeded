package gtnhqol.nohotbarneeded.neoforge;

import gtnhqol.nohotbarneeded.NoHotbarNeeded;
import gtnhqol.nohotbarneeded.NoHotbarNeededConfig;
import gtnhqol.nohotbarneeded.NoHotbarNeededServer;
import gtnhqol.nohotbarneeded.Packets;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Common NeoForge entrypoint (client and server): loads config and registers the optional C2S activation payload.
 */
@Mod(NoHotbarNeeded.MODID)
public final class NeoForgeEntry {

    public NeoForgeEntry(IEventBus modBus) {
        NoHotbarNeeded.configDir = FMLPaths.CONFIGDIR.get();
        NoHotbarNeededConfig.load(NoHotbarNeeded.configDir);
        modBus.addListener(NeoForgeEntry::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1").optional();
        registrar.playToServer(Packets.ActivateItem.TYPE, Packets.ActivateItem.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                NoHotbarNeededServer.activate(player, payload.slotIdx());
            }
        });
    }
}
