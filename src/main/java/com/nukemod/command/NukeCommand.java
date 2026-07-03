package com.nukemod.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.nukemod.registry.ModItems;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

import java.util.Collection;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public class NukeCommand {
    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(literal("nuke")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .then(literal("give")
                                .executes(NukeCommand::giveSelf)
                                .then(argument("targets", EntityArgumentType.players())
                                        .executes(NukeCommand::giveTargets)
                                        .then(argument("count", IntegerArgumentType.integer(1, 64))
                                                .executes(NukeCommand::giveTargetsWithCount))))));
    }

    private static int giveSelf(CommandContext<ServerCommandSource> ctx) {
        PlayerEntity player = ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendError(Text.literal("This command must be run by a player, or use /nuke give <targets>."));
            return 0;
        }
        giveRadio(player, 1);
        ctx.getSource().sendFeedback(() -> Text.literal("Gave 1 Nuke Radio to " + player.getName().getString()), true);
        return 1;
    }

    private static int giveTargets(CommandContext<ServerCommandSource> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        Collection<net.minecraft.server.network.ServerPlayerEntity> targets =
                EntityArgumentType.getPlayers(ctx, "targets");
        for (PlayerEntity player : targets) {
            giveRadio(player, 1);
        }
        ctx.getSource().sendFeedback(() -> Text.literal("Gave Nuke Radio to " + targets.size() + " player(s)"), true);
        return targets.size();
    }

    private static int giveTargetsWithCount(CommandContext<ServerCommandSource> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        Collection<net.minecraft.server.network.ServerPlayerEntity> targets =
                EntityArgumentType.getPlayers(ctx, "targets");
        int count = IntegerArgumentType.getInteger(ctx, "count");
        for (PlayerEntity player : targets) {
            giveRadio(player, count);
        }
        ctx.getSource().sendFeedback(() -> Text.literal("Gave " + count + "x Nuke Radio to " + targets.size() + " player(s)"), true);
        return targets.size();
    }

    private static void giveRadio(PlayerEntity player, int count) {
        ItemStack stack = new ItemStack(ModItems.NUKE_RADIO, count);
        if (!player.giveItemStack(stack)) {
            player.dropItem(stack, false);
        }
    }
}
