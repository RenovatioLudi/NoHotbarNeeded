package gtnhqol.nohotbarneeded.forge;

import gtnhqol.nohotbarneeded.NoHotbarNeeded;
import gtnhqol.nohotbarneeded.NoHotbarNeededConfig;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * Forge 1.20.1 entrypoint on both sides: loads config, registers optional networking, and delegates client setup to
 * {@link ForgeClient} so a dedicated server never loads client classes.
 */
@Mod(NoHotbarNeeded.MODID)
public final class ForgeEntry {

    public ForgeEntry() {
        ModLoadingContext.get().registerExtensionPoint(IExtensionPoint.DisplayTest.class,
                () -> new IExtensionPoint.DisplayTest(() -> IExtensionPoint.DisplayTest.IGNORESERVERONLY,
                        (remote, isServer) -> true));

        NoHotbarNeeded.configDir = FMLPaths.CONFIGDIR.get();
        NoHotbarNeededConfig.load(NoHotbarNeeded.configDir);
        ForgeNet.register();

        if (FMLEnvironment.dist == Dist.CLIENT) {
            ForgeClient.init(FMLJavaModLoadingContext.get().getModEventBus());
        }
    }
}
