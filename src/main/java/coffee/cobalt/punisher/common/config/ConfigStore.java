package coffee.cobalt.punisher.common.config;

import coffee.cobalt.punisher.common.config.impl.DatabaseConfig;
import coffee.cobalt.punisher.common.config.impl.MessagesConfig;
import coffee.cobalt.punisher.common.config.impl.PunisherConfig;
import coffee.cobalt.punisher.common.config.impl.TemplatesConfig;
import de.exlll.configlib.YamlConfigurations;

import java.nio.file.Path;
import java.util.Map;
import java.util.Set;

public final class ConfigStore {

    private final Path dataDirectory;
    private volatile Map<Class<?>, Object> configs;

    ConfigStore(Path dataDirectory) {
        this.dataDirectory = dataDirectory;
        reload();
    }

    public <T> T get(Class<T> type) {
        Object config = configs.get(type);
        if (config == null) {
            throw new IllegalArgumentException(type.getName() + " is not a registered configuration");
        }
        return type.cast(config);
    }

    public Set<Class<?>> types() {
        return configs.keySet();
    }

    public void reload() {
        configs = Map.of(
                PunisherConfig.class, load("config.yml", PunisherConfig.class),
                DatabaseConfig.class, load("database.yml", DatabaseConfig.class),
                TemplatesConfig.class, load("templates.yml", TemplatesConfig.class),
                MessagesConfig.class, load("messages.yml", MessagesConfig.class));
    }

    private <T> T load(String fileName, Class<T> type) {
        return YamlConfigurations.update(dataDirectory.resolve(fileName), type);
    }
}
