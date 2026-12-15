package com.uxplima.chat.adapter.outbound.paper;

import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

final class Riders {

    private static final int[] NONE = new int[0];

    private final Map<Integer, int[]> others = new HashMap<>();
    private final Map<Integer, Set<Integer>> bubbles = new HashMap<>();

    Optional<int[]> seated(int vehicle, int[] passengers) {
        Set<Integer> ours = bubbles.getOrDefault(vehicle, Set.of());
        int[] theirs = IntStream.of(passengers).filter(id -> !ours.contains(id)).toArray();
        if (theirs.length == 0) {
            others.remove(vehicle);
        } else {
            others.put(vehicle, theirs);
        }
        int[] all = riders(vehicle);
        return Arrays.equals(all, passengers) ? Optional.empty() : Optional.of(all);
    }

    int[] add(int vehicle, int bubble) {
        bubbles.computeIfAbsent(vehicle, unused -> new LinkedHashSet<>()).add(bubble);
        return riders(vehicle);
    }

    void remove(int vehicle, int bubble) {
        Set<Integer> ours = bubbles.get(vehicle);
        if (ours != null && ours.remove(bubble) && ours.isEmpty()) {
            bubbles.remove(vehicle);
        }
    }

    int[] removed(int[] entities) {
        IntStream.Builder gone = IntStream.builder();
        for (int entity : entities) {
            others.remove(entity);
            Set<Integer> ours = bubbles.remove(entity);
            if (ours != null) {
                ours.forEach(gone::add);
            }
        }
        return gone.build().toArray();
    }

    private int[] riders(int vehicle) {
        int[] theirs = others.getOrDefault(vehicle, NONE);
        Set<Integer> ours = bubbles.getOrDefault(vehicle, Set.of());
        return IntStream.concat(IntStream.of(theirs), ours.stream().mapToInt(Integer::intValue))
                .toArray();
    }
}
