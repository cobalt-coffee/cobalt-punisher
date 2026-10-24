package coffee.cobalt.punisher.common.config;

import com.google.inject.AbstractModule;
import lombok.AllArgsConstructor;

import java.nio.file.Path;

@AllArgsConstructor
public final class ConfigModule extends AbstractModule {

    private final Path dataDirectory;

    @Override
    protected void configure() {
        ConfigStore store = new ConfigStore(dataDirectory);
        bind(ConfigStore.class).toInstance(store);
        store.types().forEach(type -> bindConfig(type, store));
    }

    private <T> void bindConfig(Class<T> type, ConfigStore store) {
        bind(type).toProvider(() -> store.get(type));
    }
}
