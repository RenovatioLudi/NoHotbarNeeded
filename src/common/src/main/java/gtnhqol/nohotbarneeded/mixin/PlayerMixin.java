package gtnhqol.nohotbarneeded.mixin;

import gtnhqol.nohotbarneeded.NoHotbarNeededServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Held stacks go back before a dead player's inventory is dropped or kept. */
@Mixin(Player.class)
public abstract class PlayerMixin {

    @Inject(method = "dropEquipment", at = @At("HEAD"))
    private void nohotbarneeded$dropEquipment(CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player) NoHotbarNeededServer.restore(player);
    }
}
