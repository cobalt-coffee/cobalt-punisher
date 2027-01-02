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
package coffee.cobalt.punisher.velocity.command;

import coffee.cobalt.punisher.api.event.EventCancelledException;
import coffee.cobalt.punisher.api.punishment.PunishResult;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.config.impl.MessagesConfig;
import coffee.cobalt.punisher.common.config.impl.TemplatesConfig;
import coffee.cobalt.punisher.api.player.KnownPlayer;
import coffee.cobalt.punisher.common.punishment.service.PunishmentService;
import coffee.cobalt.punisher.velocity.player.NetworkPlayers;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.incendo.cloud.Command;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.parser.standard.StringParser;
import org.incendo.cloud.suggestion.SuggestionProvider;
import org.incendo.cloud.velocity.VelocityCommandManager;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class PunishmentBaseCommand {

    protected final VelocityCommandManager<CommandSource> manager;
    protected final ProxyServer proxy;
    protected final NetworkPlayers players;
    protected final PunishmentService service;
    protected final ConfigStore configs;

    public abstract void register();

    // Looked up per use so a reload reaches commands that are already registered.
    protected MessagesConfig messages() {
        return configs.get(MessagesConfig.class);
    }

    protected TemplatesConfig templates() {
        return configs.get(TemplatesConfig.class);
    }

    protected Command.Builder<CommandSource> builder(final String name) {
        return manager.commandBuilder(name)
                .permission("cobaltpunisher." + name)
                .required("player", StringParser.stringParser(), SuggestionProvider.blockingStrings((context, input) -> players.names()));
    }

    protected SuggestionProvider<CommandSource> reasons(final PunishmentType type) {
        return SuggestionProvider.blockingStrings((context, input) -> templates().reasons(type));
    }

    protected void punish(final CommandContext<CommandSource> context, final PunishmentType type) {
        UUID issuer = context.sender() instanceof Player player ? player.getUniqueId() : null;
        String input = context.get("reason");
        Optional<String> reason = templates().find(type, input);

        if (reason.isEmpty()) {
            reply(context.sender(), messages().getCommands().getUnknownReason(),
                    Placeholder.unparsed("reason", input),
                    Placeholder.unparsed("type", type.name().toLowerCase(Locale.ROOT)),
                    Placeholder.unparsed("reasons", String.join(", ", templates().reasons(type))));
            return;
        }

        Function<KnownPlayer, CompletableFuture<Void>> action = target -> service.punish(target.uuid(), issuer, type, reason.get()).thenCompose(result -> {
            if (result.status() == PunishResult.Status.ISSUED) {
                return CompletableFuture.completedFuture(null);
            }

            return service.describe(result.punishment()).thenAccept(existing -> {
                reply(context.sender(), messages().getCommands().getAlreadyPunished(), messages().placeholders(existing));
                if (PunishmentType.BAN.equals(type)) {
                    proxy.getPlayer(target.uuid()).ifPresent(player -> player.disconnect(messages().render(messages().playerMessage(existing.getPunishment()), messages().placeholders(existing))));
                }
            });
        });

        if (PunishmentType.KICK.equals(type)) {
            withOnlinePlayer(context, action);
        } else {
            withPlayer(context, action);
        }
    }

    protected void revoke(final CommandContext<CommandSource> context, final PunishmentType type) {
        UUID revoker = context.sender() instanceof Player player ? player.getUniqueId() : null;

        withPlayer(context, target -> service.revoke(target.uuid(), type, revoker).thenAccept(lifted -> {
            if (lifted.isEmpty()) {
                reply(context.sender(), messages().getCommands().getNotActive(),
                        Placeholder.unparsed("player", target.name()),
                        Placeholder.unparsed("type", type.name().toLowerCase(Locale.ROOT)));
            }
        }));
    }

    protected void withPlayer(final CommandContext<CommandSource> context, final Function<KnownPlayer, CompletableFuture<Void>> action) {
        withPlayer(context, service::findPlayer, messages().getCommands().getPlayerNotFound(), action);
    }

    // Recording a kick for someone who is not here would announce a kick that never happened.
    protected void withOnlinePlayer(final CommandContext<CommandSource> context, final Function<KnownPlayer, CompletableFuture<Void>> action) {
        withPlayer(context, name -> CompletableFuture.completedFuture(players.find(name)),
                messages().getCommands().getNotOnline(), action);
    }

    private void withPlayer(final CommandContext<CommandSource> context, final Function<String, CompletableFuture<Optional<KnownPlayer>>> lookup, final String notFound, final Function<KnownPlayer, CompletableFuture<Void>> action) {
        String name = context.get("player");

        lookup.apply(name)
                .thenCompose(found -> found.map(action).orElseGet(() -> {
                    reply(context.sender(), notFound, Placeholder.unparsed("name", name));
                    return CompletableFuture.completedFuture(null);
                }))
                .exceptionally(exception -> {
                    if (exception.getCause() instanceof EventCancelledException) {
                        reply(context.sender(), messages().getCommands().getCancelled());
                        return null;
                    }

                    log.error("A punishment command of {} failed", context.sender() instanceof Player player ? player.getUsername() : "the console", exception);
                    reply(context.sender(), messages().getCommands().getFailed());
                    return null;
                });
    }

    protected void reply(final CommandSource sender, final String template, final TagResolver... placeholders) {
        sender.sendMessage(messages().render(template, placeholders));
    }
}
