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
package coffee.cobalt.punisher.bukkit;

import coffee.cobalt.punisher.bukkit.punishment.BukkitPunishmentHandler;
import coffee.cobalt.punisher.common.CobaltModule;
import coffee.cobalt.punisher.common.redis.pubsub.packet.PunishmentNotificationPacket;
import com.google.inject.AbstractModule;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class BukkitModule extends AbstractModule {

    private final CobaltPunisherBukkit plugin;

    @Override
    public void configure() {
        bind(CobaltPunisherBukkit.class).toInstance(plugin);
        bind(PunishmentNotificationPacket.Handler.class).to(BukkitPunishmentHandler.class);

        install(new CobaltModule(plugin.getDataFolder().toPath()));
    }
}
