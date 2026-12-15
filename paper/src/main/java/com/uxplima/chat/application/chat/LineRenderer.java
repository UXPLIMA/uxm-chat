package com.uxplima.chat.application.chat;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.Meta;
import com.uxplima.chat.application.port.ServerPlaceholders;
import com.uxplima.chat.application.text.Body;
import com.uxplima.chat.application.text.Escapes;
import com.uxplima.chat.application.text.OperatorText;
import com.uxplima.chat.application.text.Words;
import com.uxplima.chat.domain.channel.Channel;
import com.uxplima.chat.domain.format.Format;
import com.uxplima.chat.domain.format.FormatPart;
import com.uxplima.uxmlib.text.ClientCapabilities;
import com.uxplima.uxmlib.text.ClientProfile;
import com.uxplima.uxmlib.text.RenderDowngrade;

public final class LineRenderer {

    public static final ClientCapabilities JAVA = ClientCapabilities.of(ClientProfile.javaModern());
    public static final ClientCapabilities BEDROCK = ClientCapabilities.of(
            new ClientProfile(true, ClientProfile.javaModern().protocolVersion()));

    private static final String SCOPE = "uxmchat-scope";

    private static final TagResolver SCOPED = TagResolver.resolver(SCOPE, Tag.styling(style -> {}));

    private static final Pattern NAMES = Pattern.compile(
            "<(sender|display|prefix|suffix|group|channel|channel_id|world|server|tag|newcomer|message|meta:[a-z0-9_.-]+)>");

    private final Meta meta;
    private final ServerPlaceholders placeholders;
    private final UnaryOperator<String> style;
    private final Words words;

    public LineRenderer(Meta meta, ServerPlaceholders placeholders, UnaryOperator<String> style, Words words) {
        this.meta = Objects.requireNonNull(meta, "meta");
        this.placeholders = Objects.requireNonNull(placeholders, "placeholders");
        this.style = Objects.requireNonNull(style, "style");
        this.words = Objects.requireNonNull(words, "words");
    }

    public record Context(Channel channel, String group, String tag, String server, String newcomer) {}

    public String source(Format format, Chatter speaker, Body body, Context context, Locale locale) {
        Map<String, String> values = Map.ofEntries(
                Map.entry("sender", Escapes.escape(speaker.name())),
                Map.entry("display", speaker.displayName()),
                Map.entry("prefix", scoped(OperatorText.source(meta.prefix(speaker)))),
                Map.entry("suffix", scoped(OperatorText.source(meta.suffix(speaker)))),
                Map.entry("group", Escapes.escape(context.group())),
                Map.entry(
                        "channel",
                        scoped(style.apply(words.in(locale, context.channel().displayName())))),
                Map.entry("channel_id", context.channel().id().value()),
                Map.entry("world", Escapes.escape(speaker.world())),
                Map.entry("server", Escapes.escape(context.server())),
                Map.entry("tag", scoped(style.apply(context.tag()))),
                Map.entry("newcomer", scoped(style.apply(words.in(locale, context.newcomer())))));
        StringBuilder line = new StringBuilder();
        for (FormatPart part : format.parts()) {
            String drawn = fill(
                    placeholders.apply(speaker, style.apply(words.in(locale, part.template()))), values, body, speaker);
            if (!part.click().isEmpty()) {
                drawn = click(part.click(), values, speaker) + drawn + "</click>";
            }
            if (!part.hover().isEmpty()) {
                String hover = fill(
                        placeholders.apply(speaker, style.apply(words.in(locale, part.hover()))),
                        values,
                        body,
                        speaker);
                drawn = "<hover:show_text:'" + Escapes.quoted(hover) + "'>" + drawn + "</hover>";
            }
            line.append(scoped(drawn));
        }
        return line.toString();
    }

    public static Component draw(String source, List<TagResolver> resolvers, ClientCapabilities client) {
        return MiniMessage.miniMessage()
                .deserialize(
                        RenderDowngrade.apply(source, client),
                        TagResolver.resolver(TagResolver.resolver(resolvers), SCOPED));
    }

    static String scoped(String source) {
        return "<" + SCOPE + ">" + source + "</" + SCOPE + ">";
    }

    private String fill(String template, Map<String, String> values, Body body, Chatter speaker) {
        Matcher matcher = NAMES.matcher(template);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String name = matcher.group(1);
            String value;
            if (name.equals("message")) {
                value = body.source();
            } else if (name.startsWith("meta:")) {
                value = scoped(OperatorText.source(
                        meta.value(speaker, name.substring(5)).orElse("")));
            } else {
                value = values.getOrDefault(name, "");
            }
            matcher.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private String click(String click, Map<String, String> values, Chatter speaker) {
        int colon = click.indexOf(':');
        String action =
                switch (click.substring(0, colon)) {
                    case "run" -> "run_command";
                    case "url" -> "open_url";
                    case "copy" -> "copy_to_clipboard";
                    default -> "suggest_command";
                };
        String value = click.substring(colon + 1)
                .replace("<sender>", speaker.name())
                .replace("<channel_id>", values.getOrDefault("channel_id", ""));
        return "<click:" + action + ":'" + Escapes.quoted(placeholders.apply(speaker, value)) + "'>";
    }
}
