package gtnhqol.nohotbarneeded.smoketest;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Forge 1.20.1 entrypoint for NoHotbarNeeded's smoke test driver. */
@Mod("nohotbarneeded_smoketest")
public final class NoHotbarNeededSmokeForge {

    public NoHotbarNeededSmokeForge() {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        NoHotbarNeededSmoke.screenOrigin = screen -> new int[] {screen.getGuiLeft(), screen.getGuiTop()};
        NoHotbarNeededSmoke core = new NoHotbarNeededSmoke();
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) core.tick();
        });
    }
}
