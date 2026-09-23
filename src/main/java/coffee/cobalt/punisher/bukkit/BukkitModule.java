package coffee.cobalt.punisher.bukkit;

import coffee.cobalt.punisher.bukkit.punishment.MuteCache;
import coffee.cobalt.punisher.common.CobaltModule;
import coffee.cobalt.punisher.common.redis.pubsub.impl.PunishmentNotificationPacket;
import com.google.inject.AbstractModule;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class BukkitModule extends AbstractModule {

    private final CobaltPunisherBukkit plugin;

    @Override
    public void configure() {
        bind(CobaltPunisherBukkit.class).toInstance(plugin);
        bind(PunishmentNotificationPacket.Handler.class).to(MuteCache.class);

        install(new CobaltModule(plugin.getDataFolder().toPath()));
    }
}
