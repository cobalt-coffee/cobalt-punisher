package coffee.cobalt.punisher.api.event.bukkit;

import coffee.cobalt.punisher.api.punishment.Punishment;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

/**
 * Called once on every server when a ban or mute is lifted by hand, whichever server lifted it.
 * A punishment that runs out on its own doesn't trigger it. The punishment carries
 * {@link Punishment#revokedAt()} and {@link Punishment#revokedBy()}.
 * <p>
 * It is called asynchronously on CobaltPunisher's database or Redis thread. Keep listeners quick,
 * because a slow one holds that thread up.
 */
@Getter
public class PunishmentRevokedEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Punishment punishment;

    /**
     * The player's last known name, or their UUID as a string if they never joined through the proxy.
     */
    private final String targetName;

    /**
     * Null when the console lifted it, otherwise the staff member's last known name or their UUID as a string.
     */
    private final @Nullable String revokerName;

    @ApiStatus.Internal
    public PunishmentRevokedEvent(Punishment punishment, String targetName, @Nullable String revokerName) {
        super(!Bukkit.isPrimaryThread());
        this.punishment = punishment;
        this.targetName = targetName;
        this.revokerName = revokerName;
    }

    @Override
    public @NonNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
