package coffee.cobalt.punisher.api.event.bukkit;

import coffee.cobalt.punisher.api.punishment.Punishment;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

// Called async on every server when a ban or mute is lifted. Not called when one expires.
@Getter
public class PunishmentRevokedEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Punishment punishment;
    private final String targetName;
    private final @Nullable String revokerName;

    @ApiStatus.Internal
    public PunishmentRevokedEvent(Punishment punishment, String targetName, @Nullable String revokerName) {
        super(!Bukkit.isPrimaryThread());
        this.punishment = punishment;
        this.targetName = targetName;
        this.revokerName = revokerName;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
