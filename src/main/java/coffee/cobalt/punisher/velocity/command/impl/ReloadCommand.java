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
package coffee.cobalt.punisher.velocity.command.impl;

import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.redis.pubsub.RedisSubService;
import coffee.cobalt.punisher.common.redis.pubsub.proto.Packets.Envelope;
import coffee.cobalt.punisher.common.redis.pubsub.proto.Packets.Reload;
import coffee.cobalt.punisher.velocity.command.CobaltPunisherBaseCommand;
import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandSource;
import lombok.extern.slf4j.Slf4j;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.velocity.VelocityCommandManager;

@Slf4j
public final class ReloadCommand extends CobaltPunisherBaseCommand {

    private final RedisSubService redis;

    @Inject
    public ReloadCommand(final VelocityCommandManager<CommandSource> manager, final ConfigStore configs, final RedisSubService redis) {
        super(manager, configs);
        this.redis = redis;
    }

    @Override
    public void register() {
        manager.command(builder("reload").handler(this::reload));
    }

    private void reload(final CommandContext<CommandSource> context) {
        try {
            configs.reload();
        } catch (RuntimeException exception) {
            log.error("Could not reload the configuration, the old one stays in use", exception);
            reply(context.sender(), messages().getCommands().getReloadFailed());
            return;
        }

        try {
            redis.publish(Envelope.newBuilder().setReload(Reload.getDefaultInstance()));
        } catch (RuntimeException exception) {
            log.error("Reloaded this proxy but could not tell the other servers to reload", exception);
        }

        reply(context.sender(), messages().getCommands().getReloaded());
    }
}
