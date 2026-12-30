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
package coffee.cobalt.punisher.api;

import coffee.cobalt.punisher.api.event.EventBus;
import coffee.cobalt.punisher.api.event.EventCancelledException;
import coffee.cobalt.punisher.api.event.PrePunishmentEvent;
import coffee.cobalt.punisher.api.event.PrePunishmentRevokeEvent;
import coffee.cobalt.punisher.api.player.KnownPlayer;
import coffee.cobalt.punisher.api.punishment.PunishResult;
import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * This API works the same from Paper and Velocity plugins. Punishments are stored in the database the whole
 * network shares, so a ban issued here applies on every server, and every server fires the issued
 * or revoked event for it.
 * <p>
 * The futures complete on CobaltPunisher's database threads. Never {@code join()} one on the main
 * thread, and switch to your server's scheduler before touching game state.
 * <p>
 * A punishment is in force when {@link Punishment#isActive()} says so: it was not lifted, has not
 * run out, and its type is not {@linkplain PunishmentType#oneShot() one-shot}. One-shot punishments such
 * as kicks are only kept for the history.
 */
public interface CobaltPunisherApi {

    /**
     * Declare a dependency on CobaltPunisher so it is enabled before you call this.
     *
     * @throws IllegalStateException if CobaltPunisher is not enabled
     */
    static CobaltPunisherApi get() {
        CobaltPunisherApi api = Holder.instance;
        if (api == null) {
            throw new IllegalStateException("CobaltPunisher is not enabled");
        }
        return api;
    }

    @ApiStatus.Internal
    static void register(final CobaltPunisherApi api) {
        Holder.instance = api;
    }

    @ApiStatus.Internal
    static void unregister() {
        Holder.instance = null;
    }

    /**
     * The duration comes from the reason's template in {@code templates.yml}. A first offence gets
     * the first duration listed there, a second offence the second, and the last one repeats after
     * that. Earlier punishments that were lifted don't count as offences. Kicks and other
     * {@linkplain PunishmentType#oneShot() one-shot} types have no duration.
     * The proxy disconnects banned and kicked players, so you don't have to. A plugin's own
     * {@link PunishmentType} is stored and announced the same way, but that plugin enforces it.
     * <p>
     * If a listener cancels the {@link PrePunishmentEvent}, nothing is stored and the future fails
     * with an {@link EventCancelledException} as the cause.
     *
     * @param issuer the staff member, or null for console
     * @param reason one of {@link #reasons(PunishmentType)}, matched case-insensitively. The
     *               punishment stores the spelling from the config.
     * @return {@code ISSUED} with the new punishment, or {@code ALREADY_PUNISHED} with the one
     *         already in force, in which case nothing is stored. One-shot types always come back issued.
     * @throws IllegalArgumentException if no template of this type has that reason, or the
     *                                  template has no durations and the type is not one-shot. It
     *                                  is thrown by this call, not through the future.
     */
    CompletableFuture<PunishResult> punish(UUID target, @Nullable UUID issuer, PunishmentType type, String reason);

    /**
     * If a listener cancels the {@link PrePunishmentRevokeEvent}, the punishment stays in force and the
     * future fails with an {@link EventCancelledException} as the cause.
     *
     * @param revoker the staff member lifting it, or null for console
     * @return the lifted punishment, or empty if the target had nothing of this type in force
     */
    CompletableFuture<Optional<Punishment>> revoke(UUID target, PunishmentType type, @Nullable UUID revoker);

    /**
     * @return the target's punishment of this type that is in force, or empty. Always empty for
     *         one-shot types.
     */
    CompletableFuture<Optional<Punishment>> activePunishment(UUID target, PunishmentType type);

    /**
     * @return the target's punishments that are in force, newest first, at most one per type
     */
    CompletableFuture<List<Punishment>> activePunishments(UUID target);

    /**
     * @return everything the target was ever punished with, newest first, including kicks and
     *         punishments that were lifted or ran out
     */
    CompletableFuture<List<Punishment>> history(UUID target);

    /**
     * The lookup ignores case. Only players who joined through the proxy at least once are known,
     * and if several accounts went by this name, the one that logged in most recently wins.
     */
    CompletableFuture<Optional<KnownPlayer>> findPlayer(String name);

    /**
     * @return the name each player last joined with. Players who never joined through the proxy
     *         are missing from the map.
     */
    CompletableFuture<Map<UUID, String>> playerNames(Collection<UUID> uuids);

    /**
     * @return the reasons in {@code templates.yml} this type can be issued for, spelled as
     *         configured. {@link #punish} accepts nothing else.
     */
    List<String> reasons(PunishmentType type);

    /**
     * Listeners registered here hear about punishments issued and lifted anywhere on the network.
     * They also hear about banned logins and muted chat refused on this server.
     */
    EventBus events();

    @ApiStatus.Internal
    final class Holder {

        private static volatile @Nullable CobaltPunisherApi instance;

        private Holder() {
        }
    }
}
