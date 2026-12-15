package com.uxplima.chat.application.port;

import java.util.UUID;

import com.uxplima.chat.domain.tag.TagProfile;

public interface TagProfileStore {

    TagProfile profileOf(UUID player);

    void saveProfile(UUID player, TagProfile profile);
}
