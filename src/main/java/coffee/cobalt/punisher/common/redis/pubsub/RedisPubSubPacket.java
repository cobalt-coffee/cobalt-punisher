package coffee.cobalt.punisher.common.redis.pubsub;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter(AccessLevel.PACKAGE)
public abstract class RedisPubSubPacket {

    private String name;
    private String source;

    public abstract void onReceive();

    // returns the amount of servers that received the packet
    public long publish() {
        final RedisSubService service = RedisSubService.getInstance();
        if (service == null) {
            throw new IllegalStateException("No RedisSubService has been created yet");
        }

        return service.publish(this);
    }
}