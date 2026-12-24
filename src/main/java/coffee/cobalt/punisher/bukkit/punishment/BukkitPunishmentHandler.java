package coffee.cobalt.punisher.bukkit.punishment;

import coffee.cobalt.punisher.bukkit.CobaltPunisherBukkit;
import coffee.cobalt.punisher.bukkit.listener.AsyncPlayerPreLoginListener;
import coffee.cobalt.punisher.common.redis.pubsub.impl.PunishmentNotificationPacket;
import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;

@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class BukkitPunishmentHandler implements PunishmentNotificationPacket.Handler {

    private final CobaltPunisherBukkit plugin;
    private final MuteCache mutes;
    private final Provider<AsyncPlayerPreLoginListener> preLogin;

    @Override
    public void resync() {
        AsyncPlayerPreLoginListener listener = preLogin.get();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            listener.load(player.getUniqueId());
        }
    }

    @Override
    public void handle(PunishmentNotificationPacket packet) {
        mutes.update(packet);
    }
}
