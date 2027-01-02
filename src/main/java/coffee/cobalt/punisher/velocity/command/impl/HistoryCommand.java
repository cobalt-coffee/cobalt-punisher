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
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.punishment.service.PunishmentService;
import coffee.cobalt.punisher.velocity.command.PunishmentBaseCommand;
import coffee.cobalt.punisher.velocity.player.NetworkPlayers;
import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.incendo.cloud.component.DefaultValue;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.parser.standard.IntegerParser;
import org.incendo.cloud.velocity.VelocityCommandManager;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public final class HistoryCommand extends PunishmentBaseCommand {

    @Inject
    public HistoryCommand(final VelocityCommandManager<CommandSource> manager, final ProxyServer proxy, final NetworkPlayers players, final PunishmentService service, final ConfigStore configs) {
        super(manager, proxy, players, service, configs);
    }

    @Override
    public void register() {
        manager.command(builder("history")
                .optional("page", IntegerParser.integerParser(1), DefaultValue.constant(1))
                .handler(this::history));
    }

    private void history(final CommandContext<CommandSource> context) {
        int page = context.get("page");

        withPlayer(context, target -> service.history(target.uuid()).thenCompose(history -> {
            if (history.isEmpty()) {
                reply(context.sender(), messages().getCommands().getHistoryEmpty(), Placeholder.unparsed("player", target.name()));
                return CompletableFuture.completedFuture(null);
            }

            int pages = (history.size() + 9) / 10;
            int shown = Math.min(page, pages);
            List<Punishment> entries = history.subList((shown - 1) * 10, Math.min(shown * 10, history.size()));
            Set<UUID> issuers = entries.stream().map(Punishment::issuer).filter(Objects::nonNull).collect(Collectors.toSet());

            return service.playerNames(issuers).thenAccept(names -> {
                reply(context.sender(), messages().getCommands().getHistoryHeader(),
                        Placeholder.unparsed("player", target.name()),
                        Placeholder.unparsed("page", Integer.toString(shown)),
                        Placeholder.unparsed("pages", Integer.toString(pages)));

                for (Punishment entry : entries) {
                    String issuer = entry.issuer() == null ? null : names.getOrDefault(entry.issuer(), entry.issuer().toString());
                    reply(context.sender(), line(entry),
                            messages().placeholders(entry, target.name(), issuer),
                            Placeholder.parsed("status", status(entry)));
                }
            });
        }));
    }

    private String line(final Punishment punishment) {
        if (PunishmentType.KICK.equals(punishment.type())) return messages().getCommands().getHistoryKick();
        return punishment.type().oneShot() ? messages().getCommands().getHistoryOneShot() : messages().getCommands().getHistoryEntry();
    }

    private String status(final Punishment punishment) {
        if (punishment.isRevoked()) return messages().getCommands().getStatusLifted();
        return punishment.isActive() ? messages().getCommands().getStatusActive() : messages().getCommands().getStatusExpired();
    }
}
