package coffee.cobalt.punisher.apitest.velocity;

import coffee.cobalt.punisher.api.CobaltPunisherApi;
import coffee.cobalt.punisher.api.event.EventBus;
import coffee.cobalt.punisher.apitest.velocity.command.PunishmentsCommand;
import coffee.cobalt.punisher.apitest.velocity.listener.BannedLoginAttemptListener;
import coffee.cobalt.punisher.apitest.velocity.listener.PunishmentIssuedListener;
import coffee.cobalt.punisher.apitest.velocity.listener.PunishmentRevokedListener;
import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Dependency;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.proxy.ProxyServer;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;

@Plugin(
        id = "cobalt-punisher-api-test",
        name = "CobaltPunisherApiTest",
        version = "1.0",
        dependencies = @Dependency(id = "cobalt-punisher")
)
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class CobaltPunisherApiTestVelocity {

    private final ProxyServer proxy;
    private final Logger logger;

    @Subscribe
    public void onProxyInitialize(ProxyInitializeEvent event) {
        EventBus events = CobaltPunisherApi.get().events();
        events.register(new PunishmentIssuedListener(logger));
        events.register(new PunishmentRevokedListener(logger));
        events.register(new BannedLoginAttemptListener(logger));

        CommandManager commands = proxy.getCommandManager();
        commands.register(commands.metaBuilder("punishments").plugin(this).build(), new PunishmentsCommand(logger));
    }
}
