package com.uxplima.chat.domain.filter;

import java.util.Optional;

public interface Detector {

    String name();

    Rule rule();

    Optional<Detection> inspect(FilterContext context);
}
