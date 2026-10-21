package coffee.cobalt.punisher.common.redis.pubsub.impl;

import coffee.cobalt.punisher.api.punishment.Punishment;
import lombok.Getter;
import org.jetbrains.annotations.Nullable;

@Getter
public class PunishmentNotificationPacket {

    private Punishment punishment;
    private String targetName;

    private @Nullable String issuerName;
    private boolean broadcast;

    public PunishmentNotificationPacket(Punishment punishment, String targetName, @Nullable String issuerName, boolean broadcast) {
        this.punishment = punishment;
        this.targetName = targetName;
        this.issuerName = issuerName;
        this.broadcast = broadcast;
    }

    private PunishmentNotificationPacket() {
    }

    public interface Handler {
        void handle(PunishmentNotificationPacket packet);

        void resync();
    }
}
