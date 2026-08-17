package coffee.cobalt.punisher.bukkit;

import coffee.cobalt.punisher.common.CobaltModule;
import com.google.inject.AbstractModule;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class BukkitModule extends AbstractModule {

    private final CobaltPunisherBukkit plugin;

    @Override
    public void configure() {
        bind(CobaltPunisherBukkit.class).toInstance(plugin);

        install(new CobaltModule(plugin.getDataFolder().toPath()));
    }
}
