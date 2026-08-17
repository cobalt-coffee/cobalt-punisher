package coffee.cobalt.punisher.common.config.impl;

import coffee.cobalt.punisher.common.config.ConfigurationFile;
import de.exlll.configlib.Comment;
import de.exlll.configlib.Configuration;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jooq.SQLDialect;

import java.util.Locale;

@Getter
@Configuration
@ConfigurationFile("database.yml")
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

    @Comment({"", "Maximum connections in the pool."})
    private int poolSize = 8;

    @Getter
    @RequiredArgsConstructor
    public enum SqlDialect {
        POSTGRES(SQLDialect.POSTGRES, "org.postgresql.Driver"),
        MYSQL(SQLDialect.MYSQL, "org.mariadb.jdbc.Driver");

        private final SQLDialect jooq;
        private final String driverClassName;

        public String jdbcUrl(DatabaseConfig config) {
            return switch (this) {
                case POSTGRES -> "jdbc:postgresql://%s:%d/%s".formatted(config.host, config.port, config.database);
                case MYSQL -> "jdbc:mariadb://%s:%d/%s".formatted(config.host, config.port, config.database);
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
