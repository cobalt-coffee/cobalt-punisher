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
package coffee.cobalt.punisher.common.punishment.service;

import coffee.cobalt.punisher.api.CobaltPunisherApi;
import coffee.cobalt.punisher.api.event.EventBus;
import coffee.cobalt.punisher.api.event.EventCancelledException;
import coffee.cobalt.punisher.api.event.PrePunishmentEvent;
import coffee.cobalt.punisher.api.event.PrePunishmentRevokeEvent;
import coffee.cobalt.punisher.api.player.KnownPlayer;
import coffee.cobalt.punisher.api.punishment.PunishResult;
import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.config.impl.PunisherConfig;
import coffee.cobalt.punisher.common.config.impl.TemplatesConfig;
import coffee.cobalt.punisher.common.punishment.repository.PunishmentRepository;
import coffee.cobalt.punisher.common.redis.pubsub.packet.PunishmentNotificationPacket;
import coffee.cobalt.punisher.common.storage.DatabaseExecutor;
import coffee.cobalt.punisher.common.storage.TransactionalOrchestrator;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

@Singleton
@Slf4j
public class PunishmentService implements CobaltPunisherApi {

    private final PunishmentRepository punishments;
    private final PunisherConfig config;
    private final ConfigStore configs;
    private final ExecutorService executor;
    private final TransactionalOrchestrator orchestrator;
    private final PunishmentAnnouncer announcer;
    private final EventBus events;

    @Inject
    public PunishmentService(final PunishmentRepository punishments, final PunisherConfig config, final ConfigStore configs, @DatabaseExecutor final ExecutorService executor, final TransactionalOrchestrator orchestrator, final PunishmentAnnouncer announcer, final EventBus events) {
        this.punishments = punishments;
        this.config = config;
        this.configs = configs;
        this.executor = executor;
        this.orchestrator = orchestrator;
        this.announcer = announcer;
        this.events = events;
    }

