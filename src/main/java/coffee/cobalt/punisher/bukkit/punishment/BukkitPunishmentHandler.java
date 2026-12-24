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
package coffee.cobalt.punisher.bukkit.punishment;

import coffee.cobalt.punisher.bukkit.CobaltPunisherBukkit;
import coffee.cobalt.punisher.bukkit.listener.AsyncPlayerPreLoginListener;
import coffee.cobalt.punisher.common.redis.pubsub.impl.PunishmentNotificationPacket;
import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;

@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class BukkitPunishmentHandler implements PunishmentNotificationPacket.Handler {

    private final CobaltPunisherBukkit plugin;
    private final MuteCache mutes;
    private final Provider<AsyncPlayerPreLoginListener> preLogin;

    @Override
    public void resync() {
        AsyncPlayerPreLoginListener listener = preLogin.get();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            listener.load(player.getUniqueId());
        }
    }

    @Override
    public void handle(PunishmentNotificationPacket packet) {
        mutes.update(packet);
    }
}
