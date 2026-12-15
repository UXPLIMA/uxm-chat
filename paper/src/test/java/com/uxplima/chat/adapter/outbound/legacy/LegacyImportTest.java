package com.uxplima.chat.adapter.outbound.legacy;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.uxplima.uxmlib.config.HoconConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.helpers.NOPLogger;

class LegacyImportTest {

    @TempDir
    Path plugins;

    @Test
    void theLanguageLinesOfUxmTagsTagsReachThisPluginsMessagesFilesAndAnOperatorsOwnLineStays() throws IOException {
        Path tags = Files.createDirectories(plugins.resolve("uxmTags/messages"));
        Files.writeString(plugins.resolve("uxmTags/config.conf"), """
                tags {
                  vip { display = "@custom.tag.vip" }
                  mvp { display = "@custom.tag.mvp" }
                  plain { display = "<gold>[Plain]" }
                }
                """);
        Files.writeString(tags.resolve("messages_tr.conf"), """
                custom.tag.vip = "<gold>[ÖZEL] "
                custom.tag.mvp = "<aqua>\\"MVP\\""
                custom.unused = "x"
                """);
        Path own = Files.createDirectories(plugins.resolve("uxmChat"));
        Path messages = Files.createDirectories(own.resolve("messages"));
        Files.writeString(messages.resolve("messages_tr.conf"), """
                # The operator's file.
                custom { tag { mvp = "<red>[Benim MVP]" } }
                """);

        new LegacyImport(plugins, own, NOPLogger.NOP_LOGGER).tagWords(messages);

        HoconConfig mine = HoconConfig.load(messages.resolve("messages_tr.conf"));
        assertThat(mine.getString("custom.tag.vip", "")).isEqualTo("<gold>[ÖZEL] ");
        assertThat(mine.getString("custom.tag.mvp", "")).isEqualTo("<red>[Benim MVP]");
        assertThat(mine.nodeAt("custom", "unused").virtual())
                .as("a line no tag names stays behind")
                .isTrue();
        assertThat(Files.readString(messages.resolve("messages_tr.conf"))).startsWith("# The operator's file.");
    }
}
