package com.uxplima.chat.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.chat.domain.social.FriendRequest;
import com.uxplima.chat.domain.social.Friendship;

public interface FriendStore {

    List<Friendship> friendsOf(UUID owner);

    List<UUID> friendOf(UUID player);

    boolean friends(UUID first, UUID second);

    void befriend(UUID first, UUID second);

    void unfriend(UUID first, UUID second);

    void favourite(UUID owner, UUID friend, boolean favourite);

    Optional<FriendRequest> request(UUID from, UUID to);

    List<FriendRequest> requestsTo(UUID to);

    void request(FriendRequest request);

    void dropRequest(UUID from, UUID to);
}
