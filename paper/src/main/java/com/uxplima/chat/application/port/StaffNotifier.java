package com.uxplima.chat.application.port;

import java.util.Map;

import com.uxplima.uxmlib.text.message.MessageKey;

public interface StaffNotifier {

    void notify(String permission, MessageKey key, Map<String, String> values);
}
