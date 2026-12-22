package gtnhqol.nohotbarneeded.forge;

import gtnhqol.nohotbarneeded.NoHotbarNeeded;
import gtnhqol.nohotbarneeded.NoHotbarNeededConfig;
import gtnhqol.nohotbarneeded.NoHotbarNeededServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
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
        // this jar has no mixins: Forge's own events say when held stacks have to go back
        MinecraftForge.EVENT_BUS.addListener((PlayerContainerEvent.Close event) -> restore(event.getEntity()));
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> restore(event.getEntity()));
        // lowest priority: a death another mod cancels never gets here
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST,
                (LivingDeathEvent event) -> restore(event.getEntity()));
        MinecraftForge.EVENT_BUS.addListener((ServerStoppingEvent event) ->
                event.getServer().getPlayerList().getPlayers().forEach(NoHotbarNeededServer::restore));

        if (FMLEnvironment.dist == Dist.CLIENT) {
            ForgeClient.init(FMLJavaModLoadingContext.get().getModEventBus());
        }
    }

    private static void restore(Entity entity) {
        if (entity instanceof ServerPlayer player) NoHotbarNeededServer.restore(player);
    }
}