    @Override
    public CompletableFuture<PunishResult> punish(final UUID target, @Nullable final UUID issuer, final PunishmentType type, final String reason) {
        TemplatesConfig templates = configs.get(TemplatesConfig.class);
        String name = templates.find(type, reason).orElseThrow(() -> new IllegalArgumentException("templates.yml has no " + type + " reason called " + reason));
        TemplatesConfig.Template template = templates.getTemplates().get(name);
        if (!type.oneShot() && template.getDurations().isEmpty()) {
            throw new IllegalArgumentException("templates.yml: " + name + " has no durations, " + type + " needs at least one");
        }

        return async(() -> {
            PrePunishmentEvent event = new PrePunishmentEvent(target, issuer, type, name);
            events.post(event);
            if (event.isCancelled()) {
                throw new EventCancelledException("A listener cancelled the " + type + " of " + target);
            }

            PunishResult result = orchestrator.orchestrateTransactionally(tx -> {
                PunishmentRepository repository = punishments.with(tx);
                // The database and Redis carry milliseconds, so anything finer would make this differ from what comes back.
                Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);

                Punishment active = type.oneShot() ? null : repository.findActive(target, type, now).orElse(null);
                if (active != null) {
                    return PunishResult.alreadyPunished(active);
                }

                Duration duration = type.oneShot() ? null : template.duration(repository.countOffences(target, type, name));

                Punishment punishment = new Punishment(
                        newId(),
                        target,
                        issuer,
                        type,
                        name,
                        config.getServerName(),
                        now,
                        duration == null ? null : now.plus(duration),
                        null,
                        null
                );

                repository.insert(punishment);
                return PunishResult.issued(punishment);
            });

            if (result.status() == PunishResult.Status.ISSUED) {
                announcer.announce(describeNow(result.punishment()));
            }

            return result;
        });
    }

    @Override
    public CompletableFuture<Optional<Punishment>> revoke(final UUID target, final PunishmentType type, @Nullable final UUID revoker) {
        return async(() -> {
            PrePunishmentRevokeEvent event = new PrePunishmentRevokeEvent(target, revoker, type);
            events.post(event);
            if (event.isCancelled()) {
                throw new EventCancelledException("A listener cancelled lifting the " + type + " of " + target);
            }

            Optional<Punishment> revoked = orchestrator.orchestrateTransactionally(tx -> {
                PunishmentRepository repository = punishments.with(tx);
                Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);

                return repository.findActive(target, type, now).map(active -> {
                    repository.revoke(target, type, revoker, now);
                    return new Punishment(
                            active.id(),
                            active.target(),
                            active.issuer(),
                            active.type(),
                            active.reason(),
                            active.server(),
                            active.issuedAt(),
                            active.expiresAt(),
                            now,
                            revoker
                    );
                });
            });

            revoked.map(this::describeNow).ifPresent(announcer::announce);
            return revoked;
        });
    }

    @Override
    public CompletableFuture<Optional<Punishment>> activePunishment(final UUID target, final PunishmentType type) {
        return async(() -> punishments.findActive(target, type, Instant.now()));
    }

    @Override
    public CompletableFuture<List<Punishment>> activePunishments(final UUID target) {
        return async(() -> punishments.findAllActive(target, Instant.now()));
    }

    @Override
    public CompletableFuture<List<Punishment>> history(final UUID target) {
        return async(() -> punishments.findHistory(target));
    }

    public CompletableFuture<Map<String, Integer>> countByReason(final PunishmentType type) {
        return async(() -> punishments.countByReason(type));
    }

    public CompletableFuture<Integer> countActive(final PunishmentType type) {
        return async(() -> punishments.countActive(type, Instant.now()));
    }

    public CompletableFuture<PunishmentNotificationPacket> describe(final Punishment punishment) {
        return async(() -> describeNow(punishment));
    }

    public CompletableFuture<Optional<PunishmentNotificationPacket>> describeActive(final UUID target, final PunishmentType type) {
        return async(() -> punishments.findActive(target, type, Instant.now()).map(this::describeNow));
    }

    @CanIgnoreReturnValue
    public CompletableFuture<Void> recordPlayer(final UUID uuid, final String name) {
        return CompletableFuture.runAsync(() -> punishments.upsertPlayer(uuid, name, Instant.now()), executor)
                .exceptionally(failure -> {
                    log.error("Could not remember that {} is now called {}", uuid, name, failure);
                    return null;
                });
    }

    @Override
    public CompletableFuture<Optional<KnownPlayer>> findPlayer(final String name) {
        return async(() -> punishments.findPlayer(name));
    }

    @Override
    public CompletableFuture<Map<UUID, String>> playerNames(final Collection<UUID> uuids) {
        return async(() -> punishments.playerNames(uuids));
    }

    @Override
    public List<String> reasons(final PunishmentType type) {
        return configs.get(TemplatesConfig.class).reasons(type);
    }

    @Override
    public EventBus events() {
        return events;
    }

    private PunishmentNotificationPacket describeNow(final Punishment punishment) {
        UUID actor = punishment.isRevoked() ? punishment.revokedBy() : punishment.issuer();
        Map<UUID, String> names = Map.of();
        try {
            names = punishments.playerNames(actor == null ? List.of(punishment.target()) : List.of(punishment.target(), actor));
        } catch (RuntimeException exception) {
            log.error("Could not look up the names for {} {}, showing UUIDs instead", punishment.type(), punishment.id(), exception);
        }

        return new PunishmentNotificationPacket(
                punishment,
                names.getOrDefault(punishment.target(), punishment.target().toString()),
                actor == null ? null : names.getOrDefault(actor, actor.toString()),
                config.isBroadcastPunishments()
        );
    }

    private static long newId() {
        return (Instant.now().toEpochMilli() << 20) | ThreadLocalRandom.current().nextLong(1L << 20);
    }

    private <T> CompletableFuture<T> async(final Supplier<T> query) {
        return CompletableFuture.supplyAsync(query, executor);
    }
}
