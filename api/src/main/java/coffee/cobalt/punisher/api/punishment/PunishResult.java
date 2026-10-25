package coffee.cobalt.punisher.api.punishment;

/**
 * What {@link coffee.cobalt.punisher.api.CobaltPunisherApi#punish} did.
 *
 * @param punishment the new punishment if it was issued, otherwise the one already in force
 */
public record PunishResult(Status status, Punishment punishment) {

    public static PunishResult issued(Punishment punishment) {
        return new PunishResult(Status.ISSUED, punishment);
    }

    public static PunishResult alreadyPunished(Punishment active) {
        return new PunishResult(Status.ALREADY_PUNISHED, active);
    }

    public enum Status {
        ISSUED,
        /**
         * The target already had a punishment of this type in force, so nothing was stored.
         */
        ALREADY_PUNISHED
    }
}
