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
 * Posted before a punishment is stored, so a plugin can cancel it. Kicks and custom punishment
 * types post it too.
 * <p>
 * Only the server that issues the punishment posts it, not the rest of the network. Every command
 * runs on the proxy, so a {@code /ban} is only seen by plugins on the proxy; a backend sees the
 * punishments that plugins on that backend issue through the API. If a listener cancels it,
 * nothing is stored and {@link coffee.cobalt.punisher.api.CobaltPunisherApi#punish punish} fails
 * with a {@link java.util.concurrent.CancellationException} as the cause.
 * <p>
 * The event is posted before CobaltPunisher checks whether the player is already punished, so it
 * isn't always followed by a {@link PunishmentIssuedEvent}. The result can also be
 * {@link coffee.cobalt.punisher.api.punishment.PunishResult.Status#ALREADY_PUNISHED ALREADY_PUNISHED}.
 * <p>
 * Listeners run on CobaltPunisher's database thread, and the punishment waits until they return,
 * so keep them quick.
 *
 * @see PunishmentIssuedEvent
 * @see PrePunishmentRevokeEvent
 */
@Getter
@RequiredArgsConstructor(onConstructor_ = @ApiStatus.Internal)
public class PrePunishmentEvent extends Event implements Cancellable {

    /**
     * The player about to be punished.
     */
    private final UUID target;

    /**
     * The staff member issuing the punishment, or null for the console.
     */
    private final @Nullable UUID issuer;

    /**
     * The kind of punishment, one of the built-in types or a custom one. Compare it with
     * {@link PunishmentType#equals(Object)}, not {@code ==}.
     */
    private final PunishmentType type;

    /**
     * The reason from templates.yml, spelled the way it is configured there.
     */
    private final String reason;

    /**
     * Whether a listener cancelled the punishment.
     */
    @Setter
    private boolean cancelled;
}
