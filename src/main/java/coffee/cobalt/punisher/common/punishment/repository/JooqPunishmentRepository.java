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
import coffee.cobalt.punisher.common.storage.jooq.tables.records.CobaltPunisherPlayersRecord;
import coffee.cobalt.punisher.common.storage.jooq.tables.records.CobaltPunisherPunishmentsRecord;
import com.google.inject.Inject;
import org.jetbrains.annotations.Nullable;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.impl.DSL;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.UUID;

import static coffee.cobalt.punisher.common.storage.jooq.tables.CobaltPunisherPlayers.COBALT_PUNISHER_PLAYERS;
import static coffee.cobalt.punisher.common.storage.jooq.tables.CobaltPunisherPunishments.COBALT_PUNISHER_PUNISHMENTS;

public final class JooqPunishmentRepository implements PunishmentRepository {

    private final DSLContext dsl;

    @Inject
    public JooqPunishmentRepository(final DSLContext dsl) {
        this.dsl = dsl;
    }

    @Override
    public PunishmentRepository with(final DSLContext ctx) {
        return new JooqPunishmentRepository(ctx);
    }

    @Override
    public void insert(final Punishment punishment) {
        dsl.insertInto(COBALT_PUNISHER_PUNISHMENTS).set(toRecord(punishment)).execute();
    }

    @Override
    public int insertMissing(final Collection<Punishment> punishments) {
        return dsl.insertInto(COBALT_PUNISHER_PUNISHMENTS)
                .set(punishments.stream().map(JooqPunishmentRepository::toRecord).toList())
                .onDuplicateKeyIgnore()
                .execute();
    }

    @Override
    public Optional<Punishment> findActive(final UUID target, final PunishmentType type, final Instant now) {
        return dsl.selectFrom(COBALT_PUNISHER_PUNISHMENTS)
                .where(COBALT_PUNISHER_PUNISHMENTS.TARGET.eq(target)
                        .and(COBALT_PUNISHER_PUNISHMENTS.TYPE.eq(type.name()))
                        .and(inForce(now)))
                .orderBy(COBALT_PUNISHER_PUNISHMENTS.ISSUED_AT.desc())
                .limit(1)
                .fetchOptional()
                .map(JooqPunishmentRepository::toPunishment);
    }

    @Override
    public List<Punishment> findAllActive(final UUID target, final Instant now) {
        return dsl.selectFrom(COBALT_PUNISHER_PUNISHMENTS)
                .where(COBALT_PUNISHER_PUNISHMENTS.TARGET.eq(target).and(inForce(now)))
                .orderBy(COBALT_PUNISHER_PUNISHMENTS.ISSUED_AT.desc())
                .fetch(JooqPunishmentRepository::toPunishment);
    }

    @Override
    public List<Punishment> findHistory(final UUID target) {
        return dsl.selectFrom(COBALT_PUNISHER_PUNISHMENTS)
                .where(COBALT_PUNISHER_PUNISHMENTS.TARGET.eq(target))
                .orderBy(COBALT_PUNISHER_PUNISHMENTS.ISSUED_AT.desc())
                .fetch(JooqPunishmentRepository::toPunishment);
    }

    @Override
    public int countOffences(final UUID target, final PunishmentType type, final String reason) {
        return dsl.fetchCount(COBALT_PUNISHER_PUNISHMENTS, COBALT_PUNISHER_PUNISHMENTS.TARGET.eq(target)
                .and(COBALT_PUNISHER_PUNISHMENTS.TYPE.eq(type.name()))
                .and(DSL.lower(COBALT_PUNISHER_PUNISHMENTS.REASON).eq(reason.toLowerCase(Locale.ROOT)))
                .and(COBALT_PUNISHER_PUNISHMENTS.REVOKED_AT.isNull()));
    }

    @Override
    public Map<String, Integer> countByReason(final PunishmentType type) {
        return dsl.select(COBALT_PUNISHER_PUNISHMENTS.REASON, DSL.count())
                .from(COBALT_PUNISHER_PUNISHMENTS)
                .where(COBALT_PUNISHER_PUNISHMENTS.TYPE.eq(type.name()))
                .groupBy(COBALT_PUNISHER_PUNISHMENTS.REASON)
                .orderBy(DSL.count().desc(), COBALT_PUNISHER_PUNISHMENTS.REASON)
                .fetchMap(COBALT_PUNISHER_PUNISHMENTS.REASON, DSL.count());
    }

    @Override
    public int countActive(final PunishmentType type, final Instant now) {
        return dsl.fetchCount(COBALT_PUNISHER_PUNISHMENTS, COBALT_PUNISHER_PUNISHMENTS.TYPE.eq(type.name()).and(inForce(now)));
    }

