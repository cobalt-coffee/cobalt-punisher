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
package coffee.cobalt.punisher.apitest.bukkit.command;

import coffee.cobalt.punisher.api.CobaltPunisherApi;
import coffee.cobalt.punisher.api.punishment.PunishResult;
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

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RequiredArgsConstructor
public final class VoicemuteCommand implements BasicCommand {

    private static final Logger LOGGER = LoggerFactory.getLogger(VoicemuteCommand.class);

    private final VoiceMutePunishment voiceMute;

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /voicemute <player> <reason>", NamedTextColor.RED));
            return;
        }

        String reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        List<String> reasons = voiceMute.reasons();
        if (reasons.stream().noneMatch(reason::equalsIgnoreCase)) {
            sender.sendMessage(Component.text("Unknown reason, use one of: " + String.join(", ", reasons), NamedTextColor.RED));
            return;
        }

        UUID issuer = sender instanceof Player player ? player.getUniqueId() : null;
        CobaltPunisherApi.get().findPlayer(args[0]).thenCompose(found -> {
            if (found.isEmpty()) {
                sender.sendMessage(Component.text(args[0] + " never joined the network", NamedTextColor.RED));
                return CompletableFuture.<Void>completedFuture(null);
            }

            return voiceMute.punish(found.get().uuid(), issuer, reason).thenAccept(result -> {
                if (result.status() == PunishResult.Status.ALREADY_PUNISHED) {
                    sender.sendMessage(Component.text(found.get().name() + " is already voice muted", NamedTextColor.RED));
                }
            });
        }).exceptionally(failure -> {
            LOGGER.error("Could not voice mute {}", args[0], failure);
            sender.sendMessage(Component.text("Voice mute failed, see the console", NamedTextColor.RED));
            return null;
        });
    }

    @Override
    public String permission() {
        return "cobaltpunisher.voicemute";
    }
}
