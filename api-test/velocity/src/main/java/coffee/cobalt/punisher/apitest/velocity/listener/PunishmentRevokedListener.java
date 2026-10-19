package coffee.cobalt.punisher.apitest.velocity.listener;

import coffee.cobalt.punisher.api.event.velocity.PunishmentRevokedEvent;
import com.velocitypowered.api.event.Subscribe;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;

@RequiredArgsConstructor
public final class PunishmentRevokedListener {

    private final Logger logger;

    @Subscribe
    public void onPunishmentRevoked(PunishmentRevokedEvent event) {
        logger.info("{} lifted the {} of {}", event.getRevokerName() != null ? event.getRevokerName() : "console",
                event.getPunishment().type(), event.getTargetName());
    }
}