    @Override
    public boolean revoke(final UUID target, final PunishmentType type, @Nullable final UUID revoker, final Instant revokedAt) {
        return dsl.update(COBALT_PUNISHER_PUNISHMENTS)
                .set(COBALT_PUNISHER_PUNISHMENTS.REVOKED_AT, revokedAt.toEpochMilli())
                .set(COBALT_PUNISHER_PUNISHMENTS.REVOKED_BY, revoker)
                .where(COBALT_PUNISHER_PUNISHMENTS.TARGET.eq(target)
                        .and(COBALT_PUNISHER_PUNISHMENTS.TYPE.eq(type.name()))
                        .and(inForce(revokedAt)))
                .execute() > 0;
    }

    @Override
    public void upsertPlayer(final UUID uuid, final String name, final Instant seenAt) {
        // Not onConflict().doUpdate(): for MYSQL jOOQ writes that with an alias that MariaDB rejects.
        int updated = dsl.update(COBALT_PUNISHER_PLAYERS)
                .set(COBALT_PUNISHER_PLAYERS.NAME, name)
                .set(COBALT_PUNISHER_PLAYERS.LAST_SEEN, seenAt.toEpochMilli())
                .where(COBALT_PUNISHER_PLAYERS.UUID.eq(uuid))
                .execute();

        if (updated == 0) {
            dsl.insertInto(COBALT_PUNISHER_PLAYERS)
                    .set(COBALT_PUNISHER_PLAYERS.UUID, uuid)
                    .set(COBALT_PUNISHER_PLAYERS.NAME, name)
                    .set(COBALT_PUNISHER_PLAYERS.LAST_SEEN, seenAt.toEpochMilli())
                    .onDuplicateKeyIgnore()
                    .execute();
        }
    }

    @Override
    public int insertMissingPlayers(final SequencedMap<KnownPlayer, Instant> lastSeen) {
        return dsl.insertInto(COBALT_PUNISHER_PLAYERS)
                .set(lastSeen.entrySet().stream()
                        .map(entry -> new CobaltPunisherPlayersRecord()
                                .setUuid(entry.getKey().uuid())
                                .setName(entry.getKey().name())
                                .setLastSeen(entry.getValue().toEpochMilli()))
                        .toList())
                .onDuplicateKeyIgnore()
                .execute();
    }

    @Override
    public Optional<KnownPlayer> findPlayer(final String name) {
        return dsl.selectFrom(COBALT_PUNISHER_PLAYERS)
                .where(DSL.lower(COBALT_PUNISHER_PLAYERS.NAME).eq(name.toLowerCase(Locale.ROOT)))
                .orderBy(COBALT_PUNISHER_PLAYERS.LAST_SEEN.desc())
                .limit(1)
                .fetchOptional(record -> new KnownPlayer(record.getUuid(), record.getName()));
    }

    @Override
    public Map<UUID, String> playerNames(final Collection<UUID> uuids) {
        if (uuids.isEmpty()) {
            return Map.of();
        }

        return dsl.select(COBALT_PUNISHER_PLAYERS.UUID, COBALT_PUNISHER_PLAYERS.NAME)
                .from(COBALT_PUNISHER_PLAYERS)
                .where(COBALT_PUNISHER_PLAYERS.UUID.in(uuids))
                .fetchMap(COBALT_PUNISHER_PLAYERS.UUID, COBALT_PUNISHER_PLAYERS.NAME);
    }

    private static Condition inForce(final Instant now) {
        return COBALT_PUNISHER_PUNISHMENTS.ONE_SHOT.eq(false)
                .and(COBALT_PUNISHER_PUNISHMENTS.REVOKED_AT.isNull())
                .and(COBALT_PUNISHER_PUNISHMENTS.EXPIRES_AT.isNull().or(COBALT_PUNISHER_PUNISHMENTS.EXPIRES_AT.gt(now.toEpochMilli())));
    }

    private static CobaltPunisherPunishmentsRecord toRecord(final Punishment punishment) {
        return new CobaltPunisherPunishmentsRecord()
                .setId(punishment.id())
                .setTarget(punishment.target())
                .setIssuer(punishment.issuer())
                .setType(punishment.type().name())
                .setOneShot(punishment.type().oneShot())
                .setReason(punishment.reason())
                .setServer(punishment.server())
                .setIssuedAt(punishment.issuedAt().toEpochMilli())
                .setExpiresAt(epochMilli(punishment.expiresAt()))
                .setRevokedAt(epochMilli(punishment.revokedAt()))
                .setRevokedBy(punishment.revokedBy());
    }

    private static Punishment toPunishment(final CobaltPunisherPunishmentsRecord record) {
        return new Punishment(
                record.getId(),
                record.getTarget(),
                record.getIssuer(),
                new PunishmentType(record.getType(), record.getOneShot()),
                record.getReason(),
                record.getServer(),
                Instant.ofEpochMilli(record.getIssuedAt()),
                instant(record.getExpiresAt()),
                instant(record.getRevokedAt()),
                record.getRevokedBy()
        );
    }

    private static @Nullable Long epochMilli(@Nullable final Instant instant) {
        return instant == null ? null : instant.toEpochMilli();
    }

    private static @Nullable Instant instant(@Nullable final Long epochMilli) {
        return epochMilli == null ? null : Instant.ofEpochMilli(epochMilli);
    }
}
