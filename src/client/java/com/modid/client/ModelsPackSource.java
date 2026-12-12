package com.modid.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Consumer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Hace que Minecraft cargue la carpeta .minecraft/player-render/ como un paquete de recursos OBLIGATORIO:
 * siempre está activo y el jugador no lo puede desactivar ni mover desde el menú de paquetes de recursos.
 * Lo agrega PackRepositoryMixin al repositorio de paquetes de recursos del cliente.
 *
 * Estructura de la carpeta (los archivos se pueden agregar sin recompilar; después, F3+T):
 *   player-render/models.json
 *   player-render/assets/player-render/geckolib/models/<nombre>.geo.json
 *   player-render/assets/player-render/geckolib/animations/<nombre>.animation.json
 *   player-render/assets/player-render/textures/entity/<nombre>.png
 */
public class ModelsPackSource implements RepositorySource {
    private static final Logger LOGGER = LoggerFactory.getLogger("player-render");

    /** pack_format de los paquetes de recursos de Minecraft 1.21.5. */
    private static final int PACK_FORMAT = 55;

    @Override
    public void loadPacks(Consumer<Pack> onLoad) {
        Path root = FabricLoader.getInstance().getGameDir().resolve("player-render");

        try {
            // Se crea la estructura vacía la primera vez, así se ve dónde va cada cosa
            Files.createDirectories(root.resolve("assets/player-render/geckolib/models"));
            Files.createDirectories(root.resolve("assets/player-render/geckolib/animations"));
            Files.createDirectories(root.resolve("assets/player-render/textures/entity"));

            Path meta = root.resolve("pack.mcmeta");
            if (!Files.exists(meta)) {
                Files.writeString(meta, "{\"pack\":{\"pack_format\":" + PACK_FORMAT + ",\"description\":\"Modelos de player-render\"}}");
            }
        } catch (IOException ex) {
            LOGGER.error("[PlayerRender] no se pudo preparar la carpeta {}: {}", root, ex.toString());
            return;
        }

        PackLocationInfo info = new PackLocationInfo("player_render_models",
                Component.literal("Player Render Models"), PackSource.BUILT_IN, Optional.empty());

        // required = true: siempre activo y no se puede desactivar. Arriba de todo, para que sus archivos ganen.
        Pack pack = Pack.readMetaAndCreate(info, new PathPackResources.PathResourcesSupplier(root),
                PackType.CLIENT_RESOURCES, new PackSelectionConfig(true, Pack.Position.TOP, false));

        if (pack == null) {
            LOGGER.error("[PlayerRender] no se pudo leer {} como paquete de recursos (¿pack.mcmeta inválido?)", root);
            return;
        }

        onLoad.accept(pack);
    }
}