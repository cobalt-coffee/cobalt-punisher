package coffee.cobalt.punisher.bukkit;

import coffee.cobalt.punisher.bukkit.punishment.BukkitPunishmentHandler;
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
        bind(PunishmentNotificationPacket.Handler.class).to(BukkitPunishmentHandler.class);

        install(new CobaltModule(plugin.getDataFolder().toPath()));
    }
}
