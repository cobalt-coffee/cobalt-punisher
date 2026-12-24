package coffee.cobalt.punisher.common.punishment;

import coffee.cobalt.punisher.api.event.EventBus;
import coffee.cobalt.punisher.api.event.PunishmentIssuedEvent;
import coffee.cobalt.punisher.api.event.PunishmentResyncEvent;
import coffee.cobalt.punisher.api.event.PunishmentRevokedEvent;
import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.common.redis.pubsub.impl.PunishmentNotificationPacket;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Consumer;

/**
 * Tells the network about a stored punishment. Each server applies it through its platform's
 * {@link PunishmentNotificationPacket.Handler} first and posts the event second, so a listener
 * always sees the new state.
 */
@RequiredArgsConstructor
public final class PunishmentAnnouncer {

    private static final Logger LOGGER = LoggerFactory.getLogger(PunishmentAnnouncer.class);

    private final PunishmentNotificationPacket.Handler handler;
    private final EventBus events;
    private final Consumer<PunishmentNotificationPacket> publisher;

    public void announce(PunishmentNotificationPacket packet) {
        receive(packet);

        Punishment punishment = packet.getPunishment();
        try {
            publisher.accept(packet);
        } catch (RuntimeException exception) {
            LOGGER.error("Stored {} {} but could not tell the other servers about it", punishment.type(), punishment.id(), exception);
        }
    }

    public void receive(PunishmentNotificationPacket packet) {
        Punishment punishment = packet.getPunishment();
        try {
            handler.handle(packet);
        } catch (RuntimeException exception) {
            LOGGER.error("Could not fully apply {} {} on this server", punishment.type(), punishment.id(), exception);
        }

        events.post(punishment.isRevoked()
                ? new PunishmentRevokedEvent(punishment, packet.getTargetName(), packet.getIssuerName())
                : new PunishmentIssuedEvent(punishment, packet.getTargetName(), packet.getIssuerName()));
    }

    public void resync() {
        handler.resync();
        events.post(new PunishmentResyncEvent());
    }
}
