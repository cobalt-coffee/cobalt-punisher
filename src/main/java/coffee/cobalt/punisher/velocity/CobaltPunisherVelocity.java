package coffee.cobalt.punisher.velocity;

import coffee.cobalt.punisher.common.redis.RedisModule;
import coffee.cobalt.punisher.common.storage.DatabaseModule;
import com.google.inject.Guice;
import com.google.inject.Inject;
import com.google.inject.Injector;
import com.google.inject.Stage;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import lombok.Getter;
import org.slf4j.Logger;

import java.nio.file.Path;

@Plugin(
        id = "cobalt-punisher",
        name = "CobaltPunisher",
        version = "1.0",
        authors = {"Mio", "Justus"}
)
@Getter
public class CobaltPunisherVelocity {

    @Getter
    private static CobaltPunisherVelocity instance;

    private final ProxyServer proxy;
    private final Logger logger;
    private final Path dataDirectory;

    private Injector injector;

    @Inject
    public CobaltPunisherVelocity(final ProxyServer proxy, final Logger logger, @DataDirectory final Path dataDirectory) {
        instance = this;
        this.proxy = proxy;
        this.logger = logger;
        this.dataDirectory = dataDirectory;
    }

    @Subscribe
    public void onProxyInitialize(final ProxyInitializeEvent event) {
        injector = Guice.createInjector(Stage.PRODUCTION, new VelocityModule(this));
    }

    @Subscribe
    public void onProxyShutdown(final ProxyShutdownEvent event) {
        if (injector == null) return;

        RedisModule.close(injector);
        DatabaseModule.close(injector);
    }
}
