package com.warasugitewara.samuraitpa;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.slf4j.Logger;

public final class TpaCommands {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String PLAYER = "player";

    private TpaCommands() {
    }

    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();

        d.register(Commands.literal("tpa")
                .requires(TpaCommands::canUse)
                .then(Commands.argument(PLAYER, EntityArgument.player())
                        .executes(ctx -> TpaManager.request(ctx.getSource().getPlayerOrException(),
                                EntityArgument.getPlayer(ctx, PLAYER), TpaManager.Type.TPA))));

        d.register(Commands.literal("tpahere")
                .requires(TpaCommands::canUse)
                .then(Commands.argument(PLAYER, EntityArgument.player())
                        .executes(ctx -> TpaManager.request(ctx.getSource().getPlayerOrException(),
                                EntityArgument.getPlayer(ctx, PLAYER), TpaManager.Type.TPAHERE))));

        d.register(Commands.literal("tpaccept")
                .requires(TpaCommands::canUse)
                .executes(ctx -> TpaManager.accept(ctx.getSource().getPlayerOrException(), null))
                .then(Commands.argument(PLAYER, EntityArgument.player())
                        .executes(ctx -> TpaManager.accept(ctx.getSource().getPlayerOrException(),
                                EntityArgument.getPlayer(ctx, PLAYER)))));

        d.register(Commands.literal("tpdeny")
                .requires(TpaCommands::canUse)
                .executes(ctx -> TpaManager.deny(ctx.getSource().getPlayerOrException(), null))
                .then(Commands.argument(PLAYER, EntityArgument.player())
                        .executes(ctx -> TpaManager.deny(ctx.getSource().getPlayerOrException(),
                                EntityArgument.getPlayer(ctx, PLAYER)))));

        d.register(Commands.literal("tpacancel")
                .requires(TpaCommands::canUse)
                .executes(ctx -> TpaManager.cancel(ctx.getSource().getPlayerOrException())));

        LOGGER.info("SamuraiTPA commands registered: /tpa /tpahere /tpaccept /tpdeny /tpacancel");
    }

    /** 権限レベル 0、プレイヤーのみ。 */
    private static boolean canUse(CommandSourceStack source) {
        return source.hasPermission(0) && source.isPlayer();
    }
}
