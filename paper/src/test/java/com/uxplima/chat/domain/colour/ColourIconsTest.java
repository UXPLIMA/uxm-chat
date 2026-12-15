package com.uxplima.chat.domain.colour;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ColourIconsTest {

    private static final Map<String, String> NONE = Map.of();

    @Test
    void aNamedColourShowsTheDyeOfThatColour() {
        assertThat(ColourIcons.nearest(List.of("red"), NONE::get)).isEqualTo("RED_DYE");
        assertThat(ColourIcons.nearest(List.of("gold"), NONE::get)).isEqualTo("ORANGE_DYE");
        assertThat(ColourIcons.nearest(List.of("dark_purple"), NONE::get)).isEqualTo("PURPLE_DYE");
        assertThat(ColourIcons.nearest(List.of("dark_gray"), NONE::get)).isEqualTo("GRAY_DYE");
        assertThat(ColourIcons.nearest(List.of("black"), NONE::get)).isEqualTo("BLACK_DYE");
    }

    @Test
    void aGradientShowsTheDyeOfItsFirstColour() {
        assertThat(ColourIcons.nearest(List.of("#7f00ff", "#e100ff"), NONE::get))
                .isEqualTo("PURPLE_DYE");
        assertThat(ColourIcons.nearest(List.of("#f857a6", "#ff5858"), NONE::get))
                .isEqualTo("PINK_DYE");
    }

    @Test
    void aColourTheServerNamedItselfIsReadThroughItsHex() {
        Map<String, String> named = Map.of("rose", "#ff6b8b");

        assertThat(ColourIcons.nearest(List.of("rose"), named::get)).isEqualTo("PINK_DYE");
    }

    @Test
    void aRainbowOrAnUnknownNameKeepsTheWhiteDye() {
        assertThat(ColourIcons.nearest(List.of(), NONE::get)).isEqualTo(ColourIcons.FALLBACK);
        assertThat(ColourIcons.nearest(List.of("nothing"), NONE::get)).isEqualTo(ColourIcons.FALLBACK);
    }
}
