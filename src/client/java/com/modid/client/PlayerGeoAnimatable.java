package com.modid.client;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import software.bernie.geckolib.GeckoLibConstants;
import software.bernie.geckolib.animatable.GeoReplacedEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animatable.processing.AnimationController;
import software.bernie.geckolib.animatable.processing.AnimationTest;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Objeto "animatable" que GeckoLib usa para animar a los jugadores.
 * GeckoLib 5 NO permite usar la entidad directamente, por eso existe este objeto aparte.
 * Hay UNO por cada modelo del json (cada uno conoce el archivo de animación de su modelo), y todos
 * comparten los mismos nombres de animación.
 *
 * Nombres de animación que se buscan en el .animation.json de cada modelo:
 *
 *   Controlador "movement" (cuerpo entero, se reproduce una sola):
 *     ride                      montado en una entidad (le gana a todo)
 *     swim, swim_idle           nadando (en movimiento / quieto)
 *     crawl, crawl_idle         gateando bajo una trampilla o en un hueco de 1 bloque (si faltan, se usa swim)
 *     sneak, sneak_walk         agachado (quieto / caminando)
 *     run, walk, idle           en el suelo
 *
 *   Controlador "intro" (se superpone al movimiento, se reproduce UNA sola vez cada vez que se entra en el estado):
 *     ride_start, swim_start, crawl_start, sneak_start   transición desde la pose normal hacia la pose del estado.
 *                                           En el .json tienen que tener loop: false (sin hold_on_last_frame).
 *
 *   Controlador "action" (se superpone):
 *     mine                      mientras el jugador golpea/mina
 *
 *   Controlador "item_use" (se superpone, pensado para los brazos; arranca desde el principio cada vez que se usa):
 *     bow_right, bow_left       tensando un arco con la mano derecha / izquierda
 *     block_right, block_left   cubriéndose con un escudo en la mano derecha / izquierda
 *
 * El tipo de loop sale de cada animación en el .json (true = repetir, hold_on_last_frame = mantener la pose final).
 * Las que no existan se reemplazan por la más parecida (ver FALLBACKS) o se ignoran.
 */
public class PlayerGeoAnimatable implements GeoReplacedEntity {
    /** Si falta una animación, se prueba con la siguiente de esta cadena. */
    private static final Map<String, String> FALLBACKS = Map.of(
            "sneak_walk", "sneak",
            "sneak", "idle",
            "run", "walk",
            "walk", "idle",
            "swim_idle", "swim",
            "swim", "walk",
            "crawl_idle", "crawl",
            "crawl", "swim",
            "ride", "idle"
    );

    /** Si está en true, escribe en el log cada vez que cambia la animación de un controlador. Ponelo en false al terminar de probar. */
    static final boolean DEBUG_ANIMATIONS = true;

    private static final Map<String, RawAnimation> PLAYS = new HashMap<>();

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    /** Archivo .animation.json del modelo al que pertenece este animatable. */
    private final ResourceLocation animationFile;

    public PlayerGeoAnimatable(ResourceLocation animationFile) {
        this.animationFile = animationFile;
    }

    /** true si el archivo de animación de este modelo tiene una animación con ese nombre. */
    private boolean hasAnimation(String name) {
        return PlayerGeoModel.hasAnimation(this.animationFile, name);
    }

    @Override
    public EntityType<?> getReplacingEntityType() {
        return EntityType.PLAYER;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Orden importa: los que se registran después pisan a los anteriores en los huesos que ambos animan.
        controllers.add(new AnimationController<PlayerGeoAnimatable>("movement", 4, new MovementHandler()::handle));
        // La intro va después de "movement" (le gana en los huesos que anima) pero antes de "action" e "item_use"
        // (así un arco o un golpe siguen mandando sobre los brazos durante la transición).
        // Esto se llama una vez por jugador, así que cada jugador tiene su propio TransitionHandler.
        controllers.add(new AnimationController<PlayerGeoAnimatable>("intro", 0,
                new TransitionHandler(this::introName)::handle));
        // Transición 0: con una transición de varios ticks, el golpe (que dura ~6 ticks) arrancaba tarde y se cortaba.
        controllers.add(new AnimationController<PlayerGeoAnimatable>("action", 0,
                new TransitionHandler(this::actionName)::handle));
        controllers.add(new AnimationController<PlayerGeoAnimatable>("item_use", 3,
                new TransitionHandler(this::itemUseName)::handle));
    }

    /** Nombre de la animación de movimiento que corresponde ahora (ya con los reemplazos aplicados), o null si no hay ninguna. */
    private String movementName(AnimationTest<PlayerGeoAnimatable> test) {
        boolean moving = test.isMoving();
        boolean sprinting = test.getDataOrDefault(DataTickets.SPRINTING, false);
        boolean crouching = test.getDataOrDefault(DataTickets.ENTITY_POSE, Pose.STANDING) == Pose.CROUCHING;
        boolean riding = test.getDataOrDefault(PlayerDataTickets.RIDING, false);
        boolean swimming = test.getDataOrDefault(PlayerDataTickets.SWIMMING, false);
        // Pose de nado fuera del agua = gateando (bajo una trampilla o en un hueco de 1 bloque de alto)
        boolean crawling = !swimming && test.getDataOrDefault(DataTickets.ENTITY_POSE, Pose.STANDING) == Pose.SWIMMING;

        String name;
        if (riding) {
            name = "ride";
        } else if (swimming) {
            name = moving ? "swim" : "swim_idle";
        } else if (crawling) {
            name = moving ? "crawl" : "crawl_idle";
        } else if (crouching) {
            name = moving ? "sneak_walk" : "sneak";
        } else if (moving && sprinting) {
            name = "run";
        } else if (moving) {
            name = "walk";
        } else {
            name = "idle";
        }

        // Si esa animación no existe todavía, bajamos por la cadena de reemplazos
        while (name != null && !hasAnimation(name)) {
            name = FALLBACKS.get(name);
        }
        return name;
    }

