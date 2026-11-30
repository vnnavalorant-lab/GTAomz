package com.example.onesie.morph;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * /morph &lt;omz|crystal|lily|roxy&gt; [jogadores]   e   /unmorph [jogadores]
 * Em si mesmo qualquer jogador pode usar; em outros jogadores só quem tem permissão 2 (op/cheats).
 */
public final class MorphCommand {
    private MorphCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("morph")
                .then(Commands.argument("entidade", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(MorphIds.ALL, builder))
                        .executes(ctx -> morph(ctx.getSource(),
                                List.of(ctx.getSource().getPlayerOrException()),
                                StringArgumentType.getString(ctx, "entidade")))
                        .then(Commands.argument("alvos", EntityArgument.players())
                                .requires(src -> src.hasPermission(2))
                                .executes(ctx -> morph(ctx.getSource(),
                                        EntityArgument.getPlayers(ctx, "alvos"),
                                        StringArgumentType.getString(ctx, "entidade"))))));

        dispatcher.register(Commands.literal("unmorph")
                .executes(ctx -> morph(ctx.getSource(), List.of(ctx.getSource().getPlayerOrException()), ""))
                .then(Commands.argument("alvos", EntityArgument.players())
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> morph(ctx.getSource(), EntityArgument.getPlayers(ctx, "alvos"), ""))));
    }

    private static int morph(CommandSourceStack source, Collection<ServerPlayer> targets, String rawId) {
        final String id = rawId.toLowerCase(Locale.ROOT);
        if (!id.isEmpty() && !MorphIds.ALL.contains(id)) {
            source.sendFailure(Component.literal("Entidade desconhecida: " + id + ". Use: " + String.join(", ", MorphIds.ALL)));
            return 0;
        }
        for (ServerPlayer player : targets) MorphManager.set(player, id);
        final int n = targets.size();
        source.sendSuccess(() -> Component.literal(id.isEmpty()
                ? "Morph removido de " + n + " jogador(es)."
                : "Morph " + id + " aplicado a " + n + " jogador(es)."), true);
        return n;
    }
}
