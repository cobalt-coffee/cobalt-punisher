package coffee.cobalt.punisher.api.player;

import java.util.UUID;

/**
 * A player who joined through the proxy at least once. CobaltPunisher remembers them so staff can
 * punish them by name while they are offline.
 *
 * @param name the name they used on their most recent login
 */
public record KnownPlayer(UUID uuid, String name) {
}
