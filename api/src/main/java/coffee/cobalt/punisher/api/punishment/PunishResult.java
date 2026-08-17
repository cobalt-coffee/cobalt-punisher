package coffee.cobalt.punisher.api.punishment;

public record PunishResult(Status status, Punishment punishment) {

    public static PunishResult issued(Punishment punishment) {
        return new PunishResult(Status.ISSUED, punishment);
    }

    public static PunishResult alreadyPunished(Punishment active) {
        return new PunishResult(Status.ALREADY_PUNISHED, active);
    }

    public enum Status {
        ISSUED,
        ALREADY_PUNISHED
    }
}
