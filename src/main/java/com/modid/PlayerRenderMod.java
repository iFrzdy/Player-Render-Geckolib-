package com.modid;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

/**
 * Entrypoint "main": corre en el servidor (dedicado o integrado) y también en el cliente.
 * Tiene que estar en fabric.mod.json -> "entrypoints" -> "main".
 */
public class PlayerRenderMod implements ModInitializer {
    @Override
    public void onInitialize() {
        // El tipo de paquete se registra en ambos lados; el cliente le agrega el receptor en PlayerRenderClient.
        PayloadTypeRegistry.playS2C().register(ModelSyncPayload.TYPE, ModelSyncPayload.CODEC);

        // Carga los modelos guardados del mundo al arrancar el servidor
        ServerLifecycleEvents.SERVER_STARTED.register(ServerModelAssignments::load);

        // Al entrar un jugador: él recibe los modelos de todos, y todos reciben el suyo
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerModelAssignments.sendAllTo(handler.getPlayer());
            ServerModelAssignments.broadcast(server, handler.getPlayer().getUUID());
        });

        CommandRegistrationCallback.EVENT.register(ModelCommand::register);
    }
}