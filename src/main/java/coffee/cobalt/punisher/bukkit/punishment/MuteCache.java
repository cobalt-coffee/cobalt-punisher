package coffee.cobalt.punisher.bukkit.punishment;

import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.redis.pubsub.impl.PunishmentNotificationPacket;
import com.google.inject.Singleton;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Singleton
public final class MuteCache implements PunishmentNotificationPacket.Handler {

    private final Map<UUID, Optional<PunishmentNotificationPacket>> mutes = new ConcurrentHashMap<>();

    public void put(UUID player, @Nullable PunishmentNotificationPacket mute) {
        mutes.put(player, Optional.ofNullable(mute));
    }

    public void evict(UUID player) {
        mutes.remove(player);
    }

    public Optional<PunishmentNotificationPacket> get(UUID player) {
        return mutes.getOrDefault(player, Optional.empty()).filter(mute -> mute.getPunishment().isActive());
    }

    @Override
    public void handle(PunishmentNotificationPacket packet) {
        Punishment punishment = packet.getPunishment();
        if (punishment.type() != PunishmentType.MUTE) return;

        mutes.computeIfPresent(punishment.target(), (player, current) -> punishment.isRevoked() ? Optional.empty() : Optional.of(packet));
    }
}
