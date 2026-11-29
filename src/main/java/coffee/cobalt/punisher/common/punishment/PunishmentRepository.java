package coffee.cobalt.punisher.common.punishment;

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
import java.util.UUID;

public interface PunishmentRepository {

    PunishmentRepository with(DSLContext ctx);

    void insert(Punishment punishment);

    Optional<Punishment> findActive(UUID target, PunishmentType type, Instant now);

    List<Punishment> findAllActive(UUID target, Instant now);

    List<Punishment> findHistory(UUID target);

    int countOffences(UUID target, PunishmentType type, String reason);

    Map<String, Integer> countByReason(PunishmentType type);

    int countActive(PunishmentType type, Instant now);

    @CanIgnoreReturnValue
    boolean revoke(UUID target, PunishmentType type, @Nullable UUID revoker, Instant revokedAt);

    void upsertPlayer(UUID uuid, String name, Instant seenAt);

    Optional<KnownPlayer> findPlayer(String name);

    Map<UUID, String> playerNames(Collection<UUID> uuids);
}
