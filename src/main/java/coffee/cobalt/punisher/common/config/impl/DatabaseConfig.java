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
package coffee.cobalt.punisher.common.config.impl;

import de.exlll.configlib.Comment;
import de.exlll.configlib.Configuration;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jooq.SQLDialect;

import java.util.Locale;

@Getter
@Configuration
@SuppressWarnings("FieldMayBeFinal")
public class DatabaseConfig {

    @Comment({
            "The SQL dialect to store punishments with.",
            "Supported values: POSTGRES, MYSQL",
            "Proxy and backends must point at the same database, otherwise punishments are not shared."
    })
    private SqlDialect dialect = SqlDialect.POSTGRES;

    @Comment({"", "Connection details. The default port fits POSTGRES; MYSQL usually listens on 3306."})
    private String host = "localhost";
    private int port = 5432;
    private String database = "cobalt-punisher";
    private String username = "root";
    private String password = "";

    @Comment({
            "",
            "How the connection is encrypted. Empty leaves it to the database driver: POSTGRES then encrypts when the server can,",
            "MYSQL refuses servers without TLS and most logins to a MySQL 8 server with a self-signed certificate.",
            "  disable      no encryption, for a MySQL or MariaDB server without TLS",
            "  trust        encrypted, but accepts any certificate, such as MySQL 8's own. POSTGRES calls this require",
            "  verify-full  encrypted, and the certificate has to be valid for the host above",
            "Only use disable or trust when nobody else can get in between this server and the database."
    })
    private String sslMode = "";

    @Comment({"", "Maximum connections in the pool."})
    private int poolSize = 8;

    @Comment({
            "",
            "Redis carries punishment updates between the proxy and the backends.",
            "Punishments are still stored in the SQL database above; this only spreads the news.",
            "Proxy and backends must point at the same node."
    })
    private Redis redis = new Redis();

    @Getter
    @Configuration
    @SuppressWarnings("FieldMayBeFinal")
    public static class Redis {

        @Comment({"Connection details. Leave username and password empty for an unauthenticated node."})
        private String host = "localhost";
        private int port = 6379;
        private String username = "";
        private String password = "";

        @Comment({
                "",
                "Which of the node's numbered databases to use (0-15 on a default Redis).",
                "Only worth changing when the node is shared with something else."
        })
        private int database = 0;

        @Comment({"", "Whether to connect over TLS."})
        private boolean ssl = false;

        @Comment({
                "",
                "Maximum connections in the pool.",
                "The pub/sub subscriber holds one of them for as long as it is subscribed."
        })
        private int poolSize = 8;
    }

    @Getter
    @RequiredArgsConstructor
    public enum SqlDialect {
        POSTGRES(SQLDialect.POSTGRES, "org.postgresql.Driver"),
        MYSQL(SQLDialect.MYSQL, "org.mariadb.jdbc.Driver");

        private final SQLDialect jooq;
        private final String driverClassName;

        public String jdbcUrl(final DatabaseConfig config) {
            return switch (this) {
                case POSTGRES -> "jdbc:postgresql://%s:%d/%s".formatted(config.host, config.port, config.database) + (config.sslMode.isBlank() ? "" : "?sslmode=" + config.sslMode);
                case MYSQL -> "jdbc:mariadb://%s:%d/%s".formatted(config.host, config.port, config.database) + (config.sslMode.isBlank() ? "" : "?sslMode=" + config.sslMode);
            };
        }

        public String[] migrationLocations() {
            return new String[] {
                    "classpath:db/migration/common",
                    "classpath:db/migration/" + name().toLowerCase(Locale.ROOT)
            };
        }
    }
}
