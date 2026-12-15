package com.uxplima.chat.application.text;

public final class OperatorText {

    private OperatorText() {}

    public static String source(String text) {
        if (text.isEmpty()) {
            return "";
        }
        return text.indexOf('<') >= 0 ? text : ColourCodes.source(text, ColourCodes.Allowed.all());
    }
}
