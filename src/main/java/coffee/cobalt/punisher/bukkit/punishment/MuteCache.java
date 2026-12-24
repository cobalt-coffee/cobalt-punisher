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
package coffee.cobalt.punisher.bukkit.punishment;

import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.redis.pubsub.impl.PunishmentNotificationPacket;
import com.google.inject.Singleton;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Singleton
public final class MuteCache {

    private final Map<UUID, CompletableFuture<Optional<PunishmentNotificationPacket>>> mutes = new ConcurrentHashMap<>();

    public CompletableFuture<Optional<PunishmentNotificationPacket>> loading(UUID player) {
        CompletableFuture<Optional<PunishmentNotificationPacket>> mute = new CompletableFuture<>();
        mutes.put(player, mute);
        return mute;
    }

    public void evict(UUID player) {
        mutes.remove(player);
    }

    public Optional<PunishmentNotificationPacket> get(UUID player) {
        CompletableFuture<Optional<PunishmentNotificationPacket>> mute = mutes.get(player);
        return mute == null ? Optional.empty() : mute.getNow(Optional.empty()).filter(packet -> packet.getPunishment().isActive());
    }

    public void update(PunishmentNotificationPacket packet) {
        Punishment punishment = packet.getPunishment();
        if (!PunishmentType.MUTE.equals(punishment.type())) return;

        mutes.computeIfPresent(punishment.target(), (player, current) -> CompletableFuture.completedFuture(punishment.isRevoked() ? Optional.empty() : Optional.of(packet)));
    }
}
