package coffee.cobalt.punisher.bukkit.punishment;

import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.redis.pubsub.impl.PunishmentNotificationPacket;
import com.google.inject.Singleton;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Singleton
public final class MuteCache {

    private final Map<UUID, CompletableFuture<Optional<PunishmentNotificationPacket>>> mutes = new ConcurrentHashMap<>();

    public CompletableFuture<Optional<PunishmentNotificationPacket>> loading(UUID player) {
        CompletableFuture<Optional<PunishmentNotificationPacket>> mute = new CompletableFuture<>();
        mutes.put(player, mute);
        return mute;
    }

    public void evict(UUID player) {
        mutes.remove(player);
    }

    public Optional<PunishmentNotificationPacket> get(UUID player) {
        CompletableFuture<Optional<PunishmentNotificationPacket>> mute = mutes.get(player);
        return mute == null ? Optional.empty() : mute.getNow(Optional.empty()).filter(packet -> packet.getPunishment().isActive());
    }

    public void update(PunishmentNotificationPacket packet) {
        Punishment punishment = packet.getPunishment();
        if (!PunishmentType.MUTE.equals(punishment.type())) return;

        mutes.computeIfPresent(punishment.target(), (player, current) -> CompletableFuture.completedFuture(punishment.isRevoked() ? Optional.empty() : Optional.of(packet)));
    }
}
