package coffee.cobalt.punisher.velocity;

import coffee.cobalt.punisher.common.CobaltModule;
import com.google.inject.AbstractModule;
import com.velocitypowered.api.proxy.ProxyServer;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class VelocityModule extends AbstractModule {

    private final CobaltPunisherVelocity plugin;

    @Override
    public void configure() {
        bind(CobaltPunisherVelocity.class).toInstance(plugin);
        bind(ProxyServer.class).toInstance(plugin.getProxy());

        install(new CobaltModule(plugin.getDataDirectory()));
    }
}
