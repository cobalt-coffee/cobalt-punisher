package coffee.cobalt.punisher.common.redis;

import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.redis.pubsub.RedisSubService;
import coffee.cobalt.punisher.common.redis.pubsub.impl.PunishmentNotificationPacket;
import coffee.cobalt.punisher.common.redis.pubsub.impl.ReloadPacket;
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
    public RedisSubService redisSubService(RedisConnection connection, PunishmentNotificationPacket.Handler handler, ConfigStore configs) {
        final RedisSubService redisSubService = new RedisSubService(connection, "cobalt-punisher", handler::resync);

        redisSubService.register("punishment-notification", PunishmentNotificationPacket.class, handler::handle);
        redisSubService.register("reload", ReloadPacket.class, packet -> configs.reload());

        return redisSubService;
    }

    public static void close(Injector injector) {
        injector.getInstance(RedisSubService.class).close();
        injector.getInstance(RedisConnection.class).close();
    }
}
