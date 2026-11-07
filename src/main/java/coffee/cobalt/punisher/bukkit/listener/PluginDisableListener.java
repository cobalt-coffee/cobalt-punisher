package coffee.cobalt.punisher.bukkit.listener;

import coffee.cobalt.punisher.api.event.EventBus;
import com.google.inject.Inject;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;

@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class PluginDisableListener implements Listener {

    private final EventBus events;

    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        events.unregisterAll(event.getPlugin().getClass().getClassLoader());
    }
}
