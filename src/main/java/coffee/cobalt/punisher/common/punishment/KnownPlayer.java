package coffee.cobalt.punisher.common.punishment;

import java.util.UUID;

// A player the network has seen log in, remembered so staff can punish them by name while they are offline.
public record KnownPlayer(UUID uuid, String name) {
}
