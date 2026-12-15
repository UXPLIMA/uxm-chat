package com.uxplima.chat.application.port;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.chat.domain.channel.Membership;

public interface MembershipStore {

    Optional<Membership> membershipOf(UUID player);

    void saveMembership(UUID player, Membership membership);
}
