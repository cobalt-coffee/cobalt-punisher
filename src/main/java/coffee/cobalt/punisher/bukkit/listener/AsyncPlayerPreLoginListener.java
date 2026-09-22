package coffee.cobalt.punisher.bukkit.listener;

import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.bukkit.CobaltPunisherBukkit;
import coffee.cobalt.punisher.bukkit.punishment.MuteCache;
import coffee.cobalt.punisher.common.punishment.PunishmentService;
import com.google.inject.Inject;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class AsyncPlayerPreLoginListener implements Listener {

    private final CobaltPunisherBukkit plugin;
    private final PunishmentService service;
    private final MuteCache mutes;

    public CompletableFuture<Void> load(UUID player) {
        return service.describeActive(player, PunishmentType.MUTE)
                .thenAccept(mute -> mutes.put(player, mute.orElse(null)))
                .exceptionally(failure -> {
                    plugin.getSLF4JLogger().error("Could not load the mute of {}, letting them chat until they rejoin", player, failure);
                    mutes.put(player, null);
                    return null;
                });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) return;

        load(event.getUniqueId()).join();
    }
}
