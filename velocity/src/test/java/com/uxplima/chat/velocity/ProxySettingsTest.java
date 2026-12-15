package com.uxplima.chat.velocity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProxySettingsTest {

    @Test
    void aNewProxyWritesTheFileAndRunsTheBroker(@TempDir Path folder) throws IOException {
        ProxySettings settings = ProxySettings.load(folder);

        assertThat(Files.exists(folder.resolve("config.conf"))).isTrue();
        assertThat(settings.mode()).isEqualTo(ProxySettings.DIRECT);
        assertThat(settings.port()).isEqualTo(25590);
    }

    @Test
    void aRedisNetworkIsReadWithItsAddress(@TempDir Path folder) throws IOException {
        Files.writeString(
                folder.resolve("config.conf"),
                "network { mode = \"Redis\", redis-uri = \"redis://:secret@10.0.0.5:6380\" }");

        ProxySettings settings = ProxySettings.load(folder);

        assertThat(settings.mode()).isEqualTo(ProxySettings.REDIS);
        assertThat(settings.redisUri()).isEqualTo("redis://:secret@10.0.0.5:6380");
    }

    @Test
    void aModeTheProxyDoesNotKnowIsRefused(@TempDir Path folder) throws IOException {
        Files.writeString(folder.resolve("config.conf"), "network { mode = \"kafka\" }");

        assertThatThrownBy(() -> ProxySettings.load(folder)).hasMessageContaining("direct or redis");
    }
}
