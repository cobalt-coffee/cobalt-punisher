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
package coffee.cobalt.punisher.bukkit.listener;

import coffee.cobalt.punisher.api.event.EventBus;
import coffee.cobalt.punisher.api.event.MutedChatAttemptEvent;
import coffee.cobalt.punisher.bukkit.punishment.MuteCache;
import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.config.impl.MessagesConfig;
import com.google.inject.Inject;
import io.papermc.paper.event.player.AsyncChatEvent;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class AsyncChatListener implements Listener {

    private final MuteCache mutes;
    private final ConfigStore configs;
    private final EventBus events;

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(final AsyncChatEvent event) {
        MessagesConfig messages = configs.get(MessagesConfig.class);
        mutes.get(event.getPlayer().getUniqueId()).ifPresent(mute -> {
            event.setCancelled(true);
            event.getPlayer().sendMessage(messages.render(messages.playerMessage(mute.getPunishment()), messages.placeholders(mute)));
            events.post(new MutedChatAttemptEvent(mute.getPunishment(), event.getPlayer().getName(), event.message()));
        });
    }
}
