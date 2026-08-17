package coffee.cobalt.punisher.velocity;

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

    /**
     * Velocity builds this instance itself, so only proxy-provided values may be taken here. The
     * plugin's own object graph is built in {@link #onProxyInitialize(ProxyInitializeEvent)}, once
     * the proxy is actually up.
     */
    @Inject
    public CobaltPunisherVelocity(final ProxyServer proxy,
                                  final Logger logger,
                                  @DataDirectory final Path dataDirectory) {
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

        // Pooled resources are torn down here once the shared modules provide them
        // (see CobaltFriends#onDisable: database executor first, then the HikariDataSource).
    }
}
