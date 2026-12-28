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
package coffee.cobalt.punisher.common.redis;

import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.punishment.service.PunishmentAnnouncer;
import coffee.cobalt.punisher.common.redis.pubsub.RedisSubService;
import coffee.cobalt.punisher.common.redis.pubsub.packet.PunishmentNotificationPacket;
import coffee.cobalt.punisher.common.redis.pubsub.proto.Packets.Envelope.PacketCase;
import com.google.inject.AbstractModule;
import com.google.inject.Injector;
import com.google.inject.Provides;
import com.google.inject.Singleton;

public final class RedisModule extends AbstractModule {

    @Override
    protected void configure() {
        bind(RedisConnection.class);
    }

    @Provides
    @Singleton
    public RedisSubService redisSubService(final RedisConnection connection, final PunishmentAnnouncer announcer, final ConfigStore configs) {
        final RedisSubService redisSubService = new RedisSubService(connection, "cobalt-punisher", announcer::resync);

        redisSubService.register(PacketCase.PUNISHMENT_NOTIFICATION, envelope -> announcer.receive(PunishmentNotificationPacket.fromProto(envelope.getPunishmentNotification())));
        redisSubService.register(PacketCase.RELOAD, envelope -> configs.reload());

        return redisSubService;
    }

    public static void close(final Injector injector) {
        injector.getInstance(RedisSubService.class).close();
        injector.getInstance(RedisConnection.class).close();
    }
}
