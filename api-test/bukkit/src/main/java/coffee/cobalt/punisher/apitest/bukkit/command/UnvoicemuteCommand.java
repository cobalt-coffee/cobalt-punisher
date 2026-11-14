package coffee.cobalt.punisher.apitest.bukkit.command;

import coffee.cobalt.punisher.api.CobaltPunisherApi;
import coffee.cobalt.punisher.apitest.bukkit.punishment.VoiceMutePunishment;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RequiredArgsConstructor
public final class UnvoicemuteCommand implements BasicCommand {

    private static final Logger LOGGER = LoggerFactory.getLogger(UnvoicemuteCommand.class);

    private final VoiceMutePunishment voiceMute;

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length != 1) {
            sender.sendMessage(Component.text("Usage: /unvoicemute <player>", NamedTextColor.RED));
            return;
        }

        UUID revoker = sender instanceof Player player ? player.getUniqueId() : null;
        CobaltPunisherApi.get().findPlayer(args[0]).thenCompose(found -> {
            if (found.isEmpty()) {
                sender.sendMessage(Component.text(args[0] + " never joined the network", NamedTextColor.RED));
                return CompletableFuture.<Void>completedFuture(null);
            }

            return voiceMute.revoke(found.get().uuid(), revoker).thenAccept(lifted -> {
                if (lifted.isEmpty()) {
                    sender.sendMessage(Component.text(found.get().name() + " is not voice muted", NamedTextColor.RED));
                }
            });
        }).exceptionally(failure -> {
            LOGGER.error("Could not lift the voice mute of {}", args[0], failure);
            sender.sendMessage(Component.text("Lifting the voice mute failed, see the console", NamedTextColor.RED));
            return null;
        });
    }

    @Override
    public String permission() {
        return "cobaltpunisher.unvoicemute";
    }
}
