package coffee.cobalt.punisher.velocity.punishment;

import coffee.cobalt.punisher.api.event.EventBus;
import coffee.cobalt.punisher.api.event.PunishmentIssuedEvent;
import coffee.cobalt.punisher.api.event.PunishmentResyncEvent;
import coffee.cobalt.punisher.api.event.PunishmentRevokedEvent;
import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.config.impl.MessagesConfig;
import coffee.cobalt.punisher.common.config.impl.PunisherConfig;
import coffee.cobalt.punisher.common.redis.pubsub.impl.PunishmentNotificationPacket;
import coffee.cobalt.punisher.velocity.listener.PostLoginListener;
import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class VelocityPunishmentHandler implements PunishmentNotificationPacket.Handler {

    private final ProxyServer proxy;
    private final ConfigStore configs;
    private final PunisherConfig config;
    private final Provider<PostLoginListener> postLogin;
    private final EventBus events;

    @Override
    public void resync() {
        PostLoginListener listener = postLogin.get();
        for (Player player : proxy.getAllPlayers()) {
            listener.recheck(player);
        }
        events.post(new PunishmentResyncEvent());
    }

    @Override
    public void handle(PunishmentNotificationPacket packet) {
        MessagesConfig messages = configs.get(MessagesConfig.class);
        Punishment punishment = packet.getPunishment();
        TagResolver placeholders = messages.placeholders(packet);

        if (!punishment.isRevoked() && (PunishmentType.BAN.equals(punishment.type()) || PunishmentType.KICK.equals(punishment.type()))) {
            Component screen = messages.render(messages.playerMessage(punishment), placeholders);
            long delay = PunishmentType.BAN.equals(punishment.type()) ? config.getBanDisconnectDelayMillis() : 0L;
            CompletableFuture.delayedExecutor(delay, TimeUnit.MILLISECONDS).execute(() -> proxy.getPlayer(punishment.target()).ifPresent(player -> player.disconnect(screen)));
        }

        Component notification = messages.render(messages.notification(punishment), placeholders);
        boolean everyone = packet.isBroadcast() && !punishment.isRevoked();

        UUID actor = punishment.isRevoked() ? punishment.revokedBy() : punishment.issuer();

        proxy.getConsoleCommandSource().sendMessage(notification);
        for (Player player : proxy.getAllPlayers()) {
            if (everyone || player.getUniqueId().equals(actor) || player.hasPermission("cobaltpunisher.notify")) {
                player.sendMessage(notification);
            }
        }

        events.post(punishment.isRevoked()
                ? new PunishmentRevokedEvent(punishment, packet.getTargetName(), packet.getIssuerName())
                : new PunishmentIssuedEvent(punishment, packet.getTargetName(), packet.getIssuerName()));
    }
}
