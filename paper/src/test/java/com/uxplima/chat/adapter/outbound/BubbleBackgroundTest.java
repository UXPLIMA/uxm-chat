package com.uxplima.chat.adapter.outbound;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BubbleBackgroundTest {

    @Test
    void aBackgroundIsReadAsArgbWithAnOpaqueShortForm() {
        assertThat(PluginSettings.argb("#40000000")).isEqualTo(0x40000000);
        assertThat(PluginSettings.argb("#00000000")).isZero();
        assertThat(PluginSettings.argb("#80FF0000")).isEqualTo(0x80FF0000);
        assertThat(PluginSettings.argb("#336699")).isEqualTo(0xFF336699);
    }

    @Test
    void anUnreadableBackgroundIsTheVanillaGrey() {
        assertThat(PluginSettings.argb("grey")).isEqualTo(0x40000000);
        assertThat(PluginSettings.argb("#12345")).isEqualTo(0x40000000);
    }
}
