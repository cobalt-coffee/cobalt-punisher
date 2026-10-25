package coffee.cobalt.punisher.api.event.velocity;

import coffee.cobalt.punisher.api.punishment.Punishment;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.Nullable;

/**
 * Fired once on every proxy when a ban or mute is lifted by hand. A punishment that runs out on its
 * own doesn't fire it. The punishment carries {@link Punishment#revokedAt()} and
 * {@link Punishment#revokedBy()}.
 */
@Getter
@RequiredArgsConstructor
public class PunishmentRevokedEvent {

    private final Punishment punishment;

    /**
     * The player's last known name, or their UUID as a string if they never joined through the proxy.
     */
    private final String targetName;

    /**
     * Null when the console lifted it, otherwise the staff member's last known name or their UUID as a string.
     */
    private final @Nullable String revokerName;
}
