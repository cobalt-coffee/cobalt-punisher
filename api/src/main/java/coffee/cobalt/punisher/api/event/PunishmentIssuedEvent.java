package coffee.cobalt.punisher.api.event;

import coffee.cobalt.punisher.api.punishment.Punishment;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

/**
 * Posted once on every server, the proxy and each backend, for each new punishment on the network,
 * kicks included, whichever server issued it. The punishment is already in force when this runs,
 * so the event can't be cancelled.
 * <p>
 * Listeners run on CobaltPunisher's database or Redis thread. Keep them quick, because a slow one
 * holds that thread up.
 */
@Getter
@RequiredArgsConstructor(onConstructor_ = @ApiStatus.Internal)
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
