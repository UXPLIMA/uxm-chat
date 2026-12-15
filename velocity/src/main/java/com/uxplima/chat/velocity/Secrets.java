package com.uxplima.chat.velocity;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

import com.uxplima.uxmlib.network.Signer;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

final class Secrets {

    private static final Pattern ALLOWED = Pattern.compile("^[a-z0-9_-]{1,32}$");

    private Secrets() {}

    static String idOf(String serverName) {
        return serverName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "");
    }

    static boolean isValid(String id) {
        return ALLOWED.matcher(id).matches();
    }

    static Result load(Path folder, Collection<String> servers) throws IOException {
        Path file = folder.resolve("secrets.conf");
        HoconConfigurationLoader loader = HoconConfigurationLoader.builder()
                .path(file)
                .headerMode(org.spongepowered.configurate.loader.HeaderMode.PRESET)
                .defaultOptions(options ->
                        options.header("Each server's secret for its network.secret in plugins/uxmChat/config.conf.\n"
                                + "Never put this file in git. Delete a line and restart to make a new secret."))
                .build();
        CommentedConfigurationNode root = Files.exists(file) ? loader.load() : loader.createNode();
        CommentedConfigurationNode section = root.node("servers");
        Map<String, String> secrets = new TreeMap<>();
        section.childrenMap().forEach((key, value) -> {
            String id = String.valueOf(key);
            String secret = value.getString("");
            if (isValid(id) && !secret.isBlank()) {
                secrets.put(id, secret);
            }
        });
        List<String> skipped =
                servers.stream().filter(name -> !isValid(idOf(name))).toList();
        boolean grew = false;
        for (String name : servers) {
            String id = idOf(name);
            if (isValid(id) && !secrets.containsKey(id)) {
                String secret = Signer.newSecret();
                secrets.put(id, secret);
                section.node(id).set(secret);
                grew = true;
            }
        }
        if (grew) {
            Files.createDirectories(folder);
            loader.save(root);
            ownerOnly(file);
        }
        return new Result(Map.copyOf(secrets), skipped, grew);
    }

    record Result(Map<String, String> secrets, List<String> skipped, boolean grew) {

        Result {
            secrets = Map.copyOf(secrets);
            skipped = List.copyOf(skipped);
        }
    }

    private static void ownerOnly(Path file) {
        try {
            Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------"));
        } catch (UnsupportedOperationException | IOException notPosix) {
            // ignored
        }
    }
}
