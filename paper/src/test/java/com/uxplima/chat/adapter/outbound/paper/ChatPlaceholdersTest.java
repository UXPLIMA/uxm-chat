package com.uxplima.chat.adapter.outbound.paper;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;

import com.uxplima.chat.api.UxmChat;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.LocaleSource;
import com.uxplima.uxmlib.text.message.MessageCatalog;
import com.uxplima.uxmlib.text.message.Messages;
import org.junit.jupiter.api.Test;

class ChatPlaceholdersTest {

    private static final UUID ALEX = UUID.fromString("00000000-0000-0000-0000-00000000000a");

    @SuppressWarnings("unchecked")
    private static <T> T fake(Class<T> type, java.util.function.Function<String, Object> answers) {
        return (T) Proxy.newProxyInstance(
                type.getClassLoader(), new Class<?>[] {type}, (proxy, method, args) -> answers.apply(method.getName()));
    }

    private static final UxmChat API = fake(UxmChat.class, name -> switch (name) {
        case "channelOf" -> Optional.of("global");
        case "tagOf", "colourOf", "serverOf" -> Optional.empty();
        case "isMuted" -> true;
        case "networkPlayers" ->
            List.of(
                    new UxmChat.NetworkPlayer(ALEX, "Alex", "lobby"),
                    new UxmChat.NetworkPlayer(UUID.randomUUID(), "Sam", "survival"));
        default -> throw new UnsupportedOperationException(name);
    });

    private static final OfflinePlayer PLAYER = fake(OfflinePlayer.class, name -> switch (name) {
        case "getUniqueId" -> ALEX;
        case "getName" -> "Alex";
        default -> throw new UnsupportedOperationException(name);
    });

    private static final Player TURKISH_READER = fake(Player.class, name -> switch (name) {
        case "getUniqueId" -> UUID.randomUUID();
        default -> throw new UnsupportedOperationException(name);
    });

    private static final Player ENGLISH_READER = fake(Player.class, name -> switch (name) {
        case "getUniqueId" -> UUID.randomUUID();
        default -> throw new UnsupportedOperationException(name);
    });

    private static final Player ALEX_HERE = fake(Player.class, name -> switch (name) {
        case "getUniqueId" -> ALEX;
        case "getName" -> "Alex";
        default -> throw new UnsupportedOperationException(name);
    });

    private static final Messages MESSAGES = new Messages(
            new MessageCatalog(
                    Map.of(
                            Locale.ENGLISH,
                            Map.of("custom.tag.vip", "<gold>[VIP]"),
                            Locale.forLanguageTag("tr"),
                            Map.of("custom.tag.vip", "<gold>[ÖZEL]")),
                    Locale.ENGLISH),
            new LocaleSource() {
                @Override
                public Locale defaultLocale() {
                    return Locale.ENGLISH;
                }

                @Override
                public Locale localeOf(Audience viewer) {
                    return viewer == TURKISH_READER ? Locale.forLanguageTag("tr") : Locale.ENGLISH;
                }
            });

    private final ChatPlaceholders placeholders = new ChatPlaceholders(
            new ChatPlaceholders.Sources(
                    API,
                    id -> Optional.of("<#FF6B8B>Global"),
                    id -> Optional.of("<#FFD700>[VIP]"),
                    id -> Optional.empty(),
                    id -> false,
                    ALEX::equals),
            MESSAGES);

    private final ChatPlaceholders keyed = new ChatPlaceholders(
            new ChatPlaceholders.Sources(
                    API,
                    id -> Optional.of("<#FF6B8B>Global"),
                    id -> Optional.of("@custom.tag.vip"),
                    id -> Optional.empty(),
                    id -> false,
                    ALEX::equals),
            MESSAGES);

    @Test
    void aTagWrittenAsALanguageKeyReadsInTheLanguageOfThePlayerTheLineIsDrawnFor() {
        assertThat(keyed.onRequest(TURKISH_READER, ALEX_HERE, "tag_plain")).isEqualTo("[ÖZEL]");
        assertThat(keyed.onRequest(ENGLISH_READER, ALEX_HERE, "tag_plain")).isEqualTo("[VIP]");
        assertThat(Text.mini(String.valueOf(keyed.onRequest(TURKISH_READER, ALEX_HERE, "tag_mini"))))
                .isEqualTo(Text.mini("<gold>[ÖZEL]"));
        assertThat(keyed.onRequest(PLAYER, "tag_plain"))
                .as("without a reader the server's default language answers")
                .isEqualTo("[VIP]");
    }

    @Test
    void colouredValuesComeWithTheHexCodesTabAndScoreboardPluginsRead() {
        assertThat(placeholders.onRequest(PLAYER, "tag")).isEqualTo("§x§f§f§d§7§0§0[VIP]");
        assertThat(placeholders.onRequest(PLAYER, "channel_name")).isEqualTo("§x§f§f§6§b§8§bGlobal");
    }

    @Test
    void plainValuesAnswerFromThePluginAndAMissingOneIsEmpty() {
        assertThat(placeholders.onRequest(PLAYER, "channel")).isEqualTo("global");
        assertThat(placeholders.onRequest(PLAYER, "muted")).isEqualTo("true");
        assertThat(placeholders.onRequest(PLAYER, "messages")).isEqualTo("false");
        assertThat(placeholders.onRequest(PLAYER, "tag_id")).isEmpty();
        assertThat(placeholders.onRequest(PLAYER, "nick"))
                .as("no nick reads the name")
                .isEqualTo("Alex");
        assertThat(placeholders.onRequest(null, "online")).isEqualTo("2");
    }

    @Test
    void aPlayerWhoIsNotOnlineHereReadsAsEmpty() {
        OfflinePlayer away = fake(OfflinePlayer.class, name -> switch (name) {
            case "getUniqueId" -> UUID.randomUUID();
            case "getName" -> "Kim";
            default -> throw new UnsupportedOperationException(name);
        });

        assertThat(placeholders.onRequest(away, "messages")).isEmpty();
        assertThat(placeholders.onRequest(away, "muted")).isEmpty();
        assertThat(placeholders.onRequest(away, "chanel")).isNull();
    }

    @Test
    void anUnknownPlaceholderIsLeftAsWritten() {
        assertThat(placeholders.onRequest(PLAYER, "chanel")).isNull();
    }
}
