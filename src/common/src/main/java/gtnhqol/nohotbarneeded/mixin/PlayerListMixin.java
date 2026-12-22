package gtnhqol.nohotbarneeded.mixin;

import gtnhqol.nohotbarneeded.NoHotbarNeededServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A leaving player is saved first thing, so held stacks go back before that. */
@Mixin(PlayerList.class)
public abstract class PlayerListMixin {

    @Inject(method = "remove", at = @At("HEAD"))
    private void nohotbarneeded$remove(ServerPlayer player, CallbackInfo ci) {
        NoHotbarNeededServer.restore(player);
    }
}
