package com.uxplima.chat.application.port;

import java.util.Optional;

public interface AiJudge {

    Optional<String> judge(String text);
}
