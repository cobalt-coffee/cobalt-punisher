package coffee.cobalt.punisher.api.event;

import coffee.cobalt.punisher.api.punishment.Punishment;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.ApiStatus;

/**
 * Posted on the backend where a muted player tried to send a chat message, only there and not on
 * other servers. The message is already blocked, so the event can't be cancelled.
 * <p>
 * Listeners run on the thread Paper handles the chat on, which is usually not the main thread.
 */
@Getter
@RequiredArgsConstructor(onConstructor_ = @ApiStatus.Internal)
public class MutedChatAttemptEvent {

    /**
     * The mute in force. Its {@link Punishment#target()} is the player.
     */
    private final Punishment punishment;

    private final String playerName;

    private final Component message;
}
