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
package coffee.cobalt.punisher.api.punishment;

import coffee.cobalt.punisher.api.CobaltPunisherApi;
import coffee.cobalt.punisher.api.event.PunishmentIssuedEvent;
import coffee.cobalt.punisher.api.event.PunishmentResyncEvent;
import coffee.cobalt.punisher.api.event.PunishmentRevokedEvent;
import coffee.cobalt.punisher.api.event.Subscribe;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Everything about a plugin's own kind of punishment in one class: extend it, enforce it with
 * {@link #isPunished(UUID)}, and pass an instance to {@code CobaltPunisherApi.get().events().register(...)}.
 * The subclass can declare its own {@link Subscribe} methods and implement whatever its enforcement
 * needs, such as another plugin's listener interface.
 * <p>
 * CobaltPunisher stores, escalates and announces it as it does any {@link PunishmentType}.
 * {@code templates.yml} is per server, so each server that calls {@link #punish} needs entries with
 * {@code types: [THE_NAME]}.
 */
public abstract class CustomPunishment {

    private static final Logger LOGGER = LoggerFactory.getLogger(CustomPunishment.class);

    private final PunishmentType type;
    private final Map<UUID, CompletableFuture<Optional<Punishment>>> punishments = new ConcurrentHashMap<>();

    /**
     * @param name 1 to 16 characters of {@code A-Z}, {@code 0-9} and {@code _}
     * @throws IllegalArgumentException if the name is not valid
     */
    protected CustomPunishment(String name) {
        this(new PunishmentType(name));
    }

    /**
     * Pass {@code new PunishmentType(name, true)} for a one-shot punishment. Enforce it in
     * {@link #onIssued}, because {@link #isPunished(UUID)} is always false for it.
     */
    protected CustomPunishment(PunishmentType type) {
        this.type = type;
    }

    /**
     * Runs once on every server for each punishment of this type issued on the network, on
     * CobaltPunisher's database or Redis thread. {@link #isPunished(UUID)} already sees it.
     */
    protected void onIssued(PunishmentIssuedEvent event) {
    }

    /**
     * Runs once on every server for each punishment of this type lifted by hand, on CobaltPunisher's
     * database or Redis thread. A punishment that runs out on its own doesn't call this.
     */
    protected void onRevoked(PunishmentRevokedEvent event) {
    }

    public final PunishmentType type() {
        return type;
    }

    /**
     * Never blocks, so it is safe on the main thread and in packet handlers. The first call for a
     * player starts a database lookup and answers false until it finishes. Ask
     * {@link CobaltPunisherApi#activePunishment} when you need the exact state.
     */
    public final boolean isPunished(UUID target) {
        CompletableFuture<Optional<Punishment>> punishment = punishments.computeIfAbsent(target, player -> CobaltPunisherApi.get().activePunishment(player, type));
        if (punishment.isCompletedExceptionally()) {
            punishments.remove(target, punishment);
            LOGGER.error("Could not load the {} of {}", type, target, punishment.exceptionNow());
            return false;
        }

        return punishment.getNow(Optional.empty()).filter(Punishment::isActive).isPresent();
    }

    /**
     * @see CobaltPunisherApi#punish
     */
    public final CompletableFuture<PunishResult> punish(UUID target, @Nullable UUID issuer, String reason) {
        return CobaltPunisherApi.get().punish(target, issuer, type, reason);
    }

    /**
     * @see CobaltPunisherApi#revoke
     */
    public final CompletableFuture<Optional<Punishment>> revoke(UUID target, @Nullable UUID revoker) {
        return CobaltPunisherApi.get().revoke(target, type, revoker);
    }

    /**
     * @see CobaltPunisherApi#reasons
     */
    public final List<String> reasons() {
        return CobaltPunisherApi.get().reasons(type);
    }

    @Subscribe
    private void issued(PunishmentIssuedEvent event) {
        if (!type.equals(event.getPunishment().type())) return;

        store(event.getPunishment().target(), Optional.of(event.getPunishment()));
        onIssued(event);
    }

    @Subscribe
    private void revoked(PunishmentRevokedEvent event) {
        if (!type.equals(event.getPunishment().type())) return;

        store(event.getPunishment().target(), Optional.empty());
        onRevoked(event);
    }

    @Subscribe
    private void resync(PunishmentResyncEvent event) {
        punishments.clear();
    }

    private void store(UUID target, Optional<Punishment> punishment) {
        punishments.computeIfPresent(target, (player, current) -> CompletableFuture.completedFuture(punishment));
    }
}
