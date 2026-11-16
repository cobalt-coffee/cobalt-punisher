package coffee.cobalt.punisher.velocity.command.impl;

import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.common.config.impl.MessagesConfig;
import coffee.cobalt.punisher.common.config.impl.TemplatesConfig;
import coffee.cobalt.punisher.common.punishment.PunishmentService;
import coffee.cobalt.punisher.velocity.command.PunishmentBaseCommand;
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
    public CheckPunishmentCommand(VelocityCommandManager<CommandSource> manager, ProxyServer proxy, PunishmentService service, MessagesConfig messages, TemplatesConfig templates) {
        super(manager, proxy, service, messages, templates);
    }

    @Override
    public void register() {
        manager.command(builder("checkpunishment")
                .handler(this::check));
    }

    private void check(CommandContext<CommandSource> context) {
        withPlayer(context, target -> service.activePunishments(target.uuid()).thenCompose(active -> {
            if (active.isEmpty()) {
                reply(context.sender(), messages.getCommands().getCheckNone(), Placeholder.unparsed("player", target.name()));
                return CompletableFuture.completedFuture(null);
            }

            return service.playerNames(active.stream().map(Punishment::issuer).filter(Objects::nonNull).collect(Collectors.toSet())).thenAccept(names -> {
                reply(context.sender(), messages.getCommands().getCheckHeader(), Placeholder.unparsed("player", target.name()));
                for (Punishment punishment : active) {
                    String issuer = punishment.issuer() == null ? null : names.getOrDefault(punishment.issuer(), punishment.issuer().toString());
                    reply(context.sender(), messages.getCommands().getCheckEntry(), messages.placeholders(punishment, target.name(), issuer));
                }
            });
        }));
    }
}
