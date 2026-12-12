package com.modid;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Lado servidor: guarda qué modelo tiene cada jugador (UUID -> nombre) en un archivo dentro de la carpeta del mundo
 * (player-render-assignments.json), así al salir y volver a entrar, o al reiniciar el servidor, sigue el mismo modelo.
 * Cada cambio se avisa por red a todos los jugadores conectados.
 */
public final class ServerModelAssignments {
    private static final Logger LOGGER = LoggerFactory.getLogger("player-render");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<UUID, String> ASSIGNED = new HashMap<>();
    private static Path file;

    private ServerModelAssignments() {
    }

    /** Se llama al arrancar el servidor (o al abrir un mundo en un solo jugador). */
    public static void load(MinecraftServer server) {
        ASSIGNED.clear();
        file = server.getWorldPath(LevelResource.ROOT).resolve("player-render-assignments.json");

        if (!Files.exists(file)) {
            return;
        }

        try {
            JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();

            for (Map.Entry<String, JsonElement> e : json.entrySet()) {
                ASSIGNED.put(UUID.fromString(e.getKey()), e.getValue().getAsString());
            }
        } catch (Exception ex) {
            LOGGER.error("[PlayerRender] no se pudo leer {}: {}", file, ex.toString());
        }
    }

    private static void save() {
        if (file == null) {
            return;
        }

        try {
            JsonObject json = new JsonObject();
            ASSIGNED.forEach((id, model) -> json.addProperty(id.toString(), model));
            Files.writeString(file, GSON.toJson(json));
        } catch (Exception ex) {
            LOGGER.error("[PlayerRender] no se pudo guardar {}: {}", file, ex.toString());
        }
    }

    public static String get(UUID id) {
        return ASSIGNED.getOrDefault(id, ModelConfig.DEFAULT);
    }

    /** Cambia el modelo de un jugador, lo guarda y se lo avisa a todos los conectados. */
    public static void set(MinecraftServer server, UUID id, String model) {
        if (ModelConfig.DEFAULT.equals(model)) {
            ASSIGNED.remove(id);
        } else {
            ASSIGNED.put(id, model);
        }

        save();
        broadcast(server, id);
    }

    /** Manda el modelo actual de ese jugador a todos los jugadores conectados. */
    public static void broadcast(MinecraftServer server, UUID id) {
        ModelSyncPayload payload = new ModelSyncPayload(id, get(id));

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    /** Manda a un jugador que acaba de entrar los modelos de todos los que ya tienen uno asignado. */
    public static void sendAllTo(ServerPlayer player) {
        ASSIGNED.forEach((id, model) -> ServerPlayNetworking.send(player, new ModelSyncPayload(id, model)));
    }
}