package coffee.cobalt.punisher.common.redis.pubsub;

import coffee.cobalt.punisher.common.redis.RedisConnection;
import coffee.cobalt.punisher.common.redis.pubsub.impl.PunishmentNotificationPacket;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import com.google.inject.Injector;
import lombok.Getter;
import redis.clients.jedis.JedisPubSub;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Getter
public final class RedisSubService implements AutoCloseable {

    private static final Logger LOGGER = System.getLogger("EuropeMC-Redis");

    @Getter
    private static RedisSubService instance;
    private final RedisConnection connection;
    private final Injector injector;

    private final Gson gson = new GsonBuilder()
            .registerTypeAdapter(Instant.class, (JsonSerializer<Instant>) (instant, type, context) -> new JsonPrimitive(instant.toEpochMilli()))
            .registerTypeAdapter(Instant.class, (JsonDeserializer<Instant>) (json, type, context) -> Instant.ofEpochMilli(json.getAsLong()))
            .create();
    private final Map<String, Class<? extends RedisPubSubPacket>> types = new ConcurrentHashMap<>();
    private final Map<Class<? extends RedisPubSubPacket>, String> names = new ConcurrentHashMap<>();

    @Getter
    private final String channel;
    private final String source;

    private final CountDownLatch subscribed = new CountDownLatch(1);
    private final JedisPubSub listener = new JedisPubSub() {

        @Override
        public void onMessage(String channel, String message) {
            receive(message);
        }

        @Override
        public void onSubscribe(String channel, int subscribedChannels) {
            connected = true;
            if (subscribed.getCount() == 0) {
                injector.getInstance(PunishmentNotificationPacket.Handler.class).resync();
            }
            subscribed.countDown();
        }
    };

    private final Thread subscriber;
    private final ScheduledExecutorService pinger = Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().name("CobaltPunisher-Redis-ping").daemon().factory());
    private volatile boolean running = true;
    private volatile boolean connected;

    public RedisSubService(RedisConnection connection, Injector injector, String channel) {
        this(connection, injector, channel, UUID.randomUUID().toString());
    }

    public RedisSubService(RedisConnection connection, Injector injector, String channel, String source) {
        if (channel.isBlank()) {
            throw new IllegalArgumentException("channel must not be blank");
        }
        if (source.isBlank()) {
            throw new IllegalArgumentException("source must not be blank");
        }

        this.connection = connection;
        this.injector = injector;
        this.channel = channel;
        this.source = source;

        instance = this;
        subscriber = Thread.ofPlatform()
                .name("CobaltPunisher-Redis-" + channel)
                .daemon()
                .start(this::subscribeUntilClosed);

        // Keeps the subscribe socket's 60s read timeout from firing while the channel is quiet; a dead socket still trips it.
        pinger.scheduleWithFixedDelay(() -> {
            // Jedis silently reopens a closed connection when written to, so a dropped subscription is left alone.
            if (!connected) return;
            try {
                listener.ping();
            } catch (RuntimeException exception) {
                // The subscriber thread fails on the same broken connection and reconnects.
            }
        }, 30L, 30L, TimeUnit.SECONDS);

        try {
            if (!subscribed.await(5L, TimeUnit.SECONDS)) {
                LOGGER.log(Level.WARNING, "Channel '" + channel + "' is not subscribed yet, packets sent right now are lost");
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    @CanIgnoreReturnValue
    public RedisSubService register(String name, Class<? extends RedisPubSubPacket> type) {
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }

        final Class<? extends RedisPubSubPacket> registered = types.putIfAbsent(name, type);
        if (registered != null && registered != type) {
            throw new IllegalStateException("Packet name '" + name + "' is already taken by " + registered.getName());
        }

        names.put(type, name);
        return this;
    }

    public long publish(RedisPubSubPacket packet) {
        if (!running) {
            throw new IllegalStateException("This service has been closed");
        }

        final String name = names.get(packet.getClass());
        if (name == null) {
            throw new IllegalStateException(packet.getClass().getName() + " has not been registered");
        }

        packet.setName(name);
        packet.setSource(source);

        return connection.getClient().publish(channel, gson.toJson(packet));
    }

    @Override
    public void close() {
        if (!running) return;

        running = false;
        pinger.shutdownNow();
        try {
            if (listener.isSubscribed()) {
                listener.unsubscribe();
            }
        } catch (RuntimeException exception) {
            LOGGER.log(Level.ERROR, "Failed to unsubscribe from channel '" + channel + "'", exception);
        }

        subscriber.interrupt();
    }

    private void subscribeUntilClosed() {
        while (running) {
            try {
                connection.getClient().subscribe(listener, channel);
            } catch (RuntimeException exception) {
                if (running) {
                    LOGGER.log(Level.ERROR, "Subscription to channel '" + channel + "' dropped, reconnecting", exception);
                }
            }
            connected = false;

            if (!running) return;

            try {
                Thread.sleep(Duration.ofSeconds(5L));
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private void receive(String message) {
        try {
            final JsonObject json = JsonParser.parseString(message).getAsJsonObject();
            final Class<? extends RedisPubSubPacket> type = types.get(json.get("name").getAsString());
            if (type == null) return;

            final RedisPubSubPacket packet = gson.fromJson(json, type);
            if (source.equals(packet.getSource())) return;

            injector.injectMembers(packet);
            packet.onReceive();
        } catch (RuntimeException exception) {
            LOGGER.log(Level.ERROR, "Failed to handle a packet on channel '" + channel + "'", exception);
        }
    }
}
