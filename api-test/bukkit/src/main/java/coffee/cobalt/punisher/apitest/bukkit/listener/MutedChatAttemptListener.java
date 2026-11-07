package coffee.cobalt.punisher.apitest.bukkit.listener;

import coffee.cobalt.punisher.api.event.MutedChatAttemptEvent;
import coffee.cobalt.punisher.api.event.Subscribe;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.slf4j.Logger;

@RequiredArgsConstructor
public final class MutedChatAttemptListener {

    private final Logger logger;

    @Subscribe
    public void onMutedChatAttempt(MutedChatAttemptEvent event) {
        logger.info("{} tried to chat while muted: {}", event.getPlayerName(), PlainTextComponentSerializer.plainText().serialize(event.getMessage()));
    }
}
