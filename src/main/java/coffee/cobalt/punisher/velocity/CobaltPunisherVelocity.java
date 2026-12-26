/*
 * CobaltPunisher - a network-wide ban/mute/kick plugin for Minecraft
 * Copyright (C) 2026  Cobalt Coffee (Mio and Justus)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package coffee.cobalt.punisher.velocity;

import coffee.cobalt.punisher.api.CobaltPunisherApi;
import coffee.cobalt.punisher.common.CobaltModule;
import coffee.cobalt.punisher.common.punishment.PunishmentService;
import coffee.cobalt.punisher.common.redis.RedisModule;
import coffee.cobalt.punisher.common.storage.DatabaseModule;
import coffee.cobalt.punisher.velocity.command.impl.BanCommand;
import coffee.cobalt.punisher.velocity.command.impl.CheckPunishmentCommand;
import coffee.cobalt.punisher.velocity.command.impl.HistoryCommand;
import coffee.cobalt.punisher.velocity.command.impl.ImportCommand;
import coffee.cobalt.punisher.velocity.command.impl.KickCommand;
import coffee.cobalt.punisher.velocity.command.impl.MuteCommand;
import coffee.cobalt.punisher.velocity.command.PunishmentBaseCommand;
import coffee.cobalt.punisher.velocity.command.impl.ReloadCommand;
import coffee.cobalt.punisher.velocity.command.impl.StatsCommand;
import coffee.cobalt.punisher.velocity.command.impl.UnbanCommand;
import coffee.cobalt.punisher.velocity.command.impl.UnmuteCommand;
import coffee.cobalt.punisher.velocity.listener.LoginListener;
import coffee.cobalt.punisher.velocity.listener.PostLoginListener;
import coffee.cobalt.punisher.velocity.player.NetworkPlayers;
import com.google.inject.Inject;
import com.google.inject.Injector;
import com.velocitypowered.api.event.EventHandler;
import com.velocitypowered.api.event.ResultedEvent.ComponentResult;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Dependency;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.List;

@Plugin(
        id = "cobalt-punisher",
        name = "CobaltPunisher",
        version = "1.0",
        authors = {"Mio", "Justus"},
        dependencies = @Dependency(id = "litebans", optional = true)
)
@Getter
public class CobaltPunisherVelocity {

    private static final Logger LOGGER = LoggerFactory.getLogger(CobaltPunisherVelocity.class);

    @Getter
    private static CobaltPunisherVelocity instance;

    private final ProxyServer proxy;
    private final Path dataDirectory;

    private Injector injector;

    @Inject
    public CobaltPunisherVelocity(final ProxyServer proxy, @DataDirectory final Path dataDirectory) {
        instance = this;
        this.proxy = proxy;
        this.dataDirectory = dataDirectory;
    }

    @Subscribe
    public void onProxyInitialize(final ProxyInitializeEvent event) {
        final EventHandler<LoginEvent> refuseAll = login -> login.setResult(ComponentResult.denied(
                Component.text("Bans cannot be checked right now, please try again later.")));
        proxy.getEventManager().register(instance, LoginEvent.class, refuseAll);

        injector = CobaltModule.createInjector(new VelocityModule(this));
        if (injector == null) {
            LOGGER.error("Refusing every login until the proxy is restarted with a reachable database.");
            return;
        }

        CobaltPunisherApi.register(injector.getInstance(PunishmentService.class));

        for (Class<? extends PunishmentBaseCommand> command : List.of(
                BanCommand.class, UnbanCommand.class,
                MuteCommand.class, UnmuteCommand.class,
                KickCommand.class, HistoryCommand.class,
                CheckPunishmentCommand.class)) {
            injector.getInstance(command).register();
        }
        injector.getInstance(ReloadCommand.class).register();
        injector.getInstance(StatsCommand.class).register();
        injector.getInstance(ImportCommand.class).register();
        injector.getInstance(NetworkPlayers.class).start();

        proxy.getEventManager().register(instance, injector.getInstance(LoginListener.class));
        proxy.getEventManager().register(instance, injector.getInstance(PostLoginListener.class));
        proxy.getEventManager().unregister(instance, refuseAll);
    }

    @Subscribe
    public void onProxyShutdown(final ProxyShutdownEvent event) {
        if (injector == null) return;

        CobaltPunisherApi.unregister();
        injector.getInstance(NetworkPlayers.class).close();
        RedisModule.close(injector);
        DatabaseModule.close(injector);
    }
}
