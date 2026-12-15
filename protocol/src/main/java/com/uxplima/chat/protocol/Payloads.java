package com.uxplima.chat.protocol;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class Payloads {

    private Payloads() {}

    @FunctionalInterface
    public interface Body {
        void write(DataOutputStream out) throws IOException;
    }

    @FunctionalInterface
    public interface Reading<T> {
        T read(DataInputStream in) throws IOException;
    }

    public static byte[] write(Body body) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(128);
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            body.write(out);
        } catch (IOException impossible) {
            throw new UncheckedIOException(impossible);
        }
        return bytes.toByteArray();
    }

    public static <T> T read(byte[] bytes, Reading<T> reading) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes))) {
            return reading.read(in);
        } catch (IOException | RuntimeException unreadable) {
            throw new IllegalArgumentException("unreadable payload", unreadable);
        }
    }

    public static void uuid(DataOutputStream out, UUID id) throws IOException {
        out.writeLong(id.getMostSignificantBits());
        out.writeLong(id.getLeastSignificantBits());
    }

    public static UUID uuid(DataInputStream in) throws IOException {
        return new UUID(in.readLong(), in.readLong());
    }

    public static void text(DataOutputStream out, String text) throws IOException {
        byte[] bytes = text.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.write(bytes);
    }

    public static String text(DataInputStream in) throws IOException {
        int length = in.readInt();
        if (length < 0 || length > (1 << 20)) {
            throw new IOException("text length out of range: " + length);
        }
        byte[] bytes = in.readNBytes(length);
        if (bytes.length != length) {
            throw new IOException("text cut short");
        }
        return new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
    }

    public static void uuids(DataOutputStream out, List<UUID> ids) throws IOException {
        out.writeInt(ids.size());
        for (UUID id : ids) {
            uuid(out, id);
        }
    }

    public static List<UUID> uuids(DataInputStream in) throws IOException {
        int size = in.readInt();
        if (size < 0 || size > 10_000) {
            throw new IOException("list size out of range: " + size);
        }
        List<UUID> ids = new ArrayList<>(size);
        for (int at = 0; at < size; at++) {
            ids.add(uuid(in));
        }
        return List.copyOf(ids);
    }
}
