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
package coffee.cobalt.punisher.common.punishment;

import coffee.cobalt.punisher.api.event.EventBus;
import coffee.cobalt.punisher.common.punishment.repository.JooqPunishmentRepository;
import coffee.cobalt.punisher.common.punishment.repository.PunishmentRepository;
import coffee.cobalt.punisher.common.punishment.service.PunishmentAnnouncer;
import coffee.cobalt.punisher.common.punishment.service.PunishmentService;
import coffee.cobalt.punisher.common.redis.pubsub.RedisSubService;
import coffee.cobalt.punisher.common.redis.pubsub.packet.PunishmentNotificationPacket;
import coffee.cobalt.punisher.common.redis.pubsub.proto.Packets.Envelope;
import com.google.inject.AbstractModule;
import com.google.inject.Provider;
import com.google.inject.Provides;
import com.google.inject.Singleton;

public final class PunishmentModule extends AbstractModule {

    @Override
    protected void configure() {
        bind(PunishmentService.class);
        bind(EventBus.class).in(Singleton.class);
        bind(PunishmentRepository.class).to(JooqPunishmentRepository.class).in(Singleton.class);
    }

    // Redis needs the announcer for the packets it receives, so the announcer only looks Redis up when it publishes.
    @Provides
    @Singleton
    public PunishmentAnnouncer punishmentAnnouncer(final PunishmentNotificationPacket.Handler handler, final EventBus events, final Provider<RedisSubService> redis) {
        return new PunishmentAnnouncer(handler, events, packet -> redis.get().publish(Envelope.newBuilder().setPunishmentNotification(packet.toProto())));
    }
}
