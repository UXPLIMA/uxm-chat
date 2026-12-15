package com.uxplima.chat.application.port;

import com.uxplima.chat.domain.tag.TagPrice;

public interface TagPurchases {

    enum Outcome {
        PAID,
        CONDITIONS,
        TOO_POOR,
        NO_CURRENCY
    }

    Outcome buy(Chatter buyer, TagPrice price);

    String describe(TagPrice price);
}
