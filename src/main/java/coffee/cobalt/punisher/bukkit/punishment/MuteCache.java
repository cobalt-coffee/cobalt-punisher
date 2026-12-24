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
import coffee.cobalt.punisher.common.punishment.PunishmentService;
import coffee.cobalt.punisher.common.redis.pubsub.impl.PunishmentNotificationPacket;
import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class MuteCache {

    private static final Logger LOGGER = LoggerFactory.getLogger(MuteCache.class);

    private final Provider<PunishmentService> service;
    private final Map<UUID, Entry> mutes = new ConcurrentHashMap<>();

    public CompletableFuture<Void> arrive(UUID player) {
        return lookUp(player, mutes.compute(player, (id, known) -> new Entry(known == null ? null : known.mute(), System.currentTimeMillis())));
    }

    public void refresh(UUID player) {
        lookUp(player, mutes.computeIfAbsent(player, id -> new Entry(null, 0L)));
    }

    public void leave(UUID player, long joined) {
        mutes.computeIfPresent(player, (id, entry) -> entry.arrived() > joined ? entry : null);
    }

    public Optional<PunishmentNotificationPacket> get(UUID player) {
        return Optional.ofNullable(mutes.get(player)).map(Entry::mute).filter(packet -> packet.getPunishment().isActive());
    }

    public void update(PunishmentNotificationPacket packet) {
        Punishment punishment = packet.getPunishment();
        if (!PunishmentType.MUTE.equals(punishment.type())) return;

        mutes.computeIfPresent(punishment.target(), (id, entry) -> new Entry(punishment.isRevoked() ? null : packet, entry.arrived()));
    }

    private CompletableFuture<Void> lookUp(UUID player, Entry before) {
        return service.get().describeActive(player, PunishmentType.MUTE)
                // A different entry means an update overtook the lookup, and the update is newer : )
                .thenAccept(mute -> mutes.computeIfPresent(player, (id, entry) -> entry == before ? new Entry(mute.orElse(null), entry.arrived()) : entry))
                .exceptionally(failure -> {
                    LOGGER.error("Could not load the mute of {}, they can chat unless a mute was already known", player, failure);
                    return null;
                });
    }

    private record Entry(@Nullable PunishmentNotificationPacket mute, long arrived) {}
}
