package coffee.cobalt.punisher.api.punishment;

import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.UUID;

/**
 * @param id snowflake-style identifier, unique across servers
 * @param target the punished player
 * @param issuer the staff member who issued it, or null for console
 * @param reason the reason shown to the player
 * @param server the server the punishment was issued on
 * @param expiresAt when it runs out, or null if permanent
 * @param revokedAt when it was lifted by hand, or null if it never was
 * @param revokedBy who lifted it, or null for console or a punishment that still stands
 */
public record Punishment(
        long id,
        UUID target,
        @Nullable UUID issuer,
        PunishmentType type,
        String reason,
        String server,
        Instant issuedAt,
        @Nullable Instant expiresAt,
        @Nullable Instant revokedAt,
        @Nullable UUID revokedBy
) {

    public boolean isPermanent() {
        return expiresAt == null;
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public boolean hasExpired() {
        return expiresAt != null && !expiresAt.isAfter(Instant.now());
    }

    public boolean isActive() {
        return type != PunishmentType.KICK && !isRevoked() && !hasExpired();
    }
}
