package coffee.cobalt.punisher.common.punishment;

import coffee.cobalt.punisher.api.event.EventBus;
import coffee.cobalt.punisher.common.redis.pubsub.RedisSubService;
import coffee.cobalt.punisher.common.redis.pubsub.impl.PunishmentNotificationPacket;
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
    public PunishmentAnnouncer punishmentAnnouncer(PunishmentNotificationPacket.Handler handler, EventBus events, Provider<RedisSubService> redis) {
        return new PunishmentAnnouncer(handler, events, packet -> redis.get().publish(packet));
    }
}
