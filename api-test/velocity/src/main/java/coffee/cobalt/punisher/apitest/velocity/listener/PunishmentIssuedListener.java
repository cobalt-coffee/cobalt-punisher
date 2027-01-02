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
package coffee.cobalt.punisher.apitest.velocity.listener;

import coffee.cobalt.punisher.api.event.PunishmentIssuedEvent;
import coffee.cobalt.punisher.api.event.Subscribe;
import coffee.cobalt.punisher.api.punishment.Punishment;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;

@RequiredArgsConstructor
public final class PunishmentIssuedListener {

    private final Logger logger;

    @Subscribe
    public void onPunishmentIssued(final PunishmentIssuedEvent event) {
        Punishment punishment = event.getPunishment();
        logger.info("{} got a {} from {} for {}", event.getTargetName(), punishment.type(),
                event.getIssuerName() != null ? event.getIssuerName() : "console", punishment.reason());
    }
}
