package com.uxplima.chat.application.port;

import java.util.UUID;

import com.uxplima.chat.domain.settings.PlayerSettings;

public interface SettingsStore {

    PlayerSettings settingsOf(UUID player);

    void saveSettings(UUID player, PlayerSettings settings);
}
