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
package coffee.cobalt.punisher.api.event;

import coffee.cobalt.punisher.api.punishment.PunishmentType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Posted before a punishment is lifted by hand, so a plugin can cancel the lift. A punishment that
 * runs out on its own doesn't post it.
 * <p>
 * Only the server that lifts the punishment posts it, not the rest of the network. Every command
 * runs on the proxy, so an {@code /unban} is only seen by plugins on the proxy. If a listener
 * cancels it, the punishment stays in force and
 * {@link coffee.cobalt.punisher.api.CobaltPunisherApi#revoke revoke} fails with a
 * {@link java.util.concurrent.CancellationException} as the cause.
 * <p>
 * The event is posted before CobaltPunisher looks for the punishment in force, so it isn't always
 * followed by a {@link PunishmentRevokedEvent}. If there is nothing to lift, revoke returns an empty
 * result instead.
 * <p>
 * Listeners run on CobaltPunisher's database thread, and the lift waits until they return, so keep
 * them quick.
 *
 * @see PunishmentRevokedEvent
 * @see PrePunishmentEvent
 */
@Getter
@RequiredArgsConstructor(onConstructor_ = @ApiStatus.Internal)
public class PrePunishmentRevokeEvent extends Event implements Cancellable {

    /**
     * The player whose punishment is about to be lifted.
     */
    private final UUID target;

    /**
     * The staff member lifting the punishment, or null for the console.
     */
    private final @Nullable UUID revoker;

    /**
     * The kind of punishment being lifted, one of the built-in types or a custom one. Compare it
     * with {@link PunishmentType#equals(Object)}, not {@code ==}.
     */
    private final PunishmentType type;

    /**
     * Whether a listener cancelled the lift.
     */
    @Setter
    private boolean cancelled;
}
