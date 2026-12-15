package com.uxplima.chat.protocol;

import java.util.Objects;
import java.util.UUID;

public record PrivateMessage(
        UUID id,
        UUID from,
        String fromName,
        String fromDisplay,
        String toName,
        String body,
        String styledBody,
        boolean bypass) {

    public PrivateMessage {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(fromName, "fromName");
        Objects.requireNonNull(fromDisplay, "fromDisplay");
        Objects.requireNonNull(toName, "toName");
        Objects.requireNonNull(body, "body");
        Objects.requireNonNull(styledBody, "styledBody");
    }

    public byte[] encode() {
        return Payloads.write(out -> {
            Payloads.uuid(out, id);
            Payloads.uuid(out, from);
            out.writeUTF(fromName);
            Payloads.text(out, fromDisplay);
            out.writeUTF(toName);
            Payloads.text(out, body);
            Payloads.text(out, styledBody);
            out.writeBoolean(bypass);
        });
    }

    public static PrivateMessage decode(byte[] bytes) {
        return Payloads.read(
                bytes,
                in -> new PrivateMessage(
                        Payloads.uuid(in),
                        Payloads.uuid(in),
                        in.readUTF(),
                        Payloads.text(in),
                        in.readUTF(),
                        Payloads.text(in),
                        Payloads.text(in),
                        in.readBoolean()));
    }
}
