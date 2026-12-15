package com.uxplima.chat.application.port;

import java.util.List;

import com.uxplima.chat.domain.announce.Bundle;

public interface BundleStore {

    List<Bundle> all();

    void save(Bundle bundle);

    void delete(String id);
}
