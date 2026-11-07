package coffee.cobalt.punisher.apitest.velocity.listener;

import coffee.cobalt.punisher.api.event.BannedLoginAttemptEvent;
import coffee.cobalt.punisher.api.event.Subscribe;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;

@RequiredArgsConstructor
public final class BannedLoginAttemptListener {

    private final Logger logger;

    @Subscribe
    public void onBannedLoginAttempt(BannedLoginAttemptEvent event) {
        logger.info("{} tried to join while banned for {}", event.getPlayerName(), event.getPunishment().reason());
    }
}
