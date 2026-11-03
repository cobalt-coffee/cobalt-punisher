package coffee.cobalt.punisher.api.event;

import coffee.cobalt.punisher.api.punishment.Punishment;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.ApiStatus;

/**
 * Posted on the proxy a player tried to join through when their login is refused because of a
 * ban, only there and not on other servers. The login is already refused, so the event can't be
 * cancelled.
 * <p>
 * Listeners run on CobaltPunisher's database thread, and the login is held until they return, so
 * keep them quick.
 */
@Getter
@RequiredArgsConstructor(onConstructor_ = @ApiStatus.Internal)
public class BannedLoginAttemptEvent {

    /**
     * The ban in force. Its {@link Punishment#target()} is the player.
     */
    private final Punishment punishment;

    /**
     * The name the player tried to log in with.
     */
    private final String playerName;
}
