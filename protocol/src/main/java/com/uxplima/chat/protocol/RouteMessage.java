package com.uxplima.chat.protocol;

import java.util.Objects;
import java.util.UUID;

public record RouteMessage(String kind, UUID player, String name, String from, String to, String display, String line) {

    public static final String JOIN = "join";
    public static final String SWITCH = "switch";
    public static final String QUIT = "quit";
    public static final String SAID = "said";

    public RouteMessage {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(display, "display");
        Objects.requireNonNull(line, "line");
    }

    public String deciding() {
        return to.isEmpty() ? from : to;
    }

    public RouteMessage said(String pickedDisplay, String pickedLine) {
        return new RouteMessage(SAID, player, name, from, to, pickedDisplay, pickedLine);
    }

    public byte[] encode() {
        return Payloads.write(out -> {
            out.writeUTF(kind);
            Payloads.uuid(out, player);
            out.writeUTF(name);
            out.writeUTF(from);
            out.writeUTF(to);
            Payloads.text(out, display);
            Payloads.text(out, line);
        });
    }

    public static RouteMessage decode(byte[] bytes) {
        return Payloads.read(
                bytes,
                in -> new RouteMessage(
                        in.readUTF(),
                        Payloads.uuid(in),
                        in.readUTF(),
                        in.readUTF(),
                        in.readUTF(),
                        Payloads.text(in),
                        Payloads.text(in)));
    }
}
