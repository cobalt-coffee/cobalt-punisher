package coffee.cobalt.punisher.common;

import coffee.cobalt.punisher.common.config.ConfigModule;
import coffee.cobalt.punisher.common.punishment.PunishmentModule;
import coffee.cobalt.punisher.common.redis.RedisModule;
import coffee.cobalt.punisher.common.storage.DatabaseModule;
import com.google.inject.AbstractModule;
import lombok.AllArgsConstructor;

import java.nio.file.Path;

@AllArgsConstructor
public class CobaltModule extends AbstractModule {

    private final Path dataDirectory;

    @Override
    public void configure() {
        install(new ConfigModule(CobaltModule.class, dataDirectory));
        install(new DatabaseModule());
        install(new RedisModule());
        install(new PunishmentModule());
    }
}
