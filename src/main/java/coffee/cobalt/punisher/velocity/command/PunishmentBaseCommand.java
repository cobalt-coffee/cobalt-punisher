package coffee.cobalt.punisher.velocity.command;

import coffee.cobalt.punisher.api.punishment.PunishResult;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.config.impl.MessagesConfig;
import coffee.cobalt.punisher.common.config.impl.TemplatesConfig;
import coffee.cobalt.punisher.api.player.KnownPlayer;
import coffee.cobalt.punisher.common.punishment.PunishmentService;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.incendo.cloud.Command;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.parser.standard.StringParser;
import org.incendo.cloud.suggestion.SuggestionProvider;
import org.incendo.cloud.velocity.VelocityCommandManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class PunishmentBaseCommand {

    private static final Logger LOGGER = LoggerFactory.getLogger(PunishmentBaseCommand.class);

    protected final VelocityCommandManager<CommandSource> manager;
    protected final ProxyServer proxy;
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

    protected Command.Builder<CommandSource> builder(String name) {
        return manager.commandBuilder(name)
                .permission("cobaltpunisher." + name)
                .required("player", StringParser.stringParser(), SuggestionProvider.blockingStrings((context, input) ->
                        proxy.getAllPlayers().stream().map(Player::getUsername).toList()));
    }

    protected SuggestionProvider<CommandSource> reasons(PunishmentType type) {
        return SuggestionProvider.blockingStrings((context, input) -> templates().reasons(type));
    }

    protected void punish(CommandContext<CommandSource> context, PunishmentType type) {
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

    protected void revoke(CommandContext<CommandSource> context, PunishmentType type) {
        UUID revoker = context.sender() instanceof Player player ? player.getUniqueId() : null;

        withPlayer(context, target -> service.revoke(target.uuid(), type, revoker).thenAccept(lifted -> {
            if (lifted.isEmpty()) {
                reply(context.sender(), messages().getCommands().getNotActive(),
                        Placeholder.unparsed("player", target.name()),
                        Placeholder.unparsed("type", type.name().toLowerCase(Locale.ROOT)));
            }
        }));
    }

    protected void withPlayer(CommandContext<CommandSource> context, Function<KnownPlayer, CompletableFuture<Void>> action) {
        withPlayer(context, service::findPlayer, messages().getCommands().getPlayerNotFound(), action);
    }

    // Recording a kick for someone who is not here would announce a kick that never happened.
    protected void withOnlinePlayer(CommandContext<CommandSource> context, Function<KnownPlayer, CompletableFuture<Void>> action) {
        withPlayer(context, name -> CompletableFuture.completedFuture(proxy.getPlayer(name).map(player -> new KnownPlayer(player.getUniqueId(), player.getUsername()))),
                messages().getCommands().getNotOnline(), action);
    }

    private void withPlayer(CommandContext<CommandSource> context, Function<String, CompletableFuture<Optional<KnownPlayer>>> lookup, String notFound, Function<KnownPlayer, CompletableFuture<Void>> action) {
        String name = context.get("player");

        lookup.apply(name)
                .thenCompose(found -> found.map(action).orElseGet(() -> {
                    reply(context.sender(), notFound, Placeholder.unparsed("name", name));
                    return CompletableFuture.completedFuture(null);
                }))
                .exceptionally(exception -> {
                    if (exception.getCause() instanceof CancellationException) {
                        reply(context.sender(), messages().getCommands().getCancelled());
                        return null;
                    }

                    LOGGER.error("A punishment command of {} failed", context.sender() instanceof Player player ? player.getUsername() : "the console", exception);
                    reply(context.sender(), messages().getCommands().getFailed());
                    return null;
                });
    }

    protected void reply(CommandSource sender, String template, TagResolver... placeholders) {
        sender.sendMessage(messages().render(template, placeholders));
    }
}
