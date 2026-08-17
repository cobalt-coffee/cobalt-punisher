package coffee.cobalt.punisher.common;

import com.google.inject.AbstractModule;
import lombok.AllArgsConstructor;

import java.nio.file.Path;

@AllArgsConstructor
public class CobaltModule extends AbstractModule {

    private final Path dataDirectory;

    @Override
    public void configure() {
        // Shared sub-modules go here, e.g.
        //   install(new ConfigModule(CobaltModule.class, dataDirectory));
        //   install(new DatabaseModule(dataDirectory));
        //   install(new PunishmentModule());
    }
}
