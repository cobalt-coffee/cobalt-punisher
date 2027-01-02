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

import coffee.cobalt.punisher.api.CobaltPunisherApi;
import org.jetbrains.annotations.ApiStatus;

/**
 * The futures of {@link CobaltPunisherApi#punish punish} and {@link CobaltPunisherApi#revoke revoke}
 * fail with this when a listener cancels the {@link PrePunishmentEvent} or
 * {@link PrePunishmentRevokeEvent}. The punishment was then not stored or not lifted.
 * <p>
 * The future wraps it in a {@link java.util.concurrent.CompletionException}, so check
 * {@link Throwable#getCause()} in callbacks such as {@code exceptionally}.
 */
public class EventCancelledException extends RuntimeException {

    @ApiStatus.Internal
    public EventCancelledException(final String message) {
        super(message);
    }
}
