package gtnhqol.nohotbarneeded.mixin;

import gtnhqol.nohotbarneeded.NoHotbarNeededServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A stopping server saves its players, so held stacks go back before that. */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {

    @Inject(method = "stopServer", at = @At("HEAD"))
    private void nohotbarneeded$stopServer(CallbackInfo ci) {
        MinecraftServer server = (MinecraftServer) (Object) this;
        if (server.getPlayerList() == null) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) NoHotbarNeededServer.restore(player);
    }
}
