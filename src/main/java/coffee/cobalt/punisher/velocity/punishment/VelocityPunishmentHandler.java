package coffee.cobalt.punisher.velocity.punishment;

import coffee.cobalt.punisher.api.event.velocity.PunishmentIssuedEvent;
import coffee.cobalt.punisher.api.event.velocity.PunishmentRevokedEvent;
import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.config.impl.MessagesConfig;
import coffee.cobalt.punisher.common.redis.pubsub.impl.PunishmentNotificationPacket;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.UUID;

@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class VelocityPunishmentHandler implements PunishmentNotificationPacket.Handler {

    private final ProxyServer proxy;
    private final MessagesConfig messages;

    @Override
    public void handle(PunishmentNotificationPacket packet) {
        Punishment punishment = packet.getPunishment();
        TagResolver placeholders = messages.placeholders(packet);

        if (!punishment.isRevoked() && punishment.type() != PunishmentType.MUTE) {
            proxy.getPlayer(punishment.target()).ifPresent(player -> player.disconnect(messages.render(messages.playerMessage(punishment), placeholders)));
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

        proxy.getEventManager().fireAndForget(punishment.isRevoked()
                ? new PunishmentRevokedEvent(punishment, packet.getTargetName(), packet.getIssuerName())
                : new PunishmentIssuedEvent(punishment, packet.getTargetName(), packet.getIssuerName()));
    }
}
