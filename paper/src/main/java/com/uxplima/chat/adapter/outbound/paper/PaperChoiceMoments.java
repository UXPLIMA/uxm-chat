package com.uxplima.chat.adapter.outbound.paper;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.ChoiceMoments;

public final class PaperChoiceMoments implements ChoiceMoments {

    private final Effects effects;
    private final Supplier<Map<Moment, List<String>>> lists;

    public PaperChoiceMoments(Effects effects, Supplier<Map<Moment, List<String>>> lists) {
        this.effects = Objects.requireNonNull(effects, "effects");
        this.lists = Objects.requireNonNull(lists, "lists");
    }

    @Override
    public void fire(Chatter player, Moment moment, List<TagResolver> values) {
        List<String> lines = lists.get().getOrDefault(moment, List.of());
        effects.run(player.id(), player.name(), lines, Map.of(), values);
    }
}