    /**
     * Nombre de la animación de transición hacia el estado actual, o null si no corresponde ninguna.
     * Misma prioridad que en "movement": montado > nadando > gateando > agachado.
     */
    private String introName(AnimationTest<PlayerGeoAnimatable> test) {
        boolean riding = test.getDataOrDefault(PlayerDataTickets.RIDING, false);
        boolean swimming = test.getDataOrDefault(PlayerDataTickets.SWIMMING, false);
        boolean crouching = test.getDataOrDefault(DataTickets.ENTITY_POSE, Pose.STANDING) == Pose.CROUCHING;
        boolean crawling = !swimming && test.getDataOrDefault(DataTickets.ENTITY_POSE, Pose.STANDING) == Pose.SWIMMING;

        if (riding) {
            return "ride_start";
        }
        if (swimming) {
            return "swim_start";
        }
        if (crawling) {
            // Si no hiciste crawl_start, se usa la intro del nado
            return hasAnimation("crawl_start") ? "crawl_start" : "swim_start";
        }
        if (crouching) {
            return "sneak_start";
        }
        return null;
    }

    /** Nombre de la animación de uso de objeto (arco o escudo), o null si no se está usando ninguno. */
    private String itemUseName(AnimationTest<PlayerGeoAnimatable> test) {
        if (test.getDataOrDefault(PlayerDataTickets.BOW_IN_RIGHT_HAND, false)) {
            return "bow_right";
        }
        if (test.getDataOrDefault(PlayerDataTickets.BOW_IN_LEFT_HAND, false)) {
            return "bow_left";
        }
        if (test.getDataOrDefault(PlayerDataTickets.SHIELD_IN_RIGHT_HAND, false)) {
            return "block_right";
        }
        if (test.getDataOrDefault(PlayerDataTickets.SHIELD_IN_LEFT_HAND, false)) {
            return "block_left";
        }
        return null;
    }

    /** Nombre de la animación de acción: "mine" mientras el jugador mueve el brazo (golpear, picar, colocar bloques). */
    private String actionName(AnimationTest<PlayerGeoAnimatable> test) {
        return test.getDataOrDefault(DataTickets.SWINGING_ARM, false) ? "mine" : null;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    /**
     * Handler del controlador "movement". Es uno por jugador, y sirve para registrar en el log cuándo cambia la animación.
     */
    private final class MovementHandler {
        private String lastName;

        private PlayState handle(AnimationTest<PlayerGeoAnimatable> test) {
            String name = movementName(test);

            if (name == null) {
                this.lastName = null;
                return PlayState.STOP;
            }

            if (DEBUG_ANIMATIONS && !name.equals(this.lastName)) {
                GeckoLibConstants.LOGGER.info("[PlayerRender] movement -> {} (moving={}, pose={})", name, test.isMoving(),
                        test.getDataOrDefault(DataTickets.ENTITY_POSE, Pose.STANDING));
            }

            this.lastName = name;
            return test.setAndContinue(PLAYS.computeIfAbsent(name, n -> RawAnimation.begin().thenPlay(n)));
        }
    }

    /**
     * Handler para animaciones que tienen que arrancar DESDE EL PRINCIPIO cada vez que se entra en su estado
     * (las transiciones y el uso de objetos).
     *
     * Por qué hace falta: si una animación de una sola pasada ya terminó, GeckoLib no la reinicia al volver a pedirla
     * (es la misma que ya tiene guardada), así que quedaba en el último cuadro. Acá se recuerda cuál fue la
     * animación anterior de ESTE jugador y, cuando cambia, se fuerza el reinicio.
     */
    private final class TransitionHandler {
        private final Function<AnimationTest<PlayerGeoAnimatable>, String> nameSupplier;
        private String lastName;

        private TransitionHandler(Function<AnimationTest<PlayerGeoAnimatable>, String> nameSupplier) {
            this.nameSupplier = nameSupplier;
        }

        private PlayState handle(AnimationTest<PlayerGeoAnimatable> test) {
            String name = this.nameSupplier.apply(test);

            if (name == null || !hasAnimation(name)) {
                this.lastName = null;
                return PlayState.STOP;
            }

            if (!name.equals(this.lastName)) {
                if (DEBUG_ANIMATIONS) {
                    GeckoLibConstants.LOGGER.info("[PlayerRender] transición/uso -> {}", name);
                }
                test.controller().forceAnimationReset();
                this.lastName = name;
            }

            return test.setAndContinue(PLAYS.computeIfAbsent(name, n -> RawAnimation.begin().thenPlay(n)));
        }
    }
}