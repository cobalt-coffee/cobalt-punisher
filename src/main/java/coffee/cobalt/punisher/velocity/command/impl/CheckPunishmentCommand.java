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
package coffee.cobalt.punisher.velocity.command.impl;

import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.punishment.service.PunishmentService;
import coffee.cobalt.punisher.velocity.command.PunishmentBaseCommand;
import coffee.cobalt.punisher.velocity.player.NetworkPlayers;
import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.velocity.VelocityCommandManager;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public final class CheckPunishmentCommand extends PunishmentBaseCommand {

    @Inject
    public CheckPunishmentCommand(final VelocityCommandManager<CommandSource> manager, final ProxyServer proxy, final NetworkPlayers players, final PunishmentService service, final ConfigStore configs) {
        super(manager, proxy, players, service, configs);
    }

    @Override
    public void register() {
        manager.command(builder("checkpunishment")
                .handler(this::check));
    }

    private void check(final CommandContext<CommandSource> context) {
        withPlayer(context, target -> service.activePunishments(target.uuid()).thenCompose(active -> {
            if (active.isEmpty()) {
                reply(context.sender(), messages().getCommands().getCheckNone(), Placeholder.unparsed("player", target.name()));
                return CompletableFuture.completedFuture(null);
            }

            return service.playerNames(active.stream().map(Punishment::issuer).filter(Objects::nonNull).collect(Collectors.toSet())).thenAccept(names -> {
                reply(context.sender(), messages().getCommands().getCheckHeader(), Placeholder.unparsed("player", target.name()));
                for (Punishment punishment : active) {
                    String issuer = punishment.issuer() == null ? null : names.getOrDefault(punishment.issuer(), punishment.issuer().toString());
                    reply(context.sender(), messages().getCommands().getCheckEntry(), messages().placeholders(punishment, target.name(), issuer));
                }
            });
        }));
    }
}
