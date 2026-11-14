package coffee.cobalt.punisher.velocity;

import coffee.cobalt.punisher.common.CobaltModule;
import coffee.cobalt.punisher.common.redis.pubsub.impl.PunishmentNotificationPacket;
import coffee.cobalt.punisher.velocity.punishment.VelocityPunishmentHandler;
import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.google.inject.Singleton;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.ProxyServer;
import lombok.AllArgsConstructor;
import org.incendo.cloud.SenderMapper;
import org.incendo.cloud.brigadier.BrigadierSetting;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.minecraft.extras.MinecraftExceptionHandler;
import org.incendo.cloud.velocity.VelocityCommandManager;

@AllArgsConstructor
public class VelocityModule extends AbstractModule {

    private final CobaltPunisherVelocity plugin;

    @Override
    public void configure() {
        bind(CobaltPunisherVelocity.class).toInstance(plugin);
        bind(ProxyServer.class).toInstance(plugin.getProxy());

        // The proxy is the one place that sees every player, so it disconnects and announces.
        bind(PunishmentNotificationPacket.Handler.class).to(VelocityPunishmentHandler.class);

        install(new CobaltModule(plugin.getDataDirectory()));
    }

    @Provides
    @Singleton
    public VelocityCommandManager<CommandSource> commandManager(ProxyServer proxy) {
        final VelocityCommandManager<CommandSource> manager = new VelocityCommandManager<>(
                proxy.getPluginManager().ensurePluginContainer(plugin),
                proxy,
                ExecutionCoordinator.simpleCoordinator(),
                SenderMapper.identity()
        );

        MinecraftExceptionHandler.<CommandSource>createNative().defaultHandlers().registerTo(manager);
        manager.brigadierManager().settings().set(BrigadierSetting.FORCE_EXECUTABLE, true);

        return manager;
    }
}
