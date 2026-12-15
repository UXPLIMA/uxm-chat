package com.uxplima.chat.adapter.outbound;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import net.kyori.adventure.bossbar.BossBar;

import com.uxplima.chat.adapter.outbound.network.Buses;
import com.uxplima.chat.application.announce.Announcer;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.text.language.LanguageSettings;
import org.jspecify.annotations.Nullable;

public final class PluginSettings {

    private static final String[] OPERATOR_LISTS = {"macros", "world-groups", "bubbles.groups"};

    public static boolean bringUpToDate(Path file, ClassLoader resources) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(resources, "resources");
        if (!Files.isRegularFile(file)) {
            return false;
        }
        return HoconConfig.load(file).mergeDefaults("config.conf", resources, OPERATOR_LISTS);
    }

    public record Snapshot(
            LanguageSettings language,
            StorageSettings storage,
            String serverName,
            Buses.Settings network,
            boolean proxyOnline,
            String chatModel,
            String defaultChannel,
            int maxLength,
            boolean nobodyHeard,
            boolean grammar,
            int stretchLimit,
            int tokensPerLine,
            Mentions mentions,
            Duration newcomerPlaytime,
            Duration newcomerSlowmode,
            int rulesVersion,
            Map<String, List<String>> worldGroups,
            int retentionDays,
            Set<String> modulesOff,
            java.time.ZoneId zone,
            Social social,
            Ai ai,
            Staff staff,
            Bubbles bubbles,
            Newcomer newcomer,
            Announcer.Display announcements) {

        public Snapshot {
            Objects.requireNonNull(language, "language");
            Objects.requireNonNull(storage, "storage");
            Objects.requireNonNull(serverName, "serverName");
            Objects.requireNonNull(network, "network");
            Objects.requireNonNull(chatModel, "chatModel");
            Objects.requireNonNull(defaultChannel, "defaultChannel");
            Objects.requireNonNull(mentions, "mentions");
            worldGroups = Map.copyOf(worldGroups);
            modulesOff = Set.copyOf(modulesOff);
            Objects.requireNonNull(zone, "zone");
            Objects.requireNonNull(social, "social");
            Objects.requireNonNull(ai, "ai");
            Objects.requireNonNull(staff, "staff");
            Objects.requireNonNull(bubbles, "bubbles");
            Objects.requireNonNull(newcomer, "newcomer");
            Objects.requireNonNull(announcements, "announcements");
        }

        public Locale defaultLocale() {
            return language.defaultLocale();
        }

        public boolean on(String module) {
            return !modulesOff.contains(module);
        }

        public boolean signed() {
            return chatModel.equals("signed");
        }
    }

    public record Mentions(String style, boolean bareNames, int maxPerLine, Duration cooldown, String sound) {}

    public record Social(
            int pmMaxLength,
            Duration pmCooldown,
            int pmQueueCap,
            int friendCap,
            Duration friendRequestLifetime,
            int mailInboxCap,
            int mailPageSize,
            Duration mailRetention,
            int quickReplyCap,
            int nickMin,
            int nickMax,
            java.util.regex.Pattern nickPattern,
            List<String> nickBlocked) {

        public Social {
            Objects.requireNonNull(nickPattern, "nickPattern");
            nickBlocked = List.copyOf(nickBlocked);
        }
    }

    public record Ai(String apiKey, String model, String rules, int perMinute, int points, int minLength) {

        public boolean on() {
            return !apiKey.isBlank() && !model.isBlank();
        }
    }

    public record Staff(
            Duration helpopCooldown,
            List<String> rules,
            Map<String, String> macros,
            Set<String> secretCommands,
            boolean filterSurfaces) {

        public Staff {
            rules = List.copyOf(rules);
            macros = Map.copyOf(macros);
            secretCommands = Set.copyOf(secretCommands);
        }
    }

    public record Bubbles(
            Duration time,
            double distance,
            int maxLength,
            String format,
            Map<String, String> groups,
            double height,
            int background,
            boolean shadow) {

        public Bubbles {
            Objects.requireNonNull(time, "time");
            Objects.requireNonNull(format, "format");
            groups = Map.copyOf(groups);
        }
    }

    public record Newcomer(String badge, int mentions) {

        public Newcomer {
            Objects.requireNonNull(badge, "badge");
        }
    }

    private final Path file;

    private volatile Snapshot current;

    public PluginSettings(Path file) {
        this.file = Objects.requireNonNull(file, "file");
        this.current = read();
    }

    public Snapshot current() {
        return current;
    }

    private final List<Runnable> afterReload = new ArrayList<>();

    public void afterReload(Runnable action) {
        afterReload.add(Objects.requireNonNull(action, "action"));
    }

    public void reload() {
        this.current = read();
        for (Runnable action : afterReload) {
            action.run();
        }
    }

    private Snapshot read() {
        HoconConfig config = HoconConfig.load(file);
        String server = config.getString("server-name", "server")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9_-]", "");
        return new Snapshot(
                language(config),
                StorageSettings.read(config, "storage", "chat.db", "uxmchat_"),
                server.isEmpty() ? "server" : server,
                new Buses.Settings(
                        config.getString("network.mode", "none").toLowerCase(Locale.ROOT),
                        server.isEmpty() ? "server" : server,
                        config.getString("network.host", "127.0.0.1"),
                        config.getInt("network.port", 25590),
                        config.getString("network.secret", ""),
                        config.getString("network.redis-uri", "redis://127.0.0.1:6379")),
                config.getBoolean("network.proxy-online-mode", false),
                config.getString("chat.model", "system").toLowerCase(Locale.ROOT),
                config.getString("chat.default-channel", "global"),
                config.getInt("chat.max-length", 256),
                config.getBoolean("chat.nobody-heard", true),
                config.getBoolean("chat.grammar", false),
                config.getInt("chat.stretch-limit", 3),
                config.getInt("chat.tokens-per-line", 8),
                new Mentions(
                        config.getString("mentions.style", "<accent><name></accent>"),
                        config.getBoolean("mentions.bare-names", false),
                        config.getInt("mentions.max-per-line", 5),
                        Duration.ofSeconds(config.getInt("mentions.cooldown-seconds", 10)),
                        config.getString("mentions.sound", "minecraft:entity.experience_orb.pickup")),
                Duration.ofMinutes(config.getInt("newcomer.playtime-minutes", 0)),
                Duration.ofSeconds(config.getInt("newcomer.slowmode-seconds", 10)),
                config.getInt("rules.version", 0),
                worldGroups(config),
                config.getInt("chat-log.retention-days", 30),
                modulesOff(config),
                zone(config.getString("time-zone", "")),
                social(config),
                new Ai(
                        config.getString("ai.api-key", "").strip(),
                        config.getString("ai.model", "").strip(),
                        config.getString("ai.rules", "No insults, no hate, no threats, no sexual content."),
                        Math.max(1, config.getInt("ai.per-minute", 30)),
                        config.getInt("ai.points", 5),
                        config.getInt("ai.min-length", 4)),
                staff(config),
                bubbles(config),
                new Newcomer(
                        config.getString("newcomer.badge", "@format.newcomer"), config.getInt("newcomer.mentions", 1)),
                announcements(config));
    }

    private static Announcer.Display announcements(HoconConfig config) {
        Announcer.Display shipped = Announcer.Display.SHIPPED;
        return new Announcer.Display(
                millis(config, "announcements.title.fade-in-ms", shipped.fadeIn()),
                millis(config, "announcements.title.stay-ms", shipped.stay()),
                millis(config, "announcements.title.fade-out-ms", shipped.fadeOut()),
                named(BossBar.Color.class, config.getString("announcements.boss-bar.colour", ""), shipped.barColour()),
                named(
                        BossBar.Overlay.class,
                        config.getString("announcements.boss-bar.overlay", ""),
                        shipped.barOverlay()),
                Duration.ofSeconds(Math.max(1, config.getInt("announcements.boss-bar.seconds", (int)
                        shipped.barTime().toSeconds()))));
    }

    private static Duration millis(HoconConfig config, String path, Duration shipped) {
        return Duration.ofMillis(Math.max(0, config.getLong(path, shipped.toMillis())));
    }

    private static <E extends Enum<E>> E named(Class<E> type, String written, E shipped) {
        String name = written.strip().toUpperCase(Locale.ROOT).replace('-', '_');
        for (E constant : type.getEnumConstants()) {
            if (constant.name().equals(name)) {
                return constant;
            }
        }
        return shipped;
    }

    private static Bubbles bubbles(HoconConfig config) {
        Map<String, String> groups = new LinkedHashMap<>();
        config.nodeAt("bubbles", "groups")
                .childrenMap()
                .forEach((group, node) ->
                        groups.put(String.valueOf(group).toLowerCase(Locale.ROOT), node.getString("")));
        return new Bubbles(
                Duration.ofSeconds(Math.max(1, config.getInt("bubbles.seconds", 5))),
                Math.max(1, config.getInt("bubbles.distance", 16)),
                Math.max(8, config.getInt("bubbles.max-length", 64)),
                config.getString("bubbles.format", "<white><message>"),
                groups,
                config.getDouble("bubbles.height", 0.8),
                argb(config.getString("bubbles.background", "#40000000")),
                config.getBoolean("bubbles.shadow", false));
    }

    static int argb(String hex) {
        String digits = hex.startsWith("#") ? hex.substring(1) : hex;
        try {
            long value = Long.parseLong(digits, 16);
            if (digits.length() == 6) {
                return (int) (0xFF000000L | value);
            }
            if (digits.length() == 8) {
                return (int) value;
            }
        } catch (NumberFormatException unreadable) {
            // ignored
        }
        return 0x40000000;
    }

    private static Staff staff(HoconConfig config) {
        Map<String, String> macros = new LinkedHashMap<>();
        config.nodeAt("macros")
                .childrenMap()
                .forEach((name, node) -> macros.put(String.valueOf(name).toLowerCase(Locale.ROOT), node.getString("")));
        Set<String> secret = new java.util.HashSet<>();
        config.getList("spy.secret-commands", String.class)
                .forEach(command -> secret.add(command.toLowerCase(Locale.ROOT)));
        if (secret.isEmpty()) {
            secret.addAll(List.of("login", "l", "register", "reg", "changepassword", "changepass", "unregister"));
        }
        return new Staff(
                Duration.ofSeconds(Math.max(0, config.getInt("helpop.cooldown-seconds", 60))),
                config.getList("rules.lines", String.class),
                macros,
                secret,
                config.getBoolean("filter-surfaces", false));
    }

    private static Social social(HoconConfig config) {
        java.util.regex.Pattern pattern;
        try {
            pattern = java.util.regex.Pattern.compile(config.getString("nick.allowed", "[A-Za-z0-9_]+"));
        } catch (java.util.regex.PatternSyntaxException broken) {
            pattern = java.util.regex.Pattern.compile("[A-Za-z0-9_]+");
        }
        return new Social(
                config.getInt("private-messages.max-length", 256),
                Duration.ofMillis(config.getInt("private-messages.cooldown-millis", 1000)),
                config.getInt("private-messages.offline-queue", 20),
                config.getInt("friends.cap", 100),
                Duration.ofDays(config.getInt("friends.request-days", 7)),
                config.getInt("mail.inbox-cap", 50),
                Math.max(1, config.getInt("mail.page-size", 8)),
                Duration.ofDays(Math.max(1, config.getInt("mail.retention-days", 60))),
                config.getInt("quick-replies.cap", 9),
                Math.max(1, config.getInt("nick.min-length", 3)),
                config.getInt("nick.max-length", 16),
                pattern,
                config.getList("nick.blocked", String.class).stream()
                        .map(word -> word.toLowerCase(Locale.ROOT))
                        .toList());
    }

    private static Map<String, List<String>> worldGroups(HoconConfig config) {
        Map<String, List<String>> groups = new LinkedHashMap<>();
        config.nodeAt("world-groups").childrenMap().forEach((name, node) -> {
            try {
                List<String> worlds = node.getList(String.class, List.of());
                groups.put(String.valueOf(name), worlds == null ? List.of() : worlds);
            } catch (org.spongepowered.configurate.serialize.SerializationException unreadable) {
                groups.put(String.valueOf(name), List.of());
            }
        });
        return groups;
    }

    private static java.time.ZoneId zone(String written) {
        if (written.isBlank()) {
            return java.time.ZoneId.systemDefault();
        }
        try {
            return java.time.ZoneId.of(written.strip());
        } catch (java.time.DateTimeException unknown) {
            return java.time.ZoneId.systemDefault();
        }
    }

    private static Set<String> modulesOff(HoconConfig config) {
        Set<String> off = new java.util.HashSet<>();
        config.nodeAt("modules").childrenMap().forEach((name, node) -> {
            if (!node.getBoolean(true)) {
                off.add(String.valueOf(name));
            }
        });
        return off;
    }

    private static LanguageSettings language(HoconConfig config) {
        return new LanguageSettings(
                localeOf(config.getString("language.default", "en"), Locale.ENGLISH),
                config.getBoolean("language.follow-client", true),
                forcedLocale(config.getString("language.force", "")));
    }

    private static @Nullable Locale forcedLocale(String tag) {
        return tag.isBlank() ? null : localeOf(tag, Locale.ENGLISH);
    }

    private static Locale localeOf(String tag, Locale fallback) {
        Locale locale = Locale.forLanguageTag(tag.trim().replace('_', '-'));
        return locale.getLanguage().isEmpty() ? fallback : locale;
    }
}
