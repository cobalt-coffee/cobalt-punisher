package coffee.cobalt.punisher.bukkit.listener;

import coffee.cobalt.punisher.api.event.EventBus;
import coffee.cobalt.punisher.api.event.MutedChatAttemptEvent;
import coffee.cobalt.punisher.bukkit.punishment.MuteCache;
import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.config.impl.MessagesConfig;
import com.google.inject.Inject;
import io.papermc.paper.event.player.AsyncChatEvent;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class AsyncChatListener implements Listener {

    private final MuteCache mutes;
    private final ConfigStore configs;
    private final EventBus events;

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        MessagesConfig messages = configs.get(MessagesConfig.class);
        mutes.get(event.getPlayer().getUniqueId()).ifPresent(mute -> {
            event.setCancelled(true);
            event.getPlayer().sendMessage(messages.render(messages.playerMessage(mute.getPunishment()), messages.placeholders(mute)));
            events.post(new MutedChatAttemptEvent(mute.getPunishment(), event.getPlayer().getName(), event.message()));
        });
    }
}
