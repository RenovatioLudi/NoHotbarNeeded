package gtnhqol.nohotbarneeded.smoketest;

import gtnhqol.nohotbarneeded.mixin.AbstractContainerScreenAccessor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge entrypoint for NoHotbarNeeded's smoke test driver. */
@Mod(value = "nohotbarneeded_smoketest", dist = Dist.CLIENT)
public final class NoHotbarNeededSmokeNeoForge {

    public NoHotbarNeededSmokeNeoForge() {
        NoHotbarNeededSmoke.screenOrigin = screen -> {
            AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) screen;
            return new int[] {acc.nohotbarneeded$getLeftPos(), acc.nohotbarneeded$getTopPos()};
        };
        NoHotbarNeededSmoke core = new NoHotbarNeededSmoke();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> core.tick());
    }
}
