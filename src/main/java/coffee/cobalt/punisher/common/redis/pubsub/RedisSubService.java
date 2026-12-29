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
import coffee.cobalt.punisher.common.redis.pubsub.proto.Packets;
import coffee.cobalt.punisher.common.redis.pubsub.proto.Packets.envelope.PacketCase;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.protobuf.InvalidProtocolBufferException;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import redis.clients.jedis.BinaryJedisPubSub;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

@Slf4j
@Getter
public final class RedisSubService implements AutoCloseable {

    private final RedisConnection connection;
    private final Runnable resync;

    private final Map<PacketCase, Consumer<Packets.envelope>> handlers = new ConcurrentHashMap<>();

    @Getter
    private final String channel;
    private final String source;

    private final CountDownLatch subscribed = new CountDownLatch(1);
    private final BinaryJedisPubSub listener = new BinaryJedisPubSub() {

        @Override
        public void onMessage(final byte[] channel, final byte[] message) {
            receive(message);
        }

        @Override
        public void onSubscribe(final byte[] channel, final int subscribedChannels) {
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

    public RedisSubService(final RedisConnection connection, final String channel, final Runnable resync) {
        this(connection, channel, UUID.randomUUID().toString(), resync);
    }

    public RedisSubService(final RedisConnection connection, final String channel, final String source, final Runnable resync) {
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
                log.warn("Channel '{}' is not subscribed yet, packets sent right now are lost", channel);
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        started = true;
    }

    @CanIgnoreReturnValue
    public RedisSubService register(final PacketCase type, final Consumer<Packets.envelope> handler) {
        if (handlers.putIfAbsent(type, handler) != null) {
            throw new IllegalStateException("Packet " + type + " is already registered");
        }

        return this;
    }

    @CanIgnoreReturnValue
    public long publish(final Packets.envelope.Builder envelope) {
        if (!running) {
            throw new IllegalStateException("This service has been closed");
        }

        if (!handlers.containsKey(envelope.getPacketCase())) {
            throw new IllegalStateException("Packet " + envelope.getPacketCase() + " has not been registered");
        }

        return connection.getClient().publish(channel.getBytes(StandardCharsets.UTF_8), envelope.setSource(source).build().toByteArray());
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
            log.error("Failed to unsubscribe from channel '{}'", channel, exception);
        }

        subscriber.interrupt();
    }

    private void subscribeUntilClosed() {
        long delay = 5L;
        while (running) {
            try {
                connection.getClient().subscribe(listener, channel.getBytes(StandardCharsets.UTF_8));
            } catch (RuntimeException exception) {
                if (connected) delay = 5L;
                if (running) {
                    log.error("No subscription to channel '{}', trying again in {} seconds", channel, delay, exception);
                }
            }
            connected = false;

            if (!running) return;

            try {
                Thread.sleep(Duration.ofSeconds(delay));
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            }

            delay = Math.min(delay * 2L, 30L);
        }
    }

    private void receive(final byte[] message) {
        try {
            final Packets.envelope envelope = Packets.envelope.parseFrom(message);
            if (source.equals(envelope.getSource())) return;

            final Consumer<Packets.envelope> handler = handlers.get(envelope.getPacketCase());
            if (handler == null) return;

            handler.accept(envelope);
        } catch (InvalidProtocolBufferException | RuntimeException exception) {
            log.error("Failed to handle a packet on channel '{}'", channel, exception);
        }
    }
}
