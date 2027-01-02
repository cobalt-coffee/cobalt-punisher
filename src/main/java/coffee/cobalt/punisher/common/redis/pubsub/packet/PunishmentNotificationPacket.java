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
package coffee.cobalt.punisher.common.redis.pubsub.packet;

import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.redis.pubsub.proto.Packets;
import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.UUID;

@Getter
public class PunishmentNotificationPacket {

    private final Punishment punishment;
    private final String targetName;

    private final @Nullable String issuerName;
    private final boolean broadcast;

    public PunishmentNotificationPacket(final Punishment punishment, final String targetName, @Nullable final String issuerName, final boolean broadcast) {
        this.punishment = punishment;
        this.targetName = targetName;
        this.issuerName = issuerName;
        this.broadcast = broadcast;
    }

    public Packets.punishment_notification toProto() {
        final Packets.punishment.Builder stored = Packets.punishment.newBuilder()
                .setId(punishment.id())
                .setTarget(toProto(punishment.target()))
                .setType(punishment.type().name())
                .setOneShot(punishment.type().oneShot())
                .setReason(punishment.reason())
                .setServer(punishment.server())
                .setIssuedAt(punishment.issuedAt().toEpochMilli());
        if (punishment.issuer() != null) stored.setIssuer(toProto(punishment.issuer()));
        if (punishment.expiresAt() != null) stored.setExpiresAt(punishment.expiresAt().toEpochMilli());
        if (punishment.revokedAt() != null) stored.setRevokedAt(punishment.revokedAt().toEpochMilli());
        if (punishment.revokedBy() != null) stored.setRevokedBy(toProto(punishment.revokedBy()));

        final Packets.punishment_notification.Builder notification = Packets.punishment_notification.newBuilder()
                .setPunishment(stored)
                .setTargetName(targetName)
                .setBroadcast(broadcast);
        if (issuerName != null) notification.setIssuerName(issuerName);

        return notification.build();
    }

    public static PunishmentNotificationPacket fromProto(final Packets.punishment_notification notification) {
        final Packets.punishment stored = notification.getPunishment();
        final Punishment punishment = new Punishment(
                stored.getId(),
                fromProto(stored.getTarget()),
                stored.hasIssuer() ? fromProto(stored.getIssuer()) : null,
                new PunishmentType(stored.getType(), stored.getOneShot()),
                stored.getReason(),
                stored.getServer(),
                Instant.ofEpochMilli(stored.getIssuedAt()),
                stored.hasExpiresAt() ? Instant.ofEpochMilli(stored.getExpiresAt()) : null,
                stored.hasRevokedAt() ? Instant.ofEpochMilli(stored.getRevokedAt()) : null,
                stored.hasRevokedBy() ? fromProto(stored.getRevokedBy()) : null
        );

        return new PunishmentNotificationPacket(
                punishment,
                notification.getTargetName(),
                notification.hasIssuerName() ? notification.getIssuerName() : null,
                notification.getBroadcast()
        );
    }

    private static Packets.uuid toProto(final UUID uuid) {
        return Packets.uuid.newBuilder()
                .setMostSignificantBits(uuid.getMostSignificantBits())
                .setLeastSignificantBits(uuid.getLeastSignificantBits())
                .build();
    }

    private static UUID fromProto(final Packets.uuid uuid) {
        return new UUID(uuid.getMostSignificantBits(), uuid.getLeastSignificantBits());
    }

    public interface Handler {
        void handle(PunishmentNotificationPacket packet);

        void resync();
    }
}
