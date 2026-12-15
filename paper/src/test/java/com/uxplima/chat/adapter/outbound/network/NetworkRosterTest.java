package com.uxplima.chat.adapter.outbound.network;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.Online;
import com.uxplima.chat.protocol.PresenceMessage;
import org.junit.jupiter.api.Test;

class NetworkRosterTest {

    private static final UUID SAM = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    private final List<Chatter> here = new ArrayList<>();

    private static Chatter player(UUID id, String name) {
        return (Chatter) Proxy.newProxyInstance(
                Chatter.class.getClassLoader(),
                new Class<?>[] {Chatter.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "id" -> id;
                    case "name" -> name;
                    case "vanished", "hasPermission" -> false;
                    default -> null;
                });
    }

    private NetworkRoster roster() {
        Online online = new Online() {
            @Override
            public Optional<Chatter> byId(UUID id) {
                return here.stream().filter(chatter -> chatter.id().equals(id)).findFirst();
            }

            @Override
            public Optional<Chatter> byName(String name) {
                return here.stream()
                        .filter(chatter -> chatter.name().equals(name))
                        .findFirst();
            }

            @Override
            public Collection<Chatter> all() {
                return here;
            }
        };
        return new NetworkRoster(online, "survival", Clock.fixed(Instant.EPOCH, ZoneOffset.UTC), "staff");
    }

    @Test
    void aPlayerTheServerTheyLeftStillListsIsAMoveAndNotAJoin() {
        NetworkRoster roster = roster();
        roster.heard(new PresenceMessage("lobby", List.of(new PresenceMessage.Entry(SAM, "Sam", false, false))));
        here.add(player(SAM, "Sam"));

        assertThat(roster.byId(SAM).orElseThrow().server())
                .as("listed here first")
                .isEqualTo("survival");
        assertThat(roster.listedElsewhere(SAM)).isTrue();
    }

    @Test
    void aPlayerNoOtherServerListsJoinedTheNetwork() {
        NetworkRoster roster = roster();
        roster.heard(new PresenceMessage("lobby", List.of()));
        here.add(player(SAM, "Sam"));

        assertThat(roster.listedElsewhere(SAM)).isFalse();
    }
}
