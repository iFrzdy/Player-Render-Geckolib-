package com.modid.client;

import com.modid.ModelConfig;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Qué modelo tiene cada jugador, del lado del cliente.
 * En la etapa 2 el servidor llena este mapa por red; por ahora se llena con /modeltest.
 */
public final class PlayerModelAssignments {
    private static final Map<UUID, String> ASSIGNED = new ConcurrentHashMap<>();

    private PlayerModelAssignments() {
    }

    public static String get(UUID id) {
        return ASSIGNED.getOrDefault(id, ModelConfig.DEFAULT);
    }

    public static void set(UUID id, String model) {
        ASSIGNED.put(id, model);
    }

    public static void clear() {
        ASSIGNED.clear();
    }
}