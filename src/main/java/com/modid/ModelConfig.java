package com.modid;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Lee .minecraft/player-render/models.json (si no existe, lo crea con el modelo "default").
 *
 * Todo lo de los modelos vive en la carpeta .minecraft/player-render/ (no en el mod ni en un resource pack visible):
 *
 *   player-render/models.json                                       <- este archivo: nombre -> modelo, animación, textura
 *   player-render/assets/player-render/geckolib/models/robot.geo.json
 *   player-render/assets/player-render/geckolib/animations/robot.animation.json   (opcional)
 *   player-render/assets/player-render/textures/entity/robot.png
 *
 * En el json:
 *   model / animation  -> identificadores. "player-render:robot" = assets/player-render/geckolib/models/robot.geo.json
 *                         (y para animación: assets/player-render/geckolib/animations/robot.animation.json)
 *   texture            -> ruta completa con .png
 *   use_player_skin    -> true: usa la skin de cada jugador. false: usa siempre "texture".
 *
 * El servidor solo usa los NOMBRES (para validar /model y sugerirlos); el cliente usa todo.
 */
public final class ModelConfig {
    public static final String DEFAULT = "default";
    private static final Logger LOGGER = LoggerFactory.getLogger("player-render");

    public record Entry(String name, ResourceLocation model, ResourceLocation animation,
                        ResourceLocation texture, boolean usePlayerSkin) {
    }

    private static final String DEFAULT_JSON = """
            {
              "models": {
                "default": {
                  "model": "player-render:player_render",
                  "animation": "player-render:player_render",
                  "texture": "player-render:textures/entity/player_render.png",
                  "use_player_skin": true
                }
              }
            }
            """;

    private ModelConfig() {
    }

    public static Map<String, Entry> load() {
        Map<String, Entry> result = new LinkedHashMap<>();
        Path file = FabricLoader.getInstance().getGameDir().resolve("player-render").resolve("models.json");

        try {
            if (!Files.exists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, DEFAULT_JSON);
            }

            JsonObject models = JsonParser.parseString(Files.readString(file)).getAsJsonObject().getAsJsonObject("models");

            for (Map.Entry<String, JsonElement> e : models.entrySet()) {
                try {
                    JsonObject o = e.getValue().getAsJsonObject();
                    result.put(e.getKey(), new Entry(
                            e.getKey(),
                            ResourceLocation.parse(o.get("model").getAsString()),
                            ResourceLocation.parse(o.get("animation").getAsString()),
                            ResourceLocation.parse(o.get("texture").getAsString()),
                            o.has("use_player_skin") && o.get("use_player_skin").getAsBoolean()));
                } catch (Exception ex) {
                    LOGGER.error("[PlayerRender] modelo '{}' inválido en el json, se ignora: {}", e.getKey(), ex.toString());
                }
            }
        } catch (Exception ex) {
            LOGGER.error("[PlayerRender] no se pudo leer player-render/models.json: {}", ex.toString());
        }

        // "default" siempre tiene que existir
        result.computeIfAbsent(DEFAULT, n -> new Entry(n,
                ResourceLocation.fromNamespaceAndPath("player-render", "player_render"),
                ResourceLocation.fromNamespaceAndPath("player-render", "player_render"),
                ResourceLocation.fromNamespaceAndPath("player-render", "textures/entity/player_render.png"),
                true));

        return result;
    }
}