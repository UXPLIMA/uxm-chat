package com.uxplima.chat.adapter.outbound.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.uxplima.chat.application.port.ChoiceMoments.Moment;
import com.uxplima.uxmlib.config.HoconConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ChoiceEffectsFileTest {

    @TempDir
    Path folder;

    @Test
    void anEmptyListIsSilenceAndAListLeftOutKeepsTheShippedOne() throws IOException {
        Path file = folder.resolve("tags.conf");
        Files.writeString(file, """
                effects {
                  set = []
                  lapsed = [ "[title] @tag.lapsed" ]
                }
                """);

        var lists = ChoiceEffectsFile.tags(HoconConfig.load(file));

        assertThat(lists.get(Moment.TAG_SET)).isEmpty();
        assertThat(lists.get(Moment.TAG_LAPSED)).containsExactly("[title] @tag.lapsed");
        assertThat(lists.get(Moment.TAG_CLEARED))
                .as("a file written before the block existed still tells the player")
                .contains("[message] @tag.cleared");
    }
}
