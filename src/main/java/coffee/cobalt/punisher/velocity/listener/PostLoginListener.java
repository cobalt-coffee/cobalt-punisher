package coffee.cobalt.punisher.velocity.listener;

import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.config.impl.MessagesConfig;
import coffee.cobalt.punisher.common.punishment.PunishmentService;
import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.proxy.Player;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class PostLoginListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(PostLoginListener.class);

    private final PunishmentService service;
    private final ConfigStore configs;

    @Subscribe
    public void onPostLogin(PostLoginEvent event) {
        Player player = event.getPlayer();
        service.recordPlayer(player.getUniqueId(), player.getUsername());

        // A ban issued after LoginListener looked but before the player was registered found nobody to disconnect.
        // From here on the notification handler sees them, so one more lookup closes that gap.
        recheck(player);
    }

    public void recheck(Player player) {
        MessagesConfig messages = configs.get(MessagesConfig.class);
        service.describeActive(player.getUniqueId(), PunishmentType.BAN).whenComplete((ban, failure) -> {
            if (failure != null) {
                LOGGER.error("Could not recheck whether {} is banned", player.getUsername(), failure);
                return;
            }

            ban.ifPresent(packet -> player.disconnect(messages.render(messages.playerMessage(packet.getPunishment()), messages.placeholders(packet))));
        });
    }
}
