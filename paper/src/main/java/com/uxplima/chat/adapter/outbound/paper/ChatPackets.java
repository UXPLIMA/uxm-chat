package com.uxplima.chat.adapter.outbound.paper;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Optional;

import net.kyori.adventure.text.Component;

import org.jspecify.annotations.Nullable;

final class ChatPackets {

    private static final String SYSTEM = "net.minecraft.network.protocol.game.ClientboundSystemChatPacket";
    private static final String DISGUISED = "net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket";
    private static final String NMS_COMPONENT = "net.minecraft.network.chat.Component";

    private final Class<?> system;
    private final Class<?> disguised;
    private final MethodHandle systemContent;
    private final MethodHandle overlay;
    private final MethodHandle disguisedMessage;
    private final MethodHandle newSystem;
    private final ClassValue<@Nullable MethodHandle> adventureOf = new ClassValue<>() {
        @Override
        protected @Nullable MethodHandle computeValue(Class<?> type) {
            try {
                return MethodHandles.publicLookup()
                        .findVirtual(type, "adventure$component", MethodType.methodType(Component.class));
            } catch (ReflectiveOperationException absent) {
                return null;
            }
        }
    };

    private ChatPackets(ClassLoader server) throws ReflectiveOperationException {
        MethodHandles.Lookup lookup = MethodHandles.publicLookup();
        this.system = Class.forName(SYSTEM, false, server);
        this.disguised = Class.forName(DISGUISED, false, server);
        Class<?> nmsComponent = Class.forName(NMS_COMPONENT, false, server);
        this.systemContent = lookup.findVirtual(system, "content", MethodType.methodType(nmsComponent));
        this.overlay = lookup.findVirtual(system, "overlay", MethodType.methodType(boolean.class));
        this.disguisedMessage = lookup.findVirtual(disguised, "message", MethodType.methodType(nmsComponent));
        this.newSystem =
                lookup.findConstructor(system, MethodType.methodType(void.class, Component.class, boolean.class));
    }

    static Optional<ChatPackets> of(ClassLoader server) {
        try {
            return Optional.of(new ChatPackets(server));
        } catch (ReflectiveOperationException | LinkageError absent) {
            return Optional.empty();
        }
    }

    Optional<ChatWindow.Message> message(Object packet) {
        try {
            if (system.isInstance(packet)) {
                if ((boolean) overlay.invoke(packet)) {
                    return Optional.empty();
                }
                return Optional.of(new ChatWindow.Message(packet, adventure(systemContent.invoke(packet))));
            }
            if (disguised.isInstance(packet)) {
                return Optional.of(new ChatWindow.Message(packet, adventure(disguisedMessage.invoke(packet))));
            }
            return Optional.empty();
        } catch (Throwable unreadable) {
            return Optional.empty();
        }
    }

    Object systemMessage(Component text) {
        try {
            return newSystem.invoke(text, false);
        } catch (Throwable unbuildable) {
            throw new IllegalStateException("cannot build a system chat packet", unbuildable);
        }
    }

    private @Nullable Component adventure(@Nullable Object nms) throws Throwable {
        if (nms == null) {
            return null;
        }
        MethodHandle unwrap = adventureOf.get(nms.getClass());
        return unwrap == null ? null : (Component) unwrap.invoke(nms);
    }
}
