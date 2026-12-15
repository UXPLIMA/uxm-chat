package com.uxplima.chat.domain.colour;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

public final class ColourIcons {

    public static final String FALLBACK = "WHITE_DYE";

    private static final Map<String, String> NAMED = Map.ofEntries(
            Map.entry("black", "BLACK_DYE"),
            Map.entry("dark_blue", "BLUE_DYE"),
            Map.entry("dark_green", "GREEN_DYE"),
            Map.entry("dark_aqua", "CYAN_DYE"),
            Map.entry("dark_red", "RED_DYE"),
            Map.entry("dark_purple", "PURPLE_DYE"),
            Map.entry("gold", "ORANGE_DYE"),
            Map.entry("gray", "LIGHT_GRAY_DYE"),
            Map.entry("grey", "LIGHT_GRAY_DYE"),
            Map.entry("dark_gray", "GRAY_DYE"),
            Map.entry("dark_grey", "GRAY_DYE"),
            Map.entry("blue", "BLUE_DYE"),
            Map.entry("green", "LIME_DYE"),
            Map.entry("aqua", "LIGHT_BLUE_DYE"),
            Map.entry("red", "RED_DYE"),
            Map.entry("light_purple", "MAGENTA_DYE"),
            Map.entry("yellow", "YELLOW_DYE"),
            Map.entry("white", "WHITE_DYE"));

    private static final Map<String, Integer> HUES = Map.ofEntries(
            Map.entry("RED_DYE", 3),
            Map.entry("ORANGE_DYE", 27),
            Map.entry("YELLOW_DYE", 48),
            Map.entry("LIME_DYE", 85),
            Map.entry("CYAN_DYE", 180),
            Map.entry("LIGHT_BLUE_DYE", 195),
            Map.entry("BLUE_DYE", 236),
            Map.entry("PURPLE_DYE", 279),
            Map.entry("MAGENTA_DYE", 305),
            Map.entry("PINK_DYE", 343));

    private ColourIcons() {}

    public static String nearest(List<String> colours, Function<String, @Nullable String> named) {
        Objects.requireNonNull(colours, "colours");
        Objects.requireNonNull(named, "named");
        if (colours.isEmpty()) {
            return FALLBACK;
        }
        String first = colours.get(0).toLowerCase(Locale.ROOT);
        @Nullable String own = named.apply(first);
        String colour = own == null || own.isEmpty() ? first : own.toLowerCase(Locale.ROOT);
        if (NAMED.containsKey(colour)) {
            return NAMED.get(colour);
        }
        if (!ColourPreset.isHex(colour)) {
            return FALLBACK;
        }
        return ofHex(Integer.parseInt(colour.substring(1), 16));
    }

    private static String ofHex(int rgb) {
        float red = ((rgb >> 16) & 0xFF) / 255f;
        float green = ((rgb >> 8) & 0xFF) / 255f;
        float blue = (rgb & 0xFF) / 255f;
        float brightness = Math.max(red, Math.max(green, blue));
        float range = brightness - Math.min(red, Math.min(green, blue));
        float saturation = brightness == 0f ? 0f : range / brightness;
        float hue;
        if (range == 0f) {
            hue = 0f;
        } else if (brightness == red) {
            hue = 60f * (((green - blue) / range + 6f) % 6f);
        } else if (brightness == green) {
            hue = 60f * ((blue - red) / range + 2f);
        } else {
            hue = 60f * ((red - green) / range + 4f);
        }
        if (saturation < 0.2f) {
            if (brightness > 0.85f) {
                return "WHITE_DYE";
            }
            if (brightness > 0.55f) {
                return "LIGHT_GRAY_DYE";
            }
            return brightness > 0.25f ? "GRAY_DYE" : "BLACK_DYE";
        }
        String best = FALLBACK;
        float bestDistance = Float.MAX_VALUE;
        for (Map.Entry<String, Integer> dye : HUES.entrySet()) {
            float apart = Math.abs(hue - dye.getValue());
            float distance = Math.min(apart, 360f - apart);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = dye.getKey();
            }
        }
        if (best.equals("LIME_DYE") && brightness < 0.6f) {
            return "GREEN_DYE";
        }
        if (best.equals("ORANGE_DYE") && brightness < 0.6f) {
            return "BROWN_DYE";
        }
        return best;
    }
}
