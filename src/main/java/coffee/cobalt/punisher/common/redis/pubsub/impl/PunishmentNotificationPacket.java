package coffee.cobalt.punisher.common.redis.pubsub.impl;

import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.common.redis.pubsub.RedisPubSubPacket;
import com.google.inject.Inject;
import lombok.AccessLevel;
import lombok.Getter;
import org.jetbrains.annotations.Nullable;

@Getter
public class PunishmentNotificationPacket extends RedisPubSubPacket {

    private Punishment punishment;
    private String targetName;

    private @Nullable String issuerName;
    private boolean broadcast;

    @Inject
    @Getter(AccessLevel.NONE)
    private transient Handler handler;

    public PunishmentNotificationPacket(Punishment punishment, String targetName, @Nullable String issuerName, boolean broadcast) {
        this.punishment = punishment;
        this.targetName = targetName;
        this.issuerName = issuerName;
        this.broadcast = broadcast;
    }

    private PunishmentNotificationPacket() {
    }

    @Override
    public void onReceive() {
        handler.handle(this);
    }

    public interface Handler {
        void handle(PunishmentNotificationPacket packet);

        void resync();
    }
}
