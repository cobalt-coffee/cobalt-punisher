package coffee.cobalt.punisher.apitest.velocity.listener;

import coffee.cobalt.punisher.api.event.velocity.PunishmentIssuedEvent;
import coffee.cobalt.punisher.api.punishment.Punishment;
import com.velocitypowered.api.event.Subscribe;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;

@RequiredArgsConstructor
public final class PunishmentIssuedListener {

    private final Logger logger;

    @Subscribe
    public void onPunishmentIssued(PunishmentIssuedEvent event) {
        Punishment punishment = event.getPunishment();
        logger.info("{} got a {} from {} for {}", event.getTargetName(), punishment.type(),
                event.getIssuerName() != null ? event.getIssuerName() : "console", punishment.reason());
    }
}
