package com.uxplima.chat.protocol;

import java.util.Objects;
import java.util.UUID;

public record PrivateAnswer(UUID id, UUID sender, String toName, String kind, String text) {

    public PrivateAnswer {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(toName, "toName");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(text, "text");
    }

    public byte[] encode() {
        return Payloads.write(out -> {
            Payloads.uuid(out, id);
            Payloads.uuid(out, sender);
            out.writeUTF(toName);
            out.writeUTF(kind);
            Payloads.text(out, text);
        });
    }

    public static PrivateAnswer decode(byte[] bytes) {
        return Payloads.read(
                bytes,
                in -> new PrivateAnswer(
                        Payloads.uuid(in), Payloads.uuid(in), in.readUTF(), in.readUTF(), Payloads.text(in)));
    }
}
