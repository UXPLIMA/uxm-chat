package com.uxplima.chat.application.port;

import java.util.UUID;

import com.uxplima.chat.domain.colour.ColourChoice;

public interface ColourStore {

    ColourChoice choiceOf(UUID player);

    void saveChoice(UUID player, ColourChoice choice);
}
