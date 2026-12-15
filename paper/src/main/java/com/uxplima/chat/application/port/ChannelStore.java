package com.uxplima.chat.application.port;

import java.util.List;

import com.uxplima.chat.domain.channel.Channel;
import com.uxplima.chat.domain.channel.ChannelId;

public interface ChannelStore {

    List<Channel> all();

    void save(Channel channel);

    void delete(ChannelId id);
}
