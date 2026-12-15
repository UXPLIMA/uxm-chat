package com.uxplima.chat.domain.announce;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

class GateTest {

    private record Viewer(Set<String> nodes, String world, String gameMode, Map<String, String> values)
            implements Gate.Viewer {

        @Override
        public boolean hasPermission(String node) {
            return nodes.contains(node);
        }

        @Override
        public String placeholders(String text) {
            String out = text;
            for (Map.Entry<String, String> value : values.entrySet()) {
                out = out.replace(value.getKey(), value.getValue());
            }
            return out;
        }
    }

    private final Viewer vip =
            new Viewer(Set.of("uxmchat.vip"), "hub", "adventure", Map.of("%balance%", "1,500", "%rank%", "Gold"));
    private final Viewer newcomer =
            new Viewer(Set.of(), "pvp", "survival", Map.of("%balance%", "20", "%rank%", "None"));

    @Test
    void aBlankLineLetsEverybodyIn() {
        assertThat(Gate.parse("  ").test(newcomer)).isTrue();
    }

    @Test
    void eachTestReadsItsOwnThing() {
        assertThat(Gate.parse("permission:uxmchat.vip").test(vip)).isTrue();
        assertThat(Gate.parse("permission:uxmchat.vip").test(newcomer)).isFalse();
        assertThat(Gate.parse("world:HUB").test(vip)).isTrue();
        assertThat(Gate.parse("gamemode:survival").test(newcomer)).isTrue();
    }

    @Test
    void aPlaceholderComparesAsANumberWhenItIsOne() {
        assertThat(Gate.parse("%balance% >= 1000").test(vip))
                .as("1,500 is a number")
                .isTrue();
        assertThat(Gate.parse("%balance% >= 1000").test(newcomer)).isFalse();
        assertThat(Gate.parse("%rank% == gold").test(vip))
                .as("text compares without case")
                .isTrue();
        assertThat(Gate.parse("%rank% > gold").test(vip))
                .as("text has no order")
                .isFalse();
    }

    @Test
    void andBindsTighterThanOrAndNotTurnsOneTestRound() {
        Gate gate = Gate.parse("permission:uxmchat.vip && !world:pvp || gamemode:survival");

        assertThat(gate.test(vip)).isTrue();
        assertThat(gate.test(newcomer))
                .as("the second half lets a survival player in")
                .isTrue();
        assertThat(Gate.parse("permission:uxmchat.vip && !world:hub").test(vip)).isFalse();
    }

    @Test
    void aLineThatDoesNotReadIsHeardByNobody() {
        assertThat(Gate.parse("permission:").test(vip)).isFalse();
        assertThat(Gate.parse("rank gold").test(vip)).isFalse();
        assertThat(Gate.parse("world:hub &&").test(vip)).isFalse();
    }
}
