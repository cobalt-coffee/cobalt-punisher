package coffee.cobalt.punisher.bukkit;

import io.papermc.paper.plugin.loader.PluginClasspathBuilder;
import io.papermc.paper.plugin.loader.PluginLoader;
import io.papermc.paper.plugin.loader.library.impl.MavenLibraryResolver;
import org.eclipse.aether.artifact.DefaultArtifact;
import org.eclipse.aether.graph.Dependency;
import org.eclipse.aether.repository.RemoteRepository;
import org.jspecify.annotations.NonNull;

@SuppressWarnings("UnstableApiUsage")
public final class CobaltPunisherLoader implements PluginLoader {

    private static final String[] LIBRARIES = {
            "xyz.xenondevs.invui:invui:2.3.0",

            // Cloud v2 command framework
            "org.incendo:cloud-core:2.1.0",
            "org.incendo:cloud-paper:2.0.0",
            "org.incendo:cloud-minecraft-extras:2.0.0",
            "org.incendo:cloud-annotations:2.1.0",

            // Persistence
            "org.jooq:jooq:3.21.6",
            "org.flywaydb:flyway-core:13.1.0",
            "org.flywaydb:flyway-database-postgresql:13.1.0",
            "org.flywaydb:flyway-mysql:13.1.0",
            "com.zaxxer:HikariCP:7.1.0",

            // JDBC drivers
            "org.postgresql:postgresql:42.7.13",
            "org.mariadb.jdbc:mariadb-java-client:3.5.10",
            "org.xerial:sqlite-jdbc:3.53.2.1",
            "com.h2database:h2:2.4.240",

            // Config & dependency injection
            "de.exlll:configlib-paper:4.8.1",
            "com.google.inject:guice:7.0.0",
    };

    @Override
    public void classloader(final @NonNull PluginClasspathBuilder classpathBuilder) {
        final MavenLibraryResolver resolver = new MavenLibraryResolver();

        for (String library : LIBRARIES) {
            resolver.addDependency(new Dependency(new DefaultArtifact(library), null));
        }

        resolver.addRepository(new RemoteRepository.Builder("central", "default", MavenLibraryResolver.MAVEN_CENTRAL_DEFAULT_MIRROR).build());
        resolver.addRepository(new RemoteRepository.Builder("xenondevs", "default", "https://repo.xenondevs.xyz/releases").build());

        classpathBuilder.addLibrary(resolver);
    }
}
