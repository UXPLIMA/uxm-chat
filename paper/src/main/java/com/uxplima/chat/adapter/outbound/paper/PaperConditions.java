package com.uxplima.chat.adapter.outbound.paper;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.Conditions;
import com.uxplima.uxmlib.condition.ConditionLines;
import com.uxplima.uxmlib.condition.ConditionList;
import com.uxplima.uxmlib.condition.ConditionRequest;
import com.uxplima.uxmlib.content.Operands;
import org.slf4j.Logger;

public final class PaperConditions implements Conditions {

    private final Server server;
    private final Effects effects;
    private final Logger logger;

    public PaperConditions(Server server, Effects effects, Logger logger) {
        this.server = Objects.requireNonNull(server, "server");
        this.effects = Objects.requireNonNull(effects, "effects");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public boolean meet(Chatter player, List<String> lines, Map<String, String> values) {
        if (lines.isEmpty()) {
            return true;
        }
        Player online = server.getPlayer(player.id());
        if (online == null) {
            return false;
        }
        ConditionList.Builder builder = ConditionList.builder();
        try {
            lines.forEach(line -> builder.requireSilent(ConditionLines.read(fill(line, values))));
        } catch (IllegalArgumentException broken) {
            logger.warn("A condition line cannot be read, so it fails: {}", broken.getMessage());
            return false;
        }
        ConditionList conditions = builder.build();
        ConditionRequest request =
                ConditionRequest.builder(Operands.standard()).player(online).build();
        Boolean passed = player.onOwnThread(() -> conditions.test(request));
        return passed != null && passed;
    }

    @Override
    public void act(Chatter player, List<String> lines, Map<String, String> values) {
        effects.run(player.id(), player.name(), lines, values);
    }

    private static String fill(String line, Map<String, String> values) {
        String out = line;
        for (Map.Entry<String, String> value : values.entrySet()) {
            out = out.replace("{" + value.getKey() + "}", value.getValue());
        }
        return out;
    }
}
