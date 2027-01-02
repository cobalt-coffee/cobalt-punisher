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
package coffee.cobalt.punisher.common.punishment.repository;

import coffee.cobalt.punisher.api.player.KnownPlayer;
import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import org.jetbrains.annotations.Nullable;
import org.jooq.DSLContext;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.UUID;

public interface PunishmentRepository {

    PunishmentRepository with(DSLContext ctx);

    void insert(Punishment punishment);

    /**
     * @return how many were stored, leaving out those whose id already exists
     */
    int insertMissing(Collection<Punishment> punishments);

    Optional<Punishment> findActive(UUID target, PunishmentType type, Instant now);

    List<Punishment> findAllActive(UUID target, Instant now);

    List<Punishment> findHistory(UUID target);

    int countOffences(UUID target, PunishmentType type, String reason);

    Map<String, Integer> countByReason(PunishmentType type);

    int countActive(PunishmentType type, Instant now);

    @CanIgnoreReturnValue
    boolean revoke(UUID target, PunishmentType type, @Nullable UUID revoker, Instant revokedAt);

    void upsertPlayer(UUID uuid, String name, Instant seenAt);

    /**
     * The first entry wins when a player is in there more than once.
     *
     * @param lastSeen players and when they were last seen
     * @return how many were stored, leaving out players who are already known
     */
    int insertMissingPlayers(SequencedMap<KnownPlayer, Instant> lastSeen);

    Optional<KnownPlayer> findPlayer(String name);

    Map<UUID, String> playerNames(Collection<UUID> uuids);
}
