package coffee.cobalt.punisher.api.punishment;

public enum PunishmentType {

    MUTE, // Blocks regular chat on the backends. Muted players can still run commands.
    BAN, // Disconnects the player and refuses their logins while it is in force.
    KICK // Disconnects the player once. A kick is never in force and is only kept for the history.
}
