package coffee.cobalt.punisher.common;

import coffee.cobalt.punisher.common.config.ConfigModule;
import coffee.cobalt.punisher.common.punishment.PunishmentModule;
import coffee.cobalt.punisher.common.redis.RedisModule;
import coffee.cobalt.punisher.common.storage.DatabaseModule;
import com.google.inject.AbstractModule;
import com.google.inject.CreationException;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.Module;
import com.google.inject.Stage;
import com.google.inject.spi.Message;
import com.zaxxer.hikari.pool.HikariPool.PoolInitializationException;
import lombok.AllArgsConstructor;
import org.flywaydb.core.api.FlywayException;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.exceptions.JedisException;

import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

@AllArgsConstructor
public class CobaltModule extends AbstractModule {

    private static final Logger LOGGER = LoggerFactory.getLogger(CobaltModule.class);

    private final Path dataDirectory;

    @Override
    public void configure() {
        install(new ConfigModule(dataDirectory));
        install(new DatabaseModule());
        install(new RedisModule());
        install(new PunishmentModule());
    }

    public static @Nullable Injector createInjector(Module platformModule) {
        try {
            return Guice.createInjector(Stage.PRODUCTION, platformModule);
        } catch (CreationException exception) {
            final Set<String> failures = new LinkedHashSet<>();
            for (Message message : exception.getErrorMessages()) {
                final Throwable cause = message.getCause();
                if (!(cause instanceof PoolInitializationException)
                        && !(cause instanceof FlywayException)
                        && !(cause instanceof JedisException)) {
                    throw exception;
                }
                failures.add(cause.getMessage());
            }

            LOGGER.error("CobaltPunisher is disabled: its SQL database or Redis could not be set up, check database.yml.");
            failures.forEach(failure -> LOGGER.error("  {}", failure));
            return null;
        }
    }
}
