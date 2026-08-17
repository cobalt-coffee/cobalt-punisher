package coffee.cobalt.punisher.common.punishment;

import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.storage.jooq.tables.records.PunishmentsRecord;
import com.google.inject.Inject;
import org.jetbrains.annotations.Nullable;
import org.jooq.Condition;
import org.jooq.DSLContext;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static coffee.cobalt.punisher.common.storage.jooq.tables.Punishments.PUNISHMENTS;

public final class JooqPunishmentRepository implements PunishmentRepository {

    private final DSLContext dsl;

    @Inject
    public JooqPunishmentRepository(DSLContext dsl) {
        this.dsl = dsl;
    }

    @Override
    public PunishmentRepository with(DSLContext ctx) {
        return new JooqPunishmentRepository(ctx);
    }

    @Override
    public void insert(Punishment punishment) {
        dsl.insertInto(PUNISHMENTS)
                .set(PUNISHMENTS.ID, punishment.id())
                .set(PUNISHMENTS.TARGET, punishment.target())
                .set(PUNISHMENTS.ISSUER, punishment.issuer())
                .set(PUNISHMENTS.TYPE, punishment.type().name())
                .set(PUNISHMENTS.REASON, punishment.reason())
                .set(PUNISHMENTS.SERVER, punishment.server())
                .set(PUNISHMENTS.ISSUED_AT, punishment.issuedAt().toEpochMilli())
                .set(PUNISHMENTS.EXPIRES_AT, epochMilli(punishment.expiresAt()))
                .set(PUNISHMENTS.REVOKED_AT, epochMilli(punishment.revokedAt()))
                .set(PUNISHMENTS.REVOKED_BY, punishment.revokedBy())
                .execute();
    }

    @Override
    public Optional<Punishment> findActive(UUID target, PunishmentType type, Instant now) {
        return dsl.selectFrom(PUNISHMENTS)
                .where(PUNISHMENTS.TARGET.eq(target)
                        .and(PUNISHMENTS.TYPE.eq(type.name()))
                        .and(inForce(now)))
                .orderBy(PUNISHMENTS.ISSUED_AT.desc())
                .limit(1)
                .fetchOptional()
                .map(JooqPunishmentRepository::toPunishment);
    }

    @Override
    public List<Punishment> findAllActive(UUID target, Instant now) {
        return dsl.selectFrom(PUNISHMENTS)
                .where(PUNISHMENTS.TARGET.eq(target).and(inForce(now)))
                .orderBy(PUNISHMENTS.ISSUED_AT.desc())
                .fetch(JooqPunishmentRepository::toPunishment);
    }

    @Override
    public List<Punishment> findHistory(UUID target) {
        return dsl.selectFrom(PUNISHMENTS)
                .where(PUNISHMENTS.TARGET.eq(target))
                .orderBy(PUNISHMENTS.ISSUED_AT.desc())
                .fetch(JooqPunishmentRepository::toPunishment);
    }

    @Override
    public boolean revoke(UUID target, PunishmentType type, @Nullable UUID revoker, Instant revokedAt) {
        return dsl.update(PUNISHMENTS)
                .set(PUNISHMENTS.REVOKED_AT, revokedAt.toEpochMilli())
                .set(PUNISHMENTS.REVOKED_BY, revoker)
                .where(PUNISHMENTS.TARGET.eq(target)
                        .and(PUNISHMENTS.TYPE.eq(type.name()))
                        .and(inForce(revokedAt)))
                .execute() > 0;
    }

    private static Condition inForce(Instant now) {
        return PUNISHMENTS.TYPE.ne(PunishmentType.KICK.name())
                .and(PUNISHMENTS.REVOKED_AT.isNull())
                .and(PUNISHMENTS.EXPIRES_AT.isNull().or(PUNISHMENTS.EXPIRES_AT.gt(now.toEpochMilli())));
    }

    private static Punishment toPunishment(PunishmentsRecord record) {
        return new Punishment(
                record.getId(),
                record.getTarget(),
                record.getIssuer(),
                PunishmentType.valueOf(record.getType()),
                record.getReason(),
                record.getServer(),
                Instant.ofEpochMilli(record.getIssuedAt()),
                instant(record.getExpiresAt()),
                instant(record.getRevokedAt()),
                record.getRevokedBy()
        );
    }

    private static @Nullable Long epochMilli(@Nullable Instant instant) {
        return instant == null ? null : instant.toEpochMilli();
    }

    private static @Nullable Instant instant(@Nullable Long epochMilli) {
        return epochMilli == null ? null : Instant.ofEpochMilli(epochMilli);
    }
}
