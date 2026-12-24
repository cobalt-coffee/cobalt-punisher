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
package coffee.cobalt.punisher.bukkit.listener;

import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.bukkit.punishment.MuteCache;
import coffee.cobalt.punisher.common.punishment.PunishmentService;
import coffee.cobalt.punisher.common.redis.pubsub.impl.PunishmentNotificationPacket;
import com.google.inject.Inject;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class AsyncPlayerPreLoginListener implements Listener {

    private static final Logger LOGGER = LoggerFactory.getLogger(AsyncPlayerPreLoginListener.class);

    private final PunishmentService service;
    private final MuteCache mutes;

    public CompletableFuture<Void> load(UUID player) {
        CompletableFuture<Optional<PunishmentNotificationPacket>> mute = mutes.loading(player);

        return service.describeActive(player, PunishmentType.MUTE)
                .exceptionally(failure -> {
                    LOGGER.error("Could not load the mute of {}, letting them chat until they rejoin", player, failure);
                    return Optional.empty();
                })
                .thenAccept(mute::complete);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) return;

        load(event.getUniqueId()).join();
    }
}
