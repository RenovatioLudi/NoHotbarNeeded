package gtnhqol.nohotbarneeded.mixin;

import gtnhqol.nohotbarneeded.NoHotbarNeededServer;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells the server handler when a menu closes, so stacks held for an item's menu go back. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {

    @Inject(method = "doCloseContainer", at = @At("TAIL"))
    private void nohotbarneeded$afterClose(CallbackInfo ci) {
        NoHotbarNeededServer.onMenuClosed((ServerPlayer) (Object) this);
    }
}
