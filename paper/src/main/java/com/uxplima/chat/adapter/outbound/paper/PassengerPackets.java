package com.uxplima.chat.adapter.outbound.paper;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Collection;
import java.util.Optional;

final class PassengerPackets {

    private static final String SET_PASSENGERS = "net.minecraft.network.protocol.game.ClientboundSetPassengersPacket";
    private static final String REMOVE_ENTITIES = "net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket";

    static final class Seated {

        private final int vehicle;
        private final int[] passengers;

        Seated(int vehicle, int[] passengers) {
            this.vehicle = vehicle;
            this.passengers = passengers.clone();
        }

        int vehicle() {
            return vehicle;
        }

        int[] passengers() {
            return passengers.clone();
        }
    }

    private final Class<?> setPassengers;
    private final Class<?> removeEntities;
    private final MethodHandle vehicle;
    private final MethodHandle passengers;
    private final MethodHandle entityIds;

    private PassengerPackets(ClassLoader server) throws ReflectiveOperationException {
        MethodHandles.Lookup lookup = MethodHandles.publicLookup();
        this.setPassengers = Class.forName(SET_PASSENGERS, false, server);
        this.removeEntities = Class.forName(REMOVE_ENTITIES, false, server);
        this.vehicle = lookup.findVirtual(setPassengers, "getVehicle", MethodType.methodType(int.class));
        this.passengers = lookup.findVirtual(setPassengers, "getPassengers", MethodType.methodType(int[].class));
        this.entityIds = lookup.unreflect(removeEntities.getMethod("entityIds"));
    }

    static Optional<PassengerPackets> of(ClassLoader server) {
        try {
            return Optional.of(new PassengerPackets(server));
        } catch (ReflectiveOperationException | LinkageError absent) {
            return Optional.empty();
        }
    }

    Optional<Seated> seated(Object packet) {
        if (!setPassengers.isInstance(packet)) {
            return Optional.empty();
        }
        try {
            return Optional.of(new Seated((int) vehicle.invoke(packet), (int[]) passengers.invoke(packet)));
        } catch (Throwable unreadable) {
            return Optional.empty();
        }
    }

    Optional<int[]> removed(Object packet) {
        if (!removeEntities.isInstance(packet)) {
            return Optional.empty();
        }
        try {
            Collection<?> ids = (Collection<?>) entityIds.invoke(packet);
            return Optional.of(ids.stream().mapToInt(id -> (Integer) id).toArray());
        } catch (Throwable unreadable) {
            return Optional.empty();
        }
    }
}
