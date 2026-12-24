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
package coffee.cobalt.punisher.apitest.bukkit;

import coffee.cobalt.punisher.api.CobaltPunisherApi;
import coffee.cobalt.punisher.api.event.EventBus;
import coffee.cobalt.punisher.apitest.bukkit.command.PunishmentsCommand;
import coffee.cobalt.punisher.apitest.bukkit.command.UnvoicemuteCommand;
import coffee.cobalt.punisher.apitest.bukkit.command.VoicemuteCommand;
import coffee.cobalt.punisher.apitest.bukkit.listener.MutedChatAttemptListener;
import coffee.cobalt.punisher.apitest.bukkit.listener.PunishmentIssuedListener;
import coffee.cobalt.punisher.apitest.bukkit.listener.PunishmentRevokedListener;
import coffee.cobalt.punisher.apitest.bukkit.punishment.VoiceMutePunishment;
import org.bukkit.plugin.java.JavaPlugin;

public class CobaltPunisherApiTestBukkit extends JavaPlugin {

    @Override
    public void onEnable() {
        EventBus events = CobaltPunisherApi.get().events();
        events.register(new PunishmentIssuedListener(getSLF4JLogger()));
        events.register(new PunishmentRevokedListener(getSLF4JLogger()));
        events.register(new MutedChatAttemptListener(getSLF4JLogger()));
        registerCommand("punishments", new PunishmentsCommand(getSLF4JLogger()));

        if (getServer().getPluginManager().isPluginEnabled("voicechat")) {
            VoiceMutePunishment voiceMute = new VoiceMutePunishment();
            voiceMute.attachToVoicechat();
            events.register(voiceMute);
            registerCommand("voicemute", new VoicemuteCommand(voiceMute));
            registerCommand("unvoicemute", new UnvoicemuteCommand(voiceMute));
        } else {
            getSLF4JLogger().warn("Simple Voice Chat is not installed, /voicemute is not available");
        }
    }
}
