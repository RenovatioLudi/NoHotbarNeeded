package gtnhqol.nohotbarneeded.forge;

import gtnhqol.nohotbarneeded.NoHotbarNeededServer;
import gtnhqol.nohotbarneeded.Packets;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ICustomPacket;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.event.EventNetworkChannel;
import org.apache.commons.lang3.tuple.Pair;

/**
 * Optional Forge 1.20.1 channel for {@link Packets.ActivateItem}. Accepts any remote version or missing channel so
 * clients and servers without NoHotbarNeeded can connect without error.
 */
final class ForgeNet {

    private static final String PROTOCOL = "1";
    private static EventNetworkChannel channel;

    private ForgeNet() {
    }

    static void register() {
        channel = NetworkRegistry.newEventChannel(Packets.ACTIVATE_ITEM, () -> PROTOCOL, v -> true, v -> true);
        channel.addListener((NetworkEvent.ClientCustomPayloadEvent event) -> {
            NetworkEvent.Context context = event.getSource().get();
            context.setPacketHandled(true);
            ServerPlayer player = context.getSender();
            if (player == null) return;
            Packets.ActivateItem packet = Packets.ActivateItem.read(event.getPayload());
            context.enqueueWork(() -> NoHotbarNeededServer.activate(player, packet.slotIdx()));
        });
    }

    // ---- client side ----

    static void sendToServer(Object packet) {
        if (!(packet instanceof Packets.ActivateItem p)) return;
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) return;
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        p.write(buf);
        ICustomPacket<Packet<?>> custom = NetworkDirection.PLAY_TO_SERVER.buildPacket(Pair.of(buf, 0), Packets.ACTIVATE_ITEM);
        connection.send(custom.getThis());
    }

    static boolean serverHasChannel() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection != null && channel != null && channel.isRemotePresent(connection.getConnection());
    }
}
