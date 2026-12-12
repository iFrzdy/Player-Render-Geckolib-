package com.modid.client;

import com.modid.ModelConfig;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/**
 * Un PlayerGeoRenderer por cada modelo del json. Cada uno tiene su propio modelo, animación y textura,
 * y su propio animatable, así cada modelo puede usar un archivo de animaciones distinto.
 */
public final class PlayerRenderers {
    private static final Map<String, PlayerGeoRenderer<?>> RENDERERS = new HashMap<>();

    private PlayerRenderers() {
    }

    /** Se llama cada vez que Minecraft (re)crea los renderers, por ejemplo al recargar recursos con F3+T. */
    public static void rebuild(EntityRendererProvider.Context context) {
        RENDERERS.clear();

        for (ModelConfig.Entry entry : ModelConfig.load().values()) {
            RENDERERS.put(entry.name(), new PlayerGeoRenderer<>(context, entry));
        }
    }

    /** Renderer del modelo pedido; si ese nombre no existe en el json, cae a "default". */
    public static PlayerGeoRenderer<?> get(String name) {
        PlayerGeoRenderer<?> renderer = RENDERERS.get(name);
        return renderer != null ? renderer : RENDERERS.get(ModelConfig.DEFAULT);
    }
}