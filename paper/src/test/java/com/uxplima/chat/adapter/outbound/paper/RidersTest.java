package com.uxplima.chat.adapter.outbound.paper;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RidersTest {

    private static final int PLAYER = 10;
    private static final int NAMETAG = 72;
    private static final int BUBBLE = 900;

    @Test
    void aBubbleIsSeatedNextToTheNametagAnotherPluginSeated() {
        Riders riders = new Riders();
        assertThat(riders.seated(PLAYER, new int[] {NAMETAG})).isEmpty();

        assertThat(riders.add(PLAYER, BUBBLE))
                .as("the client takes the list as every rider, so the nametag stays on it")
                .containsExactly(NAMETAG, BUBBLE);
    }

    @Test
    void anotherPluginSeatingItsNametagAgainKeepsTheBubble() {
        Riders riders = new Riders();
        riders.add(PLAYER, BUBBLE);

        assertThat(riders.seated(PLAYER, new int[] {NAMETAG}))
                .hasValueSatisfying(all -> assertThat(all).containsExactly(NAMETAG, BUBBLE));
        assertThat(riders.seated(PLAYER, new int[] {NAMETAG, BUBBLE}))
                .as("a list that already names both goes out as it is")
                .isEmpty();
    }

    @Test
    void theServerClearingItsRidersLeavesOnlyTheBubble() {
        Riders riders = new Riders();
        riders.seated(PLAYER, new int[] {NAMETAG});
        riders.add(PLAYER, BUBBLE);

        assertThat(riders.seated(PLAYER, new int[0]))
                .hasValueSatisfying(all -> assertThat(all).containsExactly(BUBBLE));
    }

    @Test
    void aBubbleTakenDownIsNoLongerAddedToTheRiders() {
        Riders riders = new Riders();
        riders.seated(PLAYER, new int[] {NAMETAG});
        riders.add(PLAYER, BUBBLE);

        riders.remove(PLAYER, BUBBLE);

        assertThat(riders.seated(PLAYER, new int[] {NAMETAG})).isEmpty();
        assertThat(riders.add(PLAYER, BUBBLE + 1)).containsExactly(NAMETAG, BUBBLE + 1);
    }

    @Test
    void aRemovedPlayerTakesTheBubblesOnItAlongAndOnlyThose() {
        Riders riders = new Riders();
        riders.add(PLAYER, BUBBLE);
        riders.add(PLAYER + 1, BUBBLE + 1);

        assertThat(riders.removed(new int[] {PLAYER, 55})).containsExactly(BUBBLE);
        assertThat(riders.removed(new int[] {PLAYER}))
                .as("a bubble is removed once")
                .isEmpty();
        assertThat(riders.seated(PLAYER + 1, new int[0]))
                .hasValueSatisfying(all -> assertThat(all).containsExactly(BUBBLE + 1));
    }

    @Test
    void aPlayerSeenAgainAfterRemovalStartsWithNoRiders() {
        Riders riders = new Riders();
        riders.seated(PLAYER, new int[] {NAMETAG});
        riders.removed(new int[] {PLAYER});

        assertThat(riders.add(PLAYER, BUBBLE)).containsExactly(BUBBLE);
    }
}
