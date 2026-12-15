package com.uxplima.chat.velocity;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SecretsTest {

    @TempDir
    Path folder;

    @Test
    void eachServerGetsItsOwnSecretOnce() throws IOException {
        Secrets.Result first = Secrets.load(folder, List.of("Lobby", "survival-1"));

        assertThat(first.grew()).isTrue();
        assertThat(first.secrets()).containsOnlyKeys("lobby", "survival-1");
        assertThat(first.secrets().get("lobby")).isNotEqualTo(first.secrets().get("survival-1"));

        Secrets.Result again = Secrets.load(folder, List.of("Lobby", "survival-1"));

        assertThat(again.grew()).isFalse();
        assertThat(again.secrets()).isEqualTo(first.secrets());
    }

    @Test
    void aNewServerIsAddedWithoutTouchingTheSecretsAlreadyWritten() throws IOException {
        Secrets.Result before = Secrets.load(folder, List.of("lobby"));

        Secrets.Result after = Secrets.load(folder, List.of("lobby", "creative"));

        assertThat(after.secrets()).containsEntry("lobby", before.secrets().get("lobby"));
        assertThat(after.secrets()).containsKey("creative");
    }

    @Test
    void aServerWhoseNameMakesNoIdIsLeftOffAndNamed() throws IOException {
        Secrets.Result result = Secrets.load(folder, List.of("lobby", "!!!"));

        assertThat(result.secrets()).containsOnlyKeys("lobby");
        assertThat(result.skipped()).containsExactly("!!!");
    }
}
