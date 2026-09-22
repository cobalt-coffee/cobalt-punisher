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
            "xyz.xenondevs.invui:invui:2.3.2",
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
