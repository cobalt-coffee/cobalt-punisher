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
package coffee.cobalt.punisher.velocity.litebans;

import coffee.cobalt.punisher.api.player.KnownPlayer;
import coffee.cobalt.punisher.api.punishment.Punishment;
import coffee.cobalt.punisher.api.punishment.PunishmentType;
import coffee.cobalt.punisher.common.config.ConfigStore;
import coffee.cobalt.punisher.common.config.impl.TemplatesConfig;
import coffee.cobalt.punisher.common.punishment.PunishmentRepository;
import com.google.inject.Inject;
import litebans.api.Database;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Copies LiteBans' tables through LiteBans' own connection, so it works with whatever database and
 * table prefix LiteBans is set up with. Running it again only adds what is missing.
 * <p>
 * Nothing is announced: every login reads the database anyway, and LiteBans keeps enforcing until
 * the restart that removes it.
 */
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class LiteBansImporter {

    private static final Logger LOGGER = LoggerFactory.getLogger(LiteBansImporter.class);
    private static final int CHUNK = 1000;

    private final PunishmentRepository punishments;
    private final ConfigStore configs;

    public Result run() throws SQLException {
        int players = importPlayers();
        int imported = 0;
        int skipped = 0;
        int ipBans = 0;

        for (Table table : Table.values()) {
            try (PreparedStatement statement = Database.get().prepareStatement("SELECT * FROM {" + table + "}"); ResultSet row = statement.executeQuery()) {
                List<Punishment> chunk = new ArrayList<>(CHUNK);
                while (row.next()) {
                    Punishment punishment = read(table, row);
                    if (punishment == null) {
                        skipped++;
                        continue;
                    }

                    if (punishment.isActive() && row.getBoolean("ipban")) ipBans++;
                    chunk.add(punishment);
                    if (chunk.size() == CHUNK) {
                        imported += punishments.insertMissing(chunk);
                        chunk.clear();
                    }
                }
                if (!chunk.isEmpty()) imported += punishments.insertMissing(chunk);
            }
        }

        if (ipBans > 0) {
            LOGGER.warn("{} active LiteBans punishments also covered the player's IP address, here they only cover the account", ipBans);
        }
        LOGGER.info("Imported {} punishments and {} players from LiteBans, skipped {} punishments", imported, players, skipped);
        return new Result(imported, players, skipped);
    }

    private int importPlayers() throws SQLException {
        int imported = 0;
        try (PreparedStatement statement = Database.get().prepareStatement("SELECT uuid, name, date FROM {history} ORDER BY date DESC"); ResultSet row = statement.executeQuery()) {
            LinkedHashMap<KnownPlayer, Instant> chunk = new LinkedHashMap<>();
            while (row.next()) {
                UUID uuid = uuid(row.getString("uuid"));
                if (uuid == null) continue;

                chunk.putIfAbsent(new KnownPlayer(uuid, row.getString("name")), row.getTimestamp("date").toInstant());
                if (chunk.size() == CHUNK) {
                    imported += punishments.insertMissingPlayers(chunk);
                    chunk.clear();
                }
            }
            if (!chunk.isEmpty()) imported += punishments.insertMissingPlayers(chunk);
        }
        return imported;
    }

    private @Nullable Punishment read(Table table, ResultSet row) throws SQLException {
        long id = row.getLong("id");
        UUID target = uuid(row.getString("uuid"));
        if (target == null) {
            LOGGER.warn("Skipped #{} of LiteBans' {}: it names no account, only an IP address or an offline name", id, table);
            return null;
        }

        long time = row.getLong("time");
        long until = row.getLong("until");
        boolean kick = table == Table.KICKS;
        boolean lifted = !kick && isLifted(row, until);
        Timestamp liftedAt = lifted ? row.getTimestamp("removed_by_date") : null;
        String server = row.getString("server_origin");

        Punishment punishment = new Punishment(
                time << 20 | (long) table.ordinal() << 18 | id & 0x3FFFF,
                target,
                uuid(row.getString("banned_by_uuid")),
                table.type,
                reason(table.type, row.getString("reason")),
                server == null ? "litebans" : server,
                Instant.ofEpochMilli(time),
                kick || until <= 0 ? null : Instant.ofEpochMilli(until),
                lifted ? liftedAt == null ? Instant.ofEpochMilli(time) : liftedAt.toInstant() : null,
                lifted ? uuid(row.getString("removed_by_uuid")) : null
        );

        String scope = row.getString("server_scope");
        if (punishment.isActive() && scope != null && !scope.equals("*")) {
            LOGGER.warn("Skipped #{} of LiteBans' {}: it only applies to {}, here it would apply to the whole network", id, table, scope);
            return null;
        }
        return punishment;
    }

    private static boolean isLifted(ResultSet row, long until) throws SQLException {
        if (row.getBoolean("active")) return false;

        String remover = row.getString("removed_by_name");
        boolean ranOut = until > 0 && until <= System.currentTimeMillis();
        return !ranOut || remover != null && !remover.isEmpty() && !remover.equals("#expired");
    }

    private String reason(PunishmentType type, @Nullable String reason) {
        if (reason == null) return "No reason";

        return configs.get(TemplatesConfig.class).find(type, reason).orElseGet(() -> {
            if (reason.length() <= 255) return reason;
            return reason.substring(0, Character.isHighSurrogate(reason.charAt(254)) ? 254 : 255);
        });
    }

    private static @Nullable UUID uuid(@Nullable String value) {
        try {
            return value == null ? null : UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    public record Result(int punishments, int players, int skipped) {
    }

    @RequiredArgsConstructor
    private enum Table {
        BANS(PunishmentType.BAN),
        MUTES(PunishmentType.MUTE),
        KICKS(PunishmentType.KICK),
        WARNINGS(new PunishmentType("WARN"));

        private final PunishmentType type;

        @Override
        public String toString() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
