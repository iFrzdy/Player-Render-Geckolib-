package com.modid.client;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.dataticket.DataTicket;

/**
 * Datos propios que capturamos del jugador en cada cuadro para que las animaciones puedan usarlos.
 */
public final class PlayerDataTickets {
    /** El jugador está tensando un arco y lo sostiene con la mano derecha. */
    public static final DataTicket<Boolean> BOW_IN_RIGHT_HAND =
            DataTicket.create("player_render_bow_right", Boolean.class);

    /** El jugador está tensando un arco y lo sostiene con la mano izquierda. */
    public static final DataTicket<Boolean> BOW_IN_LEFT_HAND =
            DataTicket.create("player_render_bow_left", Boolean.class);

    /** El jugador se está cubriendo con un escudo que sostiene en la mano derecha. */
    public static final DataTicket<Boolean> SHIELD_IN_RIGHT_HAND =
            DataTicket.create("player_render_shield_right", Boolean.class);

    /** El jugador se está cubriendo con un escudo que sostiene en la mano izquierda. */
    public static final DataTicket<Boolean> SHIELD_IN_LEFT_HAND =
            DataTicket.create("player_render_shield_left", Boolean.class);

    /** El jugador está montado en otra entidad (caballo, bote, etc.). */
    public static final DataTicket<Boolean> RIDING =
            DataTicket.create("player_render_riding", Boolean.class);

    /** El jugador está nadando (sprint en el agua). */
    public static final DataTicket<Boolean> SWIMMING =
            DataTicket.create("player_render_swimming", Boolean.class);

    /** Textura de la skin del jugador que se está dibujando (la misma que usa vanilla). */
    public static final DataTicket<ResourceLocation> SKIN =
            DataTicket.create("player_render_skin", ResourceLocation.class);

    private PlayerDataTickets() {
    }
}