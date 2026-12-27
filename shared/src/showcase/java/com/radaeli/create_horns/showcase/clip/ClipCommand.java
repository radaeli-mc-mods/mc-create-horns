package com.radaeli.create_horns.showcase.clip;

import java.util.List;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

/** {@code /showcase} where there are only clips: {@code play <clip>}, {@code release [scene]}, {@code list} and {@code stop}. */
public final class ClipCommand {
    private ClipCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, List<Clip> clips) {
        dispatcher.register(Commands.literal("showcase").requires(source -> source.hasPermission(2))
                .then(Commands.literal("play").then(Commands.argument("sceneId", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(clips.stream().map(Clip::id), builder))
                        .executes(ctx -> play(ctx, Clips.byId(clips, StringArgumentType.getString(ctx, "sceneId")).stream().toList()))))
                .then(Commands.literal("release")
                        .executes(ctx -> play(ctx, clips))
                        .then(Commands.argument("scene", IntegerArgumentType.integer(1, 9)).executes(ctx -> play(ctx, clips.stream()
                                .filter(clip -> clip.scene() == IntegerArgumentType.getInteger(ctx, "scene")).toList()))))
                .then(Commands.literal("list").executes(ctx -> {
                    for (Clip clip : clips) ctx.getSource().sendSuccess(() -> describe(clip), false);
                    return clips.size();
                }))
                .then(Commands.literal("stop").executes(ctx -> {
                    stop();
                    return 1;
                })));
    }

    public static Component describe(Clip clip) {
        return Component.literal("[Showcase] " + clip.id() + " (scene " + clip.scene() + "): " + clip.title());
    }

    public static int play(CommandContext<CommandSourceStack> ctx, List<Clip> clips) {
        if (clips.isEmpty()) {
            ctx.getSource().sendFailure(Component.literal("[Showcase] There is no such clip here. See /showcase list."));
            return 0;
        }
        if (ctx.getSource().getServer().isDedicatedServer()) {
            ctx.getSource().sendFailure(Component.literal("[Showcase] Clips only play in a world of one player."));
            return 0;
        }
        Minecraft.getInstance().execute(() -> ClipDirector.play(clips));
        return clips.size();
    }

    public static void stop() {
        Minecraft.getInstance().execute(ClipDirector::stop);
    }
}
