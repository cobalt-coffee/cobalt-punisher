package coffee.cobalt.punisher.apitest.bukkit.listener;

import coffee.cobalt.punisher.api.event.bukkit.PunishmentRevokedEvent;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.slf4j.Logger;

@RequiredArgsConstructor
public final class PunishmentRevokedListener implements Listener {

    private final Logger logger;

    @EventHandler
    public void onPunishmentRevoked(PunishmentRevokedEvent event) {
        logger.info("{} lifted the {} of {}", event.getRevokerName() != null ? event.getRevokerName() : "console",
                event.getPunishment().type(), event.getTargetName());
    }
}
