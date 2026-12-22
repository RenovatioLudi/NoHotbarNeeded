package gtnhqol.nohotbarneeded.fabric.mixin;

import gtnhqol.nohotbarneeded.fabric.KeyTable;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps the GUI-only G key out of vanilla's key table whenever Minecraft rebuilds it, as after rebinding a key. */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {

    @Inject(method = "resetMapping", at = @At("TAIL"), require = 0)
    private static void nohotbarneeded$afterResetMapping(CallbackInfo ci) {
        KeyTable.fix();
    }
}
