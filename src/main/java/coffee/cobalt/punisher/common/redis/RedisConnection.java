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
    public RedisConnection(DatabaseConfig config) {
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

    private static ConnectionPoolConfig poolConfig(int poolSize) {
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

    private static String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
