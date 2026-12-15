package com.uxplima.chat.application.port;

import java.util.List;

import com.uxplima.chat.domain.tag.Tag;
import com.uxplima.chat.domain.tag.TagId;

public interface TagStore {

    List<Tag> all();

    void save(Tag tag);

    void delete(TagId id);
}
