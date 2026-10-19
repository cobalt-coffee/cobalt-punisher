package coffee.cobalt.punisher.apitest.velocity.command;

import coffee.cobalt.punisher.api.CobaltPunisherApi;
import coffee.cobalt.punisher.api.punishment.Punishment;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.slf4j.Logger;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public final class PunishmentsCommand implements SimpleCommand {

    private final Logger logger;

    @Override
    public void execute(Invocation invocation) {
        CommandSource source = invocation.source();
        String[] args = invocation.arguments();
        if (args.length != 1) {
            source.sendMessage(Component.text("Usage: /punishments <player>", NamedTextColor.RED));
            return;
        }

        CobaltPunisherApi api = CobaltPunisherApi.get();
        api.findPlayer(args[0]).thenCompose(found -> {
            if (found.isEmpty()) {
                return CompletableFuture.completedFuture(Component.text(args[0] + " never joined the network", NamedTextColor.RED));
            }
            return api.activePunishments(found.get().uuid()).thenApply(punishments -> describe(found.get().name(), punishments));
        }).whenComplete((reply, failure) -> {
            if (failure != null) {
                logger.error("Could not look up the punishments of {}", args[0], failure);
                source.sendMessage(Component.text("Lookup failed, see the console", NamedTextColor.RED));
                return;
            }

            source.sendMessage(reply);
        });
    }

    @Override
    public boolean hasPermission(Invocation invocation) {
        return invocation.source().hasPermission("cobaltpunisher.history");
    }

    private static Component describe(String name, List<Punishment> punishments) {
        if (punishments.isEmpty()) {
            return Component.text(name + " has no active punishments", NamedTextColor.GREEN);
        }

        return Component.text(name + ":\n" + punishments.stream()
                .map(punishment -> punishment.type() + " for " + punishment.reason() + (punishment.isPermanent() ? ", permanent" : " until " + punishment.expiresAt()))
                .collect(Collectors.joining("\n")));
    }
}
