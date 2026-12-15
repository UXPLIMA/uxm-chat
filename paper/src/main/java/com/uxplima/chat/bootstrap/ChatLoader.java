package com.uxplima.chat.bootstrap;

import io.papermc.paper.plugin.loader.PluginClasspathBuilder;
import io.papermc.paper.plugin.loader.PluginLoader;
import io.papermc.paper.plugin.loader.library.impl.MavenLibraryResolver;

import com.uxplima.uxmlib.storage.sql.StorageDrivers;
import org.eclipse.aether.artifact.DefaultArtifact;
import org.eclipse.aether.graph.Dependency;
import org.eclipse.aether.repository.RemoteRepository;

public final class ChatLoader implements PluginLoader {

    private static final String LETTUCE = "io.lettuce:lettuce-core:7.6.0.RELEASE";

    @Override
    public void classloader(PluginClasspathBuilder classpath) {
        MavenLibraryResolver resolver = new MavenLibraryResolver();
        resolver.addRepository(
                new RemoteRepository.Builder("central", "default", MavenLibraryResolver.MAVEN_CENTRAL_DEFAULT_MIRROR)
                        .build());
        for (String driver : StorageDrivers.coordinates()) {
            resolver.addDependency(new Dependency(new DefaultArtifact(driver), null));
        }
        resolver.addDependency(new Dependency(new DefaultArtifact(LETTUCE), null));
        classpath.addLibrary(resolver);
    }
}
