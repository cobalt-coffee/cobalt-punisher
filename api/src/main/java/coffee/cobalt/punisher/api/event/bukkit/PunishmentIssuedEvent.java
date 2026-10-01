package coffee.cobalt.punisher.api.event.bukkit;

import coffee.cobalt.punisher.api.punishment.Punishment;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

// Called async on every server, wherever the punishment was issued. Not cancellable: it is already in force.
@Getter
public class PunishmentIssuedEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Punishment punishment;
    private final String targetName;
    private final @Nullable String issuerName;

    @ApiStatus.Internal
    public PunishmentIssuedEvent(Punishment punishment, String targetName, @Nullable String issuerName) {
        super(!Bukkit.isPrimaryThread());
        this.punishment = punishment;
        this.targetName = targetName;
        this.issuerName = issuerName;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
