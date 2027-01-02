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
    public void onProxyInitialize(final ProxyInitializeEvent event) {
        EventBus events = CobaltPunisherApi.get().events();
        events.register(new PunishmentIssuedListener(logger));
        events.register(new PunishmentRevokedListener(logger));
        events.register(new BannedLoginAttemptListener(logger));

        CommandManager commands = proxy.getCommandManager();
        commands.register(commands.metaBuilder("punishments").plugin(this).build(), new PunishmentsCommand(logger));
    }
}
