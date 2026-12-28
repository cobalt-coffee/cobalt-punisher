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
package coffee.cobalt.punisher.velocity.command;

import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.config.impl.MessagesConfig;
import com.velocitypowered.api.command.CommandSource;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.incendo.cloud.Command;
import org.incendo.cloud.velocity.VelocityCommandManager;

@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class CobaltPunisherBaseCommand {

    protected final VelocityCommandManager<CommandSource> manager;
    protected final ConfigStore configs;

    public abstract void register();

    protected Command.Builder<CommandSource> builder(final String name) {
        return manager.commandBuilder("cobaltpunisher")
                .literal(name)
                .permission("cobaltpunisher." + name);
    }

    protected MessagesConfig messages() {
        return configs.get(MessagesConfig.class);
    }

    protected void reply(final CommandSource sender, final String template, final TagResolver... placeholders) {
        sender.sendMessage(messages().render(template, placeholders));
    }
}
