package com.uxplima.chat.protocol;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record PresenceMessage(String server, List<Entry> players) {

    public PresenceMessage {
        Objects.requireNonNull(server, "server");
        players = List.copyOf(Objects.requireNonNull(players, "players"));
    }

    public record Entry(UUID id, String name, boolean vanished, boolean staff) {

        public Entry {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(name, "name");
        }
    }

    public byte[] encode() {
        return Payloads.write(out -> {
            out.writeUTF(server);
            out.writeInt(players.size());
            for (Entry entry : players) {
                Payloads.uuid(out, entry.id());
                out.writeUTF(entry.name());
                out.writeBoolean(entry.vanished());
                out.writeBoolean(entry.staff());
            }
        });
    }

    public static PresenceMessage decode(byte[] bytes) {
        return Payloads.read(bytes, in -> {
            String server = in.readUTF();
            int size = in.readInt();
            if (size < 0 || size > 10_000) {
                throw new java.io.IOException("too many players: " + size);
            }
            List<Entry> players = new ArrayList<>(size);
            for (int at = 0; at < size; at++) {
                players.add(new Entry(Payloads.uuid(in), in.readUTF(), in.readBoolean(), in.readBoolean()));
            }
            return new PresenceMessage(server, players);
        });
    }
}
