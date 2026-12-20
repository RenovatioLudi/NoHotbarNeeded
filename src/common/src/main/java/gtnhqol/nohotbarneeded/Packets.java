package gtnhqol.nohotbarneeded;

//#if >=1.21.1
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//#else
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
//#endif

/**
 * The single client-to-server packet matching GTNH's {@code ActivateItemRequest}: carries the player inventory slot
 * index ({@code 0..35}) to activate on the server.
 */
public final class Packets {

    private Packets() {
    }

    //#if >=1.21.1
    public record ActivateItem(int slotIdx) implements CustomPacketPayload {
        public static final Type<ActivateItem> TYPE = new Type<>(NoHotbarNeeded.id("activate_item"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ActivateItem> CODEC =
                StreamCodec.composite(ByteBufCodecs.INT, ActivateItem::slotIdx, ActivateItem::new);

        @Override
        public Type<ActivateItem> type() {
            return TYPE;
        }
    }
    //#else
    public static final ResourceLocation ACTIVATE_ITEM = NoHotbarNeeded.id("activate_item");

    public record ActivateItem(int slotIdx) {
        public void write(FriendlyByteBuf buf) {
            buf.writeInt(slotIdx);
        }

        public static ActivateItem read(FriendlyByteBuf buf) {
            return new ActivateItem(buf.readInt());
        }
    }
    //#endif
}
