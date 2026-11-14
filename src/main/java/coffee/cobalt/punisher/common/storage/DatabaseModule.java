package coffee.cobalt.punisher.common.storage;

import coffee.cobalt.punisher.common.config.impl.DatabaseConfig;
import coffee.cobalt.punisher.common.config.impl.DatabaseConfig.SqlDialect;
import com.google.inject.AbstractModule;
import com.google.inject.Injector;
import com.google.inject.Key;
import com.google.inject.Provides;
import com.google.inject.Singleton;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.jooq.conf.Settings;
import org.jooq.impl.DSL;

import javax.sql.DataSource;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DatabaseModule extends AbstractModule {

    @Provides
    @Singleton
    public DataSource dataSource(DatabaseConfig config) {
        SqlDialect dialect = config.getDialect();

        HikariConfig hikari = new HikariConfig();
        hikari.setPoolName("cobalt-punisher-db");
        hikari.setJdbcUrl(dialect.jdbcUrl(config));
        hikari.setDriverClassName(dialect.getDriverClassName());
        hikari.setMaximumPoolSize(config.getPoolSize());
        hikari.setUsername(config.getUsername());
        hikari.setPassword(config.getPassword());

        HikariDataSource dataSource = new HikariDataSource(hikari);

        try {
            Flyway.configure(getClass().getClassLoader())
                    .dataSource(dataSource)
                    .locations(dialect.migrationLocations())
                    .table("cobalt_punisher_schema_history")
                    .baselineOnMigrate(true)
                    .baselineVersion("0")
                    .load()
                    .migrate();
        } catch (RuntimeException exception) {
            dataSource.close();
            throw exception;
        }

        return dataSource;
    }

    @Provides
    @Singleton
    public DSLContext dslContext(DataSource dataSource, DatabaseConfig config) {
        System.setProperty("org.jooq.no-logo", "true");
        System.setProperty("org.jooq.no-tips", "true");
        return DSL.using(dataSource, config.getDialect().getJooq(), new Settings().withRenderSchema(false));
    }

    @Provides
    @Singleton
    @DatabaseExecutor
    public ExecutorService databaseExecutor(DatabaseConfig config) {
        return Executors.newFixedThreadPool(
                config.getPoolSize(),
                Thread.ofPlatform().name("cobalt-punisher-db-", 0).daemon(true).factory());
    }

    public static void close(Injector injector) {
        injector.getInstance(Key.get(ExecutorService.class, DatabaseExecutor.class)).close();

        if (injector.getInstance(DataSource.class) instanceof HikariDataSource hikari) {
            hikari.close();
        }
    }
}
