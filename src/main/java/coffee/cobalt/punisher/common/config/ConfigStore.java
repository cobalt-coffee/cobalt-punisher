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
package coffee.cobalt.punisher.common.config;

import coffee.cobalt.punisher.common.config.impl.DatabaseConfig;
import coffee.cobalt.punisher.common.config.impl.MessagesConfig;
import coffee.cobalt.punisher.common.config.impl.PunisherConfig;
import coffee.cobalt.punisher.common.config.impl.TemplatesConfig;
import de.exlll.configlib.YamlConfigurations;

import java.nio.file.Path;
import java.util.Map;
import java.util.Set;

public final class ConfigStore {

    private final Path dataDirectory;
    private volatile Map<Class<?>, Object> configs;

    ConfigStore(final Path dataDirectory) {
        this.dataDirectory = dataDirectory;
        reload();
    }

    public <T> T get(final Class<T> type) {
        Object config = configs.get(type);
        if (config == null) {
            throw new IllegalArgumentException(type.getName() + " is not a registered configuration");
        }
        return type.cast(config);
    }

    public Set<Class<?>> types() {
        return configs.keySet();
    }

    public void reload() {
        configs = Map.of(
                PunisherConfig.class, load("config.yml", PunisherConfig.class),
                DatabaseConfig.class, load("database.yml", DatabaseConfig.class),
                TemplatesConfig.class, load("templates.yml", TemplatesConfig.class),
                MessagesConfig.class, load("messages.yml", MessagesConfig.class));
    }

    private <T> T load(final String fileName, final Class<T> type) {
        return YamlConfigurations.update(dataDirectory.resolve(fileName), type);
    }
}
