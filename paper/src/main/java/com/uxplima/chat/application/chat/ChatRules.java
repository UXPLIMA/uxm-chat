package com.uxplima.chat.application.chat;

import java.time.Duration;
import java.util.Objects;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.domain.channel.ChannelCatalog;
import com.uxplima.chat.domain.channel.WorldGroups;
import com.uxplima.chat.domain.filter.FilterEngine;
import com.uxplima.chat.domain.format.FormatBook;

public record ChatRules(
        ChannelCatalog channels,
        FormatBook formats,
        WorldGroups worlds,
        FilterEngine filters,
        Emojis emojis,
        Mentions mentions,
        int maxLength,
        Duration newcomerPlaytime,
        Duration newcomerSlowmode,
        int rulesVersion,
        boolean nobodyHeard,
        boolean grammar,
        int stretchLimit,
        String newcomerBadge,
        int newcomerMentions) {

    public ChatRules {
        Objects.requireNonNull(channels, "channels");
        Objects.requireNonNull(formats, "formats");
        Objects.requireNonNull(worlds, "worlds");
        Objects.requireNonNull(filters, "filters");
        Objects.requireNonNull(emojis, "emojis");
        Objects.requireNonNull(mentions, "mentions");
        Objects.requireNonNull(newcomerPlaytime, "newcomerPlaytime");
        Objects.requireNonNull(newcomerSlowmode, "newcomerSlowmode");
    }

    public boolean newcomer(Chatter speaker) {
        return !newcomerPlaytime.isZero() && speaker.playtime().compareTo(newcomerPlaytime) < 0;
    }

    public ChatRules withChannels(ChannelCatalog channels) {
        return new ChatRules(
                channels,
                formats,
                worlds,
                filters,
                emojis,
                mentions,
                maxLength,
                newcomerPlaytime,
                newcomerSlowmode,
                rulesVersion,
                nobodyHeard,
                grammar,
                stretchLimit,
                newcomerBadge,
                newcomerMentions);
    }
}
