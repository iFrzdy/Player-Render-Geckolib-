package com.modid.client;

import com.modid.ModelConfig;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import software.bernie.geckolib.GeckoLibConstants;
import software.bernie.geckolib.renderer.GeoReplacedEntityRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;

/**
 * Renderer GeckoLib que reemplaza al renderer vanilla del jugador (en el mundo, no en primera persona).
 * Hay UNO por cada modelo del json (ver PlayerRenderers), cada uno con su propio modelo y su propio animatable.
 * El tipo genérico R es el "truco" que exige GeckoLib 5: el estado de render tiene que ser a la vez
 * un LivingEntityRenderState y un GeoRenderState.
 */
public class PlayerGeoRenderer<R extends LivingEntityRenderState & GeoRenderState>
        extends GeoReplacedEntityRenderer<PlayerGeoAnimatable, Player, R> {

    /** Último objeto Player visto para cada id de entidad. Sirve para detectar respawns (mismo id, objeto nuevo). */
    private final Map<Integer, WeakReference<Player>> seenPlayers = new HashMap<>();

    public PlayerGeoRenderer(EntityRendererProvider.Context context, ModelConfig.Entry entry) {
        super(context, new PlayerGeoModel(entry), new PlayerGeoAnimatable(entry.animation()));

        addRenderLayer(new PlayerHandItemsLayer<>(this));
        addRenderLayer(new PlayerArmorLayer<>(this, context));
    }

    /**
     * Identificador con el que GeckoLib guarda el estado de las animaciones de cada jugador.
     * Por defecto es el id de la entidad, y al reaparecer el jugador nuevo conserva el mismo id, así que heredaba los
     * controladores viejos (con el tiempo y el estado de antes de morir). Acá se le suma la identidad del objeto, así
     * cada respawn arranca con controladores nuevos.
     */
    @Override
    public long getInstanceId(PlayerGeoAnimatable animatable, Player player) {
        return ((long) player.getId() << 32) | (System.identityHashCode(player) & 0xFFFFFFFFL);
    }

    /**
     * Captura datos del jugador que las animaciones necesitan: arco, escudo, si está montado y si está nadando.
     * Después del cuadro no se vuelve a leer la entidad, todo queda guardado en el estado de render.
     */
    @Override
    public void addRenderData(PlayerGeoAnimatable animatable, Player player, R renderState) {
        // Aviso en el log cuando aparece un objeto jugador nuevo con un id ya conocido (respawn o cambio de dimensión)
        WeakReference<Player> seen = this.seenPlayers.get(player.getId());

        if (seen == null || seen.get() != player) {
            if (seen != null && PlayerGeoAnimatable.DEBUG_ANIMATIONS) {
                GeckoLibConstants.LOGGER.info("[PlayerRender] jugador nuevo con el mismo id {} (respawn o cambio de dimensión)", player.getId());
            }
            this.seenPlayers.put(player.getId(), new WeakReference<>(player));
        }

        // Mano (derecha/izquierda) que sostiene el objeto que se está usando. Tiene en cuenta si es zurdo.
        boolean usingItem = player.isUsingItem();
        boolean itemInRightHand = false;

        if (usingItem) {
            HumanoidArm usedArm = player.getUsedItemHand() == InteractionHand.MAIN_HAND
                    ? player.getMainArm()
                    : player.getMainArm().getOpposite();

            itemInRightHand = usedArm == HumanoidArm.RIGHT;
        }

        boolean usingBow = usingItem && player.getUseItem().getItem() instanceof BowItem;
        boolean blocking = player.isBlocking();

        renderState.addGeckolibData(PlayerDataTickets.BOW_IN_RIGHT_HAND, usingBow && itemInRightHand);
        renderState.addGeckolibData(PlayerDataTickets.BOW_IN_LEFT_HAND, usingBow && !itemInRightHand);
        renderState.addGeckolibData(PlayerDataTickets.SHIELD_IN_RIGHT_HAND, blocking && itemInRightHand);
        renderState.addGeckolibData(PlayerDataTickets.SHIELD_IN_LEFT_HAND, blocking && !itemInRightHand);

        renderState.addGeckolibData(PlayerDataTickets.RIDING, player.isPassenger());
        renderState.addGeckolibData(PlayerDataTickets.SWIMMING, player.isSwimming());

        // Skin del jugador (la misma que usa vanilla: Mojang, SkinsRestorer, etc.)
        if (player instanceof AbstractClientPlayer clientPlayer) {
            renderState.addGeckolibData(PlayerDataTickets.SKIN, clientPlayer.getSkin().texture());
        }
    }
}