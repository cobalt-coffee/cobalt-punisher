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

import coffee.cobalt.punisher.api.punishment.Punishment;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

/**
 * Posted once on every server, the proxy and each backend, for each new punishment on the network,
 * kicks included, whichever server issued it. The punishment is already in force when this runs,
 * so the event can't be cancelled.
 * <p>
 * Listeners run on CobaltPunisher's database or Redis thread. Keep them quick, because a slow one
 * holds that thread up.
 */
@Getter
@RequiredArgsConstructor(onConstructor_ = @ApiStatus.Internal)
public class PunishmentIssuedEvent extends Event {

    private final Punishment punishment;

    /**
     * The player's last known name, or their UUID as a string if they never joined through the proxy.
     */
    private final String targetName;

    /**
     * Null when the console issued it, otherwise the staff member's last known name or their UUID as a string.
     */
    private final @Nullable String issuerName;
}
