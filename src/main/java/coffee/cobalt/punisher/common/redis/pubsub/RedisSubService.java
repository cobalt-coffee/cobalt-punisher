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
package coffee.cobalt.punisher.common.redis.pubsub;

import coffee.cobalt.punisher.common.redis.RedisConnection;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import lombok.Getter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.JedisPubSub;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

@Getter
public final class RedisSubService implements AutoCloseable {

    private static final Logger LOGGER = LoggerFactory.getLogger(RedisSubService.class);

    private final RedisConnection connection;
    private final Runnable resync;

    private final Gson gson = new GsonBuilder()
            .registerTypeAdapter(Instant.class, (JsonSerializer<Instant>) (instant, type, context) -> new JsonPrimitive(instant.toEpochMilli()))
            .registerTypeAdapter(Instant.class, (JsonDeserializer<Instant>) (json, type, context) -> Instant.ofEpochMilli(json.getAsLong()))
            .create();
    private final Map<String, Consumer<JsonElement>> handlers = new ConcurrentHashMap<>();
    private final Map<Class<?>, String> names = new ConcurrentHashMap<>();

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
            if (started) {
                resync.run();
            }
            subscribed.countDown();
        }
    };

    private final Thread subscriber;
    private final ScheduledExecutorService pinger = Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().name("CobaltPunisher-Redis-ping").daemon().factory());
    private volatile boolean running = true;
    private volatile boolean connected;
    // Any subscription after startup, a late first one included, may have missed packets.
    private volatile boolean started;

    public RedisSubService(RedisConnection connection, String channel, Runnable resync) {
        this(connection, channel, UUID.randomUUID().toString(), resync);
    }

    public RedisSubService(RedisConnection connection, String channel, String source, Runnable resync) {
        if (channel.isBlank()) {
            throw new IllegalArgumentException("channel must not be blank");
        }
        if (source.isBlank()) {
            throw new IllegalArgumentException("source must not be blank");
        }

        this.connection = connection;
        this.channel = channel;
        this.source = source;
        this.resync = resync;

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
                LOGGER.warn("Channel '{}' is not subscribed yet, packets sent right now are lost", channel);
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        started = true;
    }

    @CanIgnoreReturnValue
    public <T> RedisSubService register(String name, Class<T> type, Consumer<? super T> handler) {
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }

        if (handlers.putIfAbsent(name, json -> handler.accept(gson.fromJson(json, type))) != null) {
            throw new IllegalStateException("Packet name '" + name + "' is already registered");
        }

        names.put(type, name);
        return this;
    }

    @CanIgnoreReturnValue
    public long publish(Object packet) {
        if (!running) {
            throw new IllegalStateException("This service has been closed");
        }

        final String name = names.get(packet.getClass());
        if (name == null) {
            throw new IllegalStateException(packet.getClass().getName() + " has not been registered");
        }

        final JsonObject envelope = new JsonObject();
        envelope.addProperty("name", name);
        envelope.addProperty("source", source);
        envelope.add("packet", gson.toJsonTree(packet));

        return connection.getClient().publish(channel, gson.toJson(envelope));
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
            LOGGER.error("Failed to unsubscribe from channel '{}'", channel, exception);
        }

        subscriber.interrupt();
    }

    private void subscribeUntilClosed() {
        while (running) {
            try {
                connection.getClient().subscribe(listener, channel);
            } catch (RuntimeException exception) {
                if (running) {
                    LOGGER.error("Subscription to channel '{}' dropped, reconnecting", channel, exception);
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
            final JsonObject envelope = JsonParser.parseString(message).getAsJsonObject();
            if (source.equals(envelope.get("source").getAsString())) return;

            final Consumer<JsonElement> handler = handlers.get(envelope.get("name").getAsString());
            if (handler == null) return;

            handler.accept(envelope.get("packet"));
        } catch (RuntimeException exception) {
            LOGGER.error("Failed to handle a packet on channel '{}'", channel, exception);
        }
    }
}
