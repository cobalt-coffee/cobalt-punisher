package coffee.cobalt.punisher.bukkit.listener;

import coffee.cobalt.punisher.bukkit.punishment.MuteCache;
import com.google.inject.Inject;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class PlayerQuitListener implements Listener {

    private final MuteCache mutes;

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        mutes.evict(event.getPlayer().getUniqueId());
    }
}
