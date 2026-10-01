package coffee.cobalt.punisher.api.event.velocity;

import coffee.cobalt.punisher.api.punishment.Punishment;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.Nullable;

// Fired for every punishment on the network. Not cancellable: it is already in force.
@Getter
@RequiredArgsConstructor
public class PunishmentIssuedEvent {

    private final Punishment punishment;
    private final String targetName;
    private final @Nullable String issuerName;
}
