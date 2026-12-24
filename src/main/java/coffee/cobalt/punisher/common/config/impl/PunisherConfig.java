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
package coffee.cobalt.punisher.common.config.impl;

import de.exlll.configlib.Comment;
import de.exlll.configlib.Configuration;
import lombok.Getter;

@Getter
@Configuration
@SuppressWarnings("FieldMayBeFinal")
public class PunisherConfig {

    @Comment({
            "Name this server reports when a punishment is issued.",
            "Keep it unique per backend; the proxy usually stays on \"proxy\"."
    })
    private String serverName = "unknown";

    @Comment({
            "",
            "Whether punishments issued here are announced to everyone.",
            "Staff with the cobaltpunisher.notify permission hear about them either way."
    })
    private boolean broadcastPunishments = true;

    @Comment({
            "",
            "Only read by the proxy: how many milliseconds a banned player stays connected before being disconnected.",
            "Gives a backend plugin time to show them something when the ban lands, 0 disconnects right away."
    })
    private long banDisconnectDelayMillis = 0L;
}
