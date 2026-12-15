package com.uxplima.chat.application.chat;

import java.util.ArrayList;
import java.util.List;

final class Recent {

    private Recent() {}

    static <T> List<T> with(List<T> list, T item, int max) {
        int from = Math.max(0, list.size() + 1 - max);
        List<T> next = new ArrayList<>(list.subList(from, list.size()));
        next.add(item);
        return List.copyOf(next);
    }

    static <T> List<T> newestFirst(List<T> list) {
        return List.copyOf(list.reversed());
    }
}
