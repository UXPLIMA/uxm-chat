package com.uxplima.chat.domain.tag;

import java.util.List;
import java.util.Objects;

public record TagPrice(
        String currency, String amount, List<String> conditions, List<String> onSuccess, List<String> onFailure) {

    public TagPrice {
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(amount, "amount");
        conditions = List.copyOf(conditions);
        onSuccess = List.copyOf(onSuccess);
        onFailure = List.copyOf(onFailure);
    }
}
