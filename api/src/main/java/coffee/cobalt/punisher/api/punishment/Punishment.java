/*
 * CobaltPunisher - a network-wide ban/mute/kick plugin for Minecraft
 * Copyright (C) 2026  Cobalt Coffee (Mio and Justus)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package coffee.cobalt.punisher.api.punishment;

import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.UUID;

/**
 * A snapshot of one punishment as the database held it when you got it. It doesn't change when the
 * punishment is lifted later, so ask {@link coffee.cobalt.punisher.api.CobaltPunisherApi#activePunishment}
 * when you need the current state.
 *
 * @param id snowflake-style identifier, unique across servers
 * @param target the punished player
 * @param issuer the staff member who issued it, or null for console
 * @param reason the reason shown to the player
 * @param server the server the punishment was issued on
 * @param expiresAt when it runs out, or null if permanent or {@linkplain PunishmentType#oneShot() one-shot}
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

    /**
     * Compares against the current time, so the answer can change while you hold this object.
     *
     * @return true once {@link #expiresAt()} has passed, always false for a permanent punishment
     */
    public boolean hasExpired() {
        return expiresAt != null && !expiresAt.isAfter(Instant.now());
    }

    /**
     * Expiry is checked live, but a lift that happened after this snapshot was taken is not seen here.
     *
     * @return true if the punishment is in force: not lifted, not expired, and not of a
     *         {@linkplain PunishmentType#oneShot() one-shot} type such as a kick
     */
    public boolean isActive() {
        return !type.oneShot() && !isRevoked() && !hasExpired();
    }
}
