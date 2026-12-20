package gtnhqol.nohotbarneeded.smoketest;

import gtnhqol.nohotbarneeded.mixin.AbstractContainerScreenAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Fabric entrypoint for NoHotbarNeeded's smoke test driver. */
public final class NoHotbarNeededSmokeFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        NoHotbarNeededSmoke.screenOrigin = screen -> {
            AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) screen;
            return new int[] {acc.nohotbarneeded$getLeftPos(), acc.nohotbarneeded$getTopPos()};
        };
        NoHotbarNeededSmoke core = new NoHotbarNeededSmoke();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> core.tick());
    }
}
