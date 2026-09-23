package coffee.cobalt.punisher.common.redis;

import coffee.cobalt.punisher.common.redis.pubsub.RedisSubService;
import coffee.cobalt.punisher.common.redis.pubsub.impl.PunishmentNotificationPacket;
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
    public RedisSubService redisSubService(RedisConnection connection, Injector injector) {
        final RedisSubService redisSubService = new RedisSubService(connection, injector, "cobalt-punisher");

        redisSubService.register("punishment-notification", PunishmentNotificationPacket.class);

        return redisSubService;
    }

    public static void close(Injector injector) {
        injector.getInstance(RedisSubService.class).close();
        injector.getInstance(RedisConnection.class).close();
    }
}
