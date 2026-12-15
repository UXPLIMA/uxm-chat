package com.uxplima.chat.application.port;

import java.util.List;
import java.util.Map;

public interface Conditions {

    boolean meet(Chatter player, List<String> lines, Map<String, String> values);

    void act(Chatter player, List<String> lines, Map<String, String> values);
}
