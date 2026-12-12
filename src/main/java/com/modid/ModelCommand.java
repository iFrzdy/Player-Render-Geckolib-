package com.modid;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.Collection;
import java.util.Set;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * /model <jugadores> <modelo>   cambia el modelo de uno o varios jugadores (acepta @a, @p, nombres, etc.)
 * /model list                   muestra los modelos disponibles
 *
 * Los nombres salen de player-render/models.json del servidor, y se sugieren al escribir.
 * Solo operadores (nivel 2). Para dejarlo abierto a todos, cambiá el hasPermission(2) de abajo.
 */
public final class ModelCommand {
    private ModelCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext buildContext,
                                Commands.CommandSelection environment) {
        dispatcher.register(Commands.literal("model")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("list")
                        .executes(ModelCommand::list))
                .then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("model", StringArgumentType.word())
                                .suggests((context, builder) ->
                                        SharedSuggestionProvider.suggest(ModelConfig.load().keySet(), builder))
                                .executes(ModelCommand::set))));
    }

    private static int list(CommandContext<CommandSourceStack> context) {
        Set<String> names = ModelConfig.load().keySet();
        context.getSource().sendSuccess(() -> Component.literal("Modelos disponibles: " + String.join(", ", names)), false);
        return names.size();
    }

    private static int set(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        String name = StringArgumentType.getString(context, "model");

        if (!ModelConfig.load().containsKey(name)) {
            context.getSource().sendFailure(Component.literal("No existe el modelo '" + name + "'. Usá /model list para ver los disponibles."));
            return 0;
        }

        MinecraftServer server = context.getSource().getServer();

        for (ServerPlayer player : targets) {
            ServerModelAssignments.set(server, player.getUUID(), name);
        }

        int count = targets.size();
        context.getSource().sendSuccess(() -> Component.literal("Modelo '" + name + "' aplicado a " + count + " jugador(es)."), true);
        return count;
    }
}