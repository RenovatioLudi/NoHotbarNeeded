package gtnhqol.nohotbarneeded;

import com.mojang.logging.LogUtils;
import java.nio.file.Path;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
//#if >=1.21.1
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//#endif
//#if >=26.1.2
import net.minecraft.resources.Identifier;
//#else
import net.minecraft.resources.ResourceLocation;
//#endif
import org.slf4j.Logger;

/**
 * Shared state and loader hooks for NoHotbarNeeded. Each loader module sets {@link #configDir}, {@link #toServer},
 * and {@link #serverHasChannel} during mod initialization.
 */
public final class NoHotbarNeeded {

    public static final String MODID = "nohotbarneeded";
    public static final Logger LOGGER = LogUtils.getLogger();

    /** Translation key for the inventory activation keybind. */
    public static final String KEY_ACTIVATE = "key." + MODID + ".activate";

    /** Config directory populated by each loader on startup. */
    public static Path configDir;

    //#if >=1.21.1
    /** Sends a payload to the server; filled in by the client loader module. */
    public static Consumer<CustomPacketPayload> toServer = p -> {};
    //#else
    /** Sends a packet object from {@link Packets} to the server; filled in by the client loader module. */
    public static Consumer<Object> toServer = p -> {};
    //#endif

    /** True when the connected server has NoHotbarNeeded's channel. Filled in by the client loader module. */
    public static BooleanSupplier serverHasChannel = () -> false;

    private NoHotbarNeeded() {
    }

    //#if >=1.21.1
    /** Sends a payload to the server if the remote side supports the channel. */
    public static void sendToServer(CustomPacketPayload payload) {
        if (serverHasChannel.getAsBoolean()) toServer.accept(payload);
    }
    //#else
    /** Sends a packet to the server if the remote side supports the channel. */
    public static void sendToServer(Object packet) {
        if (serverHasChannel.getAsBoolean()) toServer.accept(packet);
    }
    //#endif

    //#if >=26.1.2
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
    //#elif >=1.21.1
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
    //#else
    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }
    //#endif
}
