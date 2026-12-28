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
package coffee.cobalt.punisher.apitest.bukkit.punishment;

import coffee.cobalt.punisher.api.event.PunishmentIssuedEvent;
import coffee.cobalt.punisher.api.event.PunishmentRevokedEvent;
import coffee.cobalt.punisher.api.punishment.CustomPunishment;
import coffee.cobalt.punisher.api.punishment.Punishment;
import de.maxhenkel.voicechat.api.BukkitVoicechatService;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class VoiceMutePunishment extends CustomPunishment implements VoicechatPlugin {

    public VoiceMutePunishment() {
        super("VOICE_MUTE");
    }

    @Override
    protected void onIssued(final PunishmentIssuedEvent event) {
        Punishment punishment = event.getPunishment();
        Player player = Bukkit.getPlayer(punishment.target());
        if (player != null) {
            player.sendMessage(Component.text("You were voice muted for " + punishment.reason() + (punishment.isPermanent() ? ", permanently" : " until " + punishment.expiresAt()), NamedTextColor.RED));
        }
    }

    @Override
    protected void onRevoked(final PunishmentRevokedEvent event) {
        Player player = Bukkit.getPlayer(event.getPunishment().target());
        if (player != null) {
            player.sendMessage(Component.text("Your voice mute was lifted", NamedTextColor.GREEN));
        }
    }

    public void attachToVoicechat() {
        Bukkit.getServicesManager().load(BukkitVoicechatService.class).registerPlugin(this);
    }

    @Override
    public String getPluginId() {
        return "cobalt_punisher_api_test";
    }

    @Override
    public void registerEvents(final EventRegistration registration) {
        registration.registerEvent(MicrophonePacketEvent.class, this::onMicrophonePacket);
    }

    private void onMicrophonePacket(final MicrophonePacketEvent event) {
        VoicechatConnection sender = event.getSenderConnection();
        if (sender != null && isPunished(sender.getPlayer().getUuid())) {
            event.cancel();
        }
    }
}
