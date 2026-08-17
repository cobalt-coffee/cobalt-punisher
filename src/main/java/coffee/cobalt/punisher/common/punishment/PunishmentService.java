package coffee.cobalt.punisher.common.punishment;

import coffee.cobalt.punisher.api.punishment.PunishResult;
import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.config.impl.PunisherConfig;
import coffee.cobalt.punisher.common.storage.DatabaseExecutor;
import coffee.cobalt.punisher.common.storage.TransactionalOrchestrator;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

@Singleton
public class PunishmentService {

    private final PunishmentRepository punishments;
    private final PunisherConfig config;
    private final ExecutorService executor;
    private final TransactionalOrchestrator orchestrator;

    @Inject
    public PunishmentService(PunishmentRepository punishments, PunisherConfig config, @DatabaseExecutor ExecutorService executor, TransactionalOrchestrator orchestrator) {
        this.punishments = punishments;
        this.config = config;
        this.executor = executor;
        this.orchestrator = orchestrator;
    }

    /**
     * Some informations which mighjt be important here;
     * If a punishment is from a issuer which is equal to null, it just means that the punishment was issued by the console.
     * If the duration of a punishment is null, it's simply permanent.
     */
    public CompletableFuture<PunishResult> punish(UUID target, @Nullable UUID issuer, PunishmentType type, String reason, @Nullable Duration duration) {
        return async(() -> orchestrator.orchestrateTransactionally(tx -> {
            PunishmentRepository repository = punishments.with(tx);
            Instant now = Instant.now();

            Punishment active = repository.findActive(target, type, now).orElse(null);
            if (active != null) {
                return PunishResult.alreadyPunished(active);
            }

            Punishment punishment = new Punishment(
                    newId(),
                    target,
                    issuer,
                    type,
                    reason,
                    config.getServerName(),
                    now,
                    duration == null ? null : now.plus(duration),
                    null,
                    null
            );

            repository.insert(punishment);
            return PunishResult.issued(punishment);
        }));
    }

    /**
     * Lifts the punishment of that type currently in force, i.e. the unban and unmute path.
     *
     * @return whether there was anything to lift
     */
    public CompletableFuture<Boolean> revoke(UUID target, PunishmentType type, @Nullable UUID revoker) {
        return async(() -> punishments.revoke(target, type, revoker, Instant.now()));
    }

    public CompletableFuture<Optional<Punishment>> activePunishment(UUID target, PunishmentType type) {
        return async(() -> punishments.findActive(target, type, Instant.now()));
    }

    public CompletableFuture<List<Punishment>> activePunishments(UUID target) {
        return async(() -> punishments.findAllActive(target, Instant.now()));
    }

    public CompletableFuture<List<Punishment>> history(UUID target) {
        return async(() -> punishments.findHistory(target));
    }

    private static long newId() {
        return (Instant.now().toEpochMilli() << 20) | ThreadLocalRandom.current().nextLong(1L << 20);
    }

    private <T> CompletableFuture<T> async(Supplier<T> query) {
        return CompletableFuture.supplyAsync(query, executor);
    }
}
