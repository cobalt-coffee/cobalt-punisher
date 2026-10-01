package coffee.cobalt.punisher.velocity.command.impl;

import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.config.impl.MessagesConfig;
import coffee.cobalt.punisher.common.config.impl.TemplatesConfig;
import coffee.cobalt.punisher.common.punishment.PunishmentService;
import coffee.cobalt.punisher.velocity.command.PunishmentBaseCommand;
import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.incendo.cloud.component.DefaultValue;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.parser.standard.IntegerParser;
import org.incendo.cloud.velocity.VelocityCommandManager;
import org.slf4j.Logger;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public final class HistoryCommand extends PunishmentBaseCommand {

    @Inject
    public HistoryCommand(VelocityCommandManager<CommandSource> manager, ProxyServer proxy, PunishmentService service, MessagesConfig messages, TemplatesConfig templates, Logger logger) {
        super(manager, proxy, service, messages, templates, logger);
    }

    @Override
    public void register() {
        manager.command(builder("history")
                .optional("page", IntegerParser.integerParser(1), DefaultValue.constant(1))
                .handler(this::history));
    }

    private void history(CommandContext<CommandSource> context) {
        int page = context.get("page");

        withPlayer(context, target -> service.history(target.uuid()).thenCompose(history -> {
            if (history.isEmpty()) {
                reply(context.sender(), messages.getCommands().getHistoryEmpty(), Placeholder.unparsed("player", target.name()));
                return CompletableFuture.completedFuture(null);
            }

            int pages = (history.size() + 9) / 10;
            int shown = Math.min(page, pages);
            List<Punishment> entries = history.subList((shown - 1) * 10, Math.min(shown * 10, history.size()));
            Set<UUID> issuers = entries.stream().map(Punishment::issuer).filter(Objects::nonNull).collect(Collectors.toSet());

            return service.playerNames(issuers).thenAccept(names -> {
                reply(context.sender(), messages.getCommands().getHistoryHeader(),
                        Placeholder.unparsed("player", target.name()),
                        Placeholder.unparsed("page", Integer.toString(shown)),
                        Placeholder.unparsed("pages", Integer.toString(pages)));

                for (Punishment entry : entries) {
                    String issuer = entry.issuer() == null ? null : names.getOrDefault(entry.issuer(), entry.issuer().toString());
                    reply(context.sender(), entry.type() == PunishmentType.KICK ? messages.getCommands().getHistoryKick() : messages.getCommands().getHistoryEntry(),
                            messages.placeholders(entry, target.name(), issuer),
                            Placeholder.parsed("status", status(entry)));
                }
            });
        }));
    }

    private String status(Punishment punishment) {
        if (punishment.isRevoked()) return messages.getCommands().getStatusLifted();
        return punishment.isActive() ? messages.getCommands().getStatusActive() : messages.getCommands().getStatusExpired();
    }
}
