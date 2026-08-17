package coffee.cobalt.punisher.common.punishment;

import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import org.jetbrains.annotations.Nullable;
import org.jooq.DSLContext;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PunishmentRepository {

    PunishmentRepository with(DSLContext ctx);

    void insert(Punishment punishment);

    Optional<Punishment> findActive(UUID target, PunishmentType type, Instant now);

    List<Punishment> findAllActive(UUID target, Instant now);

    List<Punishment> findHistory(UUID target);

    boolean revoke(UUID target, PunishmentType type, @Nullable UUID revoker, Instant revokedAt);
}
