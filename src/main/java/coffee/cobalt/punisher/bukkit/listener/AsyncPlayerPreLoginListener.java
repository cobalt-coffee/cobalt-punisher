package coffee.cobalt.punisher.bukkit.listener;

import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.bukkit.punishment.MuteCache;
import coffee.cobalt.punisher.common.punishment.PunishmentService;
import coffee.cobalt.punisher.common.redis.pubsub.impl.PunishmentNotificationPacket;
import com.google.inject.Inject;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class AsyncPlayerPreLoginListener implements Listener {

    private static final Logger LOGGER = LoggerFactory.getLogger(AsyncPlayerPreLoginListener.class);

    private final PunishmentService service;
    private final MuteCache mutes;

    public CompletableFuture<Void> load(UUID player) {
        CompletableFuture<Optional<PunishmentNotificationPacket>> mute = mutes.loading(player);

        return service.describeActive(player, PunishmentType.MUTE)
                .exceptionally(failure -> {
                    LOGGER.error("Could not load the mute of {}, letting them chat until they rejoin", player, failure);
                    return Optional.empty();
                })
                .thenAccept(mute::complete);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) return;

        load(event.getUniqueId()).join();
    }
}
