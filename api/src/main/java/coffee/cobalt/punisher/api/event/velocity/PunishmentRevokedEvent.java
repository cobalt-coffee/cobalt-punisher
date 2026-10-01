package coffee.cobalt.punisher.api.event.velocity;

import coffee.cobalt.punisher.api.punishment.Punishment;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.Nullable;

// Fired when a ban or mute is lifted. Not fired when one expires.
@Getter
@RequiredArgsConstructor
public class PunishmentRevokedEvent {

    private final Punishment punishment;
    private final String targetName;
    private final @Nullable String revokerName;
}
