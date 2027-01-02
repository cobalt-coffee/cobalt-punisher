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

import coffee.cobalt.punisher.common.config.impl.DatabaseConfig;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.Getter;
import redis.clients.jedis.ConnectionPoolConfig;
import redis.clients.jedis.DefaultJedisClientConfig;
import redis.clients.jedis.RedisClient;
import redis.clients.jedis.SslOptions;

import java.time.Duration;

@Getter
@Singleton
public class RedisConnection implements AutoCloseable {

    private final RedisClient client;

    @Inject
    public RedisConnection(final DatabaseConfig config) {
        final DatabaseConfig.Redis redis = config.getRedis();

        final DefaultJedisClientConfig.Builder clientConfig = DefaultJedisClientConfig.builder()
                .clientName("cobalt-punisher")
                .user(emptyToNull(redis.getUsername()))
                .password(emptyToNull(redis.getPassword()))
                .database(redis.getDatabase())
                .connectionTimeoutMillis(10_000)
                .socketTimeoutMillis(10_000)
                .blockingSocketTimeoutMillis(60_000);

        if (redis.isSsl()) {
            clientConfig.sslOptions(SslOptions.defaults());
        }

        client = RedisClient.builder()
                .hostAndPort(redis.getHost(), redis.getPort())
                .clientConfig(clientConfig.build())
                .poolConfig(poolConfig(redis.getPoolSize()))
                .build();
    }

    @Override
    public void close() {
        client.close();
    }

    private static ConnectionPoolConfig poolConfig(final int poolSize) {
        if (poolSize < 1) {
            throw new IllegalArgumentException("poolSize must be at least 1, but was " + poolSize);
        }

        final ConnectionPoolConfig poolConfig = new ConnectionPoolConfig();
        poolConfig.setMaxTotal(poolSize);
        poolConfig.setMaxIdle(poolSize);
        poolConfig.setMinIdle(1);

        poolConfig.setBlockWhenExhausted(true);
        poolConfig.setMaxWait(Duration.ofSeconds(5L));

        poolConfig.setTestWhileIdle(true);
        poolConfig.setTimeBetweenEvictionRuns(Duration.ofSeconds(30L));
        poolConfig.setMinEvictableIdleDuration(Duration.ofMinutes(1L));

        poolConfig.setJmxEnabled(false);

        return poolConfig;
    }

    private static String emptyToNull(final String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
