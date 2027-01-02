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

import com.google.inject.AbstractModule;
import lombok.AllArgsConstructor;

import java.nio.file.Path;

@AllArgsConstructor
public final class ConfigModule extends AbstractModule {

    private final Path dataDirectory;

    @Override
    protected void configure() {
        ConfigStore store = new ConfigStore(dataDirectory);
        bind(ConfigStore.class).toInstance(store);
        store.types().forEach(type -> bindConfig(type, store));
    }

    private <T> void bindConfig(final Class<T> type, final ConfigStore store) {
        bind(type).toProvider(() -> store.get(type));
    }
}
