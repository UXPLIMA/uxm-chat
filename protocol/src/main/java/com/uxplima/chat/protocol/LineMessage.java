package com.uxplima.chat.protocol;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record LineMessage(
        UUID lineId,
        UUID sender,
        String senderName,
        String channel,
        String javaJson,
        String bedrockJson,
        String plain,
        List<UUID> mentioned,
        boolean here,
        boolean everyone,
        long sentAt,
        Map<String, Drawing> languages) {

    private static final int MOST_LANGUAGES = 64;

    public record Drawing(String javaJson, String bedrockJson) {

        public Drawing {
            Objects.requireNonNull(javaJson, "javaJson");
            Objects.requireNonNull(bedrockJson, "bedrockJson");
        }
    }

    public LineMessage {
        Objects.requireNonNull(lineId, "lineId");
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(senderName, "senderName");
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(javaJson, "javaJson");
        Objects.requireNonNull(bedrockJson, "bedrockJson");
        Objects.requireNonNull(plain, "plain");
        mentioned = List.copyOf(Objects.requireNonNull(mentioned, "mentioned"));
        languages = Map.copyOf(Objects.requireNonNull(languages, "languages"));
    }

    public byte[] encode() {
        return Payloads.write(out -> {
            Payloads.uuid(out, lineId);
            Payloads.uuid(out, sender);
            out.writeUTF(senderName);
            out.writeUTF(channel);
            Payloads.text(out, javaJson);
            Payloads.text(out, bedrockJson);
            Payloads.text(out, plain);
            Payloads.uuids(out, mentioned);
            out.writeBoolean(here);
            out.writeBoolean(everyone);
            out.writeLong(sentAt);
            out.writeInt(languages.size());
            for (Map.Entry<String, Drawing> language : languages.entrySet()) {
                out.writeUTF(language.getKey());
                Payloads.text(out, language.getValue().javaJson());
                Payloads.text(out, language.getValue().bedrockJson());
            }
        });
    }

    public static LineMessage decode(byte[] bytes) {
        return Payloads.read(
                bytes,
                in -> new LineMessage(
                        Payloads.uuid(in),
                        Payloads.uuid(in),
                        in.readUTF(),
                        in.readUTF(),
                        Payloads.text(in),
                        Payloads.text(in),
                        Payloads.text(in),
                        Payloads.uuids(in),
                        in.readBoolean(),
                        in.readBoolean(),
                        in.readLong(),
                        languages(in)));
    }

    private static Map<String, Drawing> languages(DataInputStream in) throws IOException {
        if (in.available() == 0) {
            return Map.of();
        }
        int count = in.readInt();
        if (count < 0 || count > MOST_LANGUAGES) {
            throw new IOException("a line claims " + count + " languages");
        }
        Map<String, Drawing> languages = new LinkedHashMap<>();
        for (int index = 0; index < count; index++) {
            languages.put(in.readUTF(), new Drawing(Payloads.text(in), Payloads.text(in)));
        }
        return languages;
    }
}
