package com.uxplima.chat.adapter.outbound.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import com.uxplima.chat.domain.announce.Announcement;
import com.uxplima.chat.domain.announce.Bundle;
import com.uxplima.chat.domain.announce.Surface;
import org.junit.jupiter.api.Test;

class BundleJsonTest {

    @Test
    void aCentredAnnouncementStaysCentredThroughTheDatabase() {
        Bundle bundle = new Bundle(
                "notices",
                Duration.ofMinutes(5),
                false,
                Optional.empty(),
                Optional.empty(),
                List.of(announcement("store", true), announcement("tip", false)));

        Bundle read = BundleJson.read("notices", BundleJson.write(bundle));

        assertThat(read.announcements()).extracting(Announcement::centred).containsExactly(true, false);
    }

    @Test
    void aBundleWrittenBeforeCentringReadsAsNotCentred() {
        String before = "{\"interval-seconds\":300,\"random\":false,\"announcements\":"
                + "[{\"id\":\"discord\",\"lines\":[\"@announce.discord\"],\"surfaces\":[\"CHAT\"]}]}";

        Bundle read = BundleJson.read("tips", before);

        assertThat(read.announcements().getFirst().centred()).isFalse();
    }

    private static Announcement announcement(String id, boolean centred) {
        return new Announcement(
                id,
                List.of("<gold>Title", "", "<body>A line."),
                EnumSet.of(Surface.CHAT),
                "",
                "",
                List.of(),
                0,
                Duration.ZERO,
                false,
                centred,
                true,
                "");
    }
}
