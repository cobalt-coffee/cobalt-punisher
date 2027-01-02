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
package coffee.cobalt.punisher.apitest.bukkit.listener;

import coffee.cobalt.punisher.api.event.MutedChatAttemptEvent;
import coffee.cobalt.punisher.api.event.Subscribe;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.slf4j.Logger;

@RequiredArgsConstructor
public final class MutedChatAttemptListener {

    private final Logger logger;

    @Subscribe
    public void onMutedChatAttempt(final MutedChatAttemptEvent event) {
        logger.info("{} tried to chat while muted: {}", event.getPlayerName(), PlainTextComponentSerializer.plainText().serialize(event.getMessage()));
    }
}
