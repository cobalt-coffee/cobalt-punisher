package coffee.cobalt.punisher.api.punishment;

public enum PunishmentType {

    /**
     * Blocks regular chat on the backends. Muted players can still run commands.
     */
    MUTE,

    /**
     * Disconnects the player and refuses their logins while it is in force.
     */
    BAN,

    /**
     * Disconnects the player once. A kick is never in force and is only kept for the history.
     */
    KICK
}
