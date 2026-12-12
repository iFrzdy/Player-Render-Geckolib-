package com.modid.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.modid.client.PlayerModelAssignments;
import com.modid.client.PlayerRenderers;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    /**
     * Se engancha SOLO en el método que dibuja entidades en el mundo. Si la entidad es un jugador, cambia el renderer
     * vanilla por el renderer del modelo que ese jugador tiene asignado.
     * No toca getRenderer(), porque la mano en primera persona lo castea a PlayerRenderer y crashearía.
     */
    @ModifyVariable(
            method = "render(Lnet/minecraft/world/entity/Entity;DDDFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/renderer/entity/EntityRenderer;)V",
            at = @At("HEAD"),
            argsOnly = true
    )
    private EntityRenderer<?, ?> playerrender$useGeoRenderer(EntityRenderer<?, ?> original, @Local(argsOnly = true) Entity entity) {
        if (original instanceof PlayerRenderer && entity instanceof Player player) {
            EntityRenderer<?, ?> geo = PlayerRenderers.get(PlayerModelAssignments.get(player.getUUID()));

            if (geo != null) {
                return geo;
            }
        }

        return original;
    }
}