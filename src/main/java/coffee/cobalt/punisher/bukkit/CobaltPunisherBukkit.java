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

import coffee.cobalt.punisher.api.CobaltPunisherApi;
import coffee.cobalt.punisher.bukkit.listener.AsyncChatListener;
import coffee.cobalt.punisher.bukkit.listener.AsyncPlayerPreLoginListener;
import coffee.cobalt.punisher.bukkit.listener.PlayerQuitListener;
import coffee.cobalt.punisher.bukkit.listener.PluginDisableListener;
import coffee.cobalt.punisher.common.CobaltModule;
import coffee.cobalt.punisher.common.punishment.service.PunishmentAnnouncer;
import coffee.cobalt.punisher.common.punishment.service.PunishmentService;
import coffee.cobalt.punisher.common.redis.RedisModule;
import coffee.cobalt.punisher.common.storage.DatabaseModule;
import com.google.inject.Injector;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

@Getter
public class CobaltPunisherBukkit extends JavaPlugin {

    @Getter
    private static CobaltPunisherBukkit instance;

    private Injector injector;

    @Override
    public void onEnable() {
        instance = this;

        injector = CobaltModule.createInjector(new BukkitModule(instance));
        if (injector == null) {
            getServer().getPluginManager().disablePlugin(instance);
            return;
        }

        CobaltPunisherApi.register(injector.getInstance(PunishmentService.class));

        Bukkit.getServer().getPluginManager().registerEvents(injector.getInstance(AsyncPlayerPreLoginListener.class), instance);
        Bukkit.getServer().getPluginManager().registerEvents(injector.getInstance(PlayerQuitListener.class), instance);
        Bukkit.getServer().getPluginManager().registerEvents(injector.getInstance(AsyncChatListener.class), instance);
        Bukkit.getServer().getPluginManager().registerEvents(injector.getInstance(PluginDisableListener.class), instance);

        // Whoever is already online when the plugin comes up never went through the login listener.
        injector.getInstance(PunishmentAnnouncer.class).resync();
    }

    @Override
    public void onDisable() {
        if (injector == null) return;

        CobaltPunisherApi.unregister();
        RedisModule.close(injector);
        DatabaseModule.close(injector);
    }
}
