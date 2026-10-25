package coffee.cobalt.punisher.api.event.velocity;

import coffee.cobalt.punisher.api.punishment.Punishment;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.Nullable;

/**
 * Fired once on every proxy for each new punishment on the network, kicks included. The punishment
 * is already in force when this runs, so the event can't be cancelled.
 */
@Getter
@RequiredArgsConstructor
public class PunishmentIssuedEvent {

    private final Punishment punishment;

    /**
     * The player's last known name, or their UUID as a string if they never joined through the proxy.
     */
    private final String targetName;

    /**
     * Null when the console issued it, otherwise the staff member's last known name or their UUID as a string.
     */
    private final @Nullable String issuerName;
}
