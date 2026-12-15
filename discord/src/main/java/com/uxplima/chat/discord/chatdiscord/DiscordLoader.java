package com.uxplima.chat.discord;

import io.papermc.paper.plugin.loader.PluginClasspathBuilder;
import io.papermc.paper.plugin.loader.PluginLoader;
import io.papermc.paper.plugin.loader.library.impl.MavenLibraryResolver;

import org.eclipse.aether.artifact.DefaultArtifact;
import org.eclipse.aether.graph.Dependency;
import org.eclipse.aether.graph.Exclusion;
import org.eclipse.aether.repository.RemoteRepository;

public final class DiscordLoader implements PluginLoader {

    private static final String JDA = "net.dv8tion:JDA:5.6.1";

    @Override
    public void classloader(PluginClasspathBuilder classpath) {
        MavenLibraryResolver resolver = new MavenLibraryResolver();
        resolver.addRepository(
                new RemoteRepository.Builder("central", "default", MavenLibraryResolver.MAVEN_CENTRAL_DEFAULT_MIRROR)
                        .build());
        resolver.addDependency(new Dependency(
                new DefaultArtifact(JDA),
                null,
                false,
                java.util.List.of(new Exclusion("club.minnced", "opus-java", "*", "*"))));
        classpath.addLibrary(resolver);
    }
}
