package com.modid.client;

import com.modid.ModelConfig;
import com.modid.ModelSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.world.entity.EntityType;

public class PlayerRenderClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Vanilla no usa este renderer para los jugadores, pero lo aprovechamos como el lugar donde se crean
        // todos los nuestros (uno por modelo del json). Se vuelve a llamar al recargar recursos (F3+T).
        EntityRendererRegistry.register(EntityType.PLAYER, context -> {
            PlayerRenderers.rebuild(context);
            return PlayerRenderers.get(ModelConfig.DEFAULT);
        });

        // El servidor avisa qué modelo tiene cada jugador
        ClientPlayNetworking.registerGlobalReceiver(ModelSyncPayload.TYPE,
                (payload, context) -> PlayerModelAssignments.set(payload.player(), payload.model()));

        // Al salir de un servidor se borran las asignaciones, para que no pasen al siguiente
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> PlayerModelAssignments.clear());
    }
}