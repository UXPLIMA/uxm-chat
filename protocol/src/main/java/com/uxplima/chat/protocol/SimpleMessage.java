package com.uxplima.chat.protocol;

import java.util.Objects;

public record SimpleMessage(String kind, String subject, String text, String extra) {

    public SimpleMessage {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(extra, "extra");
    }

    public byte[] encode() {
        return Payloads.write(out -> {
            out.writeUTF(kind);
            out.writeUTF(subject);
            Payloads.text(out, text);
            Payloads.text(out, extra);
        });
    }

    public static SimpleMessage decode(byte[] bytes) {
        return Payloads.read(
                bytes, in -> new SimpleMessage(in.readUTF(), in.readUTF(), Payloads.text(in), Payloads.text(in)));
    }
}
