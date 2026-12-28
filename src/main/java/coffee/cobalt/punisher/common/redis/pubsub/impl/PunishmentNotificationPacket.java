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
package coffee.cobalt.punisher.common.redis.pubsub.impl;

import coffee.cobalt.punisher.api.punishment.Punishment;
import lombok.Getter;
import org.jetbrains.annotations.Nullable;

@Getter
public class PunishmentNotificationPacket {

    private Punishment punishment;
    private String targetName;

    private @Nullable String issuerName;
    private boolean broadcast;

    public PunishmentNotificationPacket(final Punishment punishment, final String targetName, @Nullable final String issuerName, final boolean broadcast) {
        this.punishment = punishment;
        this.targetName = targetName;
        this.issuerName = issuerName;
        this.broadcast = broadcast;
    }

    private PunishmentNotificationPacket() {
    }

    public interface Handler {
        void handle(PunishmentNotificationPacket packet);

        void resync();
    }
}
