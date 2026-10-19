package coffee.cobalt.punisher.apitest.bukkit.listener;

import coffee.cobalt.punisher.api.event.bukkit.PunishmentIssuedEvent;
import coffee.cobalt.punisher.api.punishment.Punishment;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.slf4j.Logger;

@RequiredArgsConstructor
public final class PunishmentIssuedListener implements Listener {

    private final Logger logger;

    @EventHandler
    public void onPunishmentIssued(PunishmentIssuedEvent event) {
        Punishment punishment = event.getPunishment();
        logger.info("{} got a {} from {} for {}", event.getTargetName(), punishment.type(),
                event.getIssuerName() != null ? event.getIssuerName() : "console", punishment.reason());
    }
}
