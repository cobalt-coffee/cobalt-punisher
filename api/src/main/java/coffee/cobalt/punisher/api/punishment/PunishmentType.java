package coffee.cobalt.punisher.api.punishment;

/**
 * The name is what makes two types equal on every server, so compare them with {@code equals},
 * never {@code ==}: a type that came from the database or Redis is a different object from your constant.
 * <p>
 * A plugin adds its own kind of punishment by creating a type with its own name. CobaltPunisher stores,
 * escalates and announces it and lists it in the history, but it only enforces {@link #MUTE}, {@link #BAN}
 * and {@link #KICK}. Enforcing yours is up to your plugin, through the issued and revoked events
 * or by extending {@link CustomPunishment}, which does the bookkeeping for you.
 * <p>
 * {@code templates.yml} is per server, so each server that calls
 * {@link coffee.cobalt.punisher.api.CobaltPunisherApi#punish} needs entries with {@code types: [THE_NAME]}.
 *
 * @param name 1 to 16 characters of {@code A-Z}, {@code 0-9} and {@code _}
 */
public record PunishmentType(String name) {

    /**
     * Blocks regular chat on the backends. Muted players can still run commands.
     */
    public static final PunishmentType MUTE = new PunishmentType("MUTE");

    /**
     * Disconnects the player and refuses their logins while it is in force.
     */
    public static final PunishmentType BAN = new PunishmentType("BAN");

    /**
     * Disconnects the player once. A kick is never in force and is only kept for the history.
     */
    public static final PunishmentType KICK = new PunishmentType("KICK");

    public PunishmentType {
        // The bound comes from the type VARCHAR(16) column.
        if (!name.matches("[A-Z0-9_]{1,16}")) {
            throw new IllegalArgumentException("'" + name + "' is not a punishment type, use 1 to 16 characters of A-Z, 0-9 and _");
        }
    }

    @Override
    public String toString() {
        return name;
    }
}
