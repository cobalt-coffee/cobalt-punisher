package coffee.cobalt.punisher.api.event;

import lombok.NoArgsConstructor;
import org.jetbrains.annotations.ApiStatus;

/**
 * Posted on this server whenever it has just (re)subscribed to Redis. Issued and revoked events
 * sent while it was disconnected are lost, so anything cached from them may be out of date.
 */
@NoArgsConstructor(onConstructor_ = @ApiStatus.Internal)
public class PunishmentResyncEvent {
}
