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

/**
 * Posted on the proxy a player tried to join through when their login is refused because of a
 * ban, only there and not on other servers. The login is already refused, so the event can't be
 * cancelled.
 * <p>
 * Listeners run on CobaltPunisher's database thread, and the login is held until they return, so
 * keep them quick.
 */
@Getter
@RequiredArgsConstructor(onConstructor_ = @ApiStatus.Internal)
public class BannedLoginAttemptEvent extends Event {

    /**
     * The ban in force. Its {@link Punishment#target()} is the player.
     */
    private final Punishment punishment;

    /**
     * The name the player tried to log in with.
     */
    private final String playerName;
}
