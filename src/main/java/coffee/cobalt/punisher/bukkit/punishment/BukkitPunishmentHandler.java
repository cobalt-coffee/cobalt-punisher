package coffee.cobalt.punisher.bukkit.punishment;

import coffee.cobalt.punisher.api.event.EventBus;
import coffee.cobalt.punisher.api.event.PunishmentIssuedEvent;
import coffee.cobalt.punisher.api.event.PunishmentResyncEvent;
import coffee.cobalt.punisher.api.event.PunishmentRevokedEvent;
import coffee.cobalt.punisher.api.punishment.Punishment;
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
    private final EventBus events;

    @Override
    public void resync() {
        AsyncPlayerPreLoginListener listener = preLogin.get();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            listener.load(player.getUniqueId());
        }
        events.post(new PunishmentResyncEvent());
    }

    @Override
    public void handle(PunishmentNotificationPacket packet) {
        mutes.update(packet);

        Punishment punishment = packet.getPunishment();
        events.post(punishment.isRevoked()
                ? new PunishmentRevokedEvent(punishment, packet.getTargetName(), packet.getIssuerName())
                : new PunishmentIssuedEvent(punishment, packet.getTargetName(), packet.getIssuerName()));
    }
}
