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
import coffee.cobalt.punisher.api.punishment.Punishment;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.slf4j.Logger;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public final class PunishmentsCommand implements BasicCommand {

    private final Logger logger;

    @Override
    public void execute(final CommandSourceStack source, final String[] args) {
        CommandSender sender = source.getSender();
        if (args.length != 1) {
            sender.sendMessage(Component.text("Usage: /punishments <player>", NamedTextColor.RED));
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
                sender.sendMessage(Component.text("Lookup failed, see the console", NamedTextColor.RED));
                return;
            }

            sender.sendMessage(reply);
        });
    }

    @Override
    public String permission() {
        return "cobaltpunisher.history";
    }

    private static Component describe(final String name, final List<Punishment> punishments) {
        if (punishments.isEmpty()) {
            return Component.text(name + " has no active punishments", NamedTextColor.GREEN);
        }

        return Component.text(name + ":\n" + punishments.stream()
                .map(punishment -> punishment.type() + " for " + punishment.reason() + (punishment.isPermanent() ? ", permanent" : " until " + punishment.expiresAt()))
                .collect(Collectors.joining("\n")));
    }
}
