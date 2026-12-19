package com.haidan.carpetdan;

import carpet.patches.EntityPlayerMPFake;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;
import java.util.function.Consumer;

public final class StatsCommand {
    private StatsCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        if (dispatcher.getRoot().getChild("stats") != null) {
            CarpetDanAddition.LOGGER.warn("Another mod already registered /stats, skipping commandStats");
            return;
        }
        var root = Commands.literal("stats").executes(ctx -> run(ctx, StatsPanel::toggle))
                .then(Commands.literal("on").executes(ctx -> run(ctx, panel -> panel.show(StatsPanel.Page.OVERVIEW))))
                .then(Commands.literal("off").executes(ctx -> run(ctx, StatsPanel::hide)))
                .then(Commands.literal("refresh").executes(ctx -> run(ctx, StatsPanel::refresh)))
                .then(Commands.literal("name")
                        .executes(ctx -> run(ctx, panel -> panel.rename("")))
                        .then(Commands.argument("title", StringArgumentType.greedyString()).executes(ctx -> {
                            String title = StringArgumentType.getString(ctx, "title").strip();
                            if (title.codePointCount(0, title.length()) > 48 ||
                                    title.codePoints().anyMatch(c -> Character.isISOControl(c) || c == 0xA7)) {
                                ctx.getSource().sendFailure(Component.literal("Use up to 48 plain characters."));
                                return 0;
                            }
                            return run(ctx, panel -> panel.rename(title));
                        })))
                .then(roll());
        for (StatsPanel.Page page : StatsPanel.Page.values()) {
            root.then(Commands.literal(page.name().toLowerCase(Locale.ROOT))
                    .executes(ctx -> run(ctx, panel -> panel.show(page))));
        }
        dispatcher.register(root);
        if (dispatcher.getRoot().getChild("states") == null) {
            dispatcher.register(Commands.literal("states").then(roll()));
        }
    }

    private static LiteralArgumentBuilder<CommandSourceStack> roll() {
        return Commands.literal("roll")
                .executes(ctx -> run(ctx, panel -> panel.roll(6000)))
                .then(Commands.literal("off").executes(ctx -> run(ctx, panel -> panel.roll(0))))
                .then(Commands.argument("gametick", IntegerArgumentType.integer(1))
                        .executes(ctx -> run(ctx, panel -> panel.roll(IntegerArgumentType.getInteger(ctx, "gametick")))));
    }

    private static int run(CommandContext<CommandSourceStack> ctx, Consumer<StatsPanel> action)
            throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        if (!CarpetDanSettings.commandStats || player instanceof EntityPlayerMPFake) {
            ctx.getSource().sendFailure(Component.literal("Requires /carpet commandStats true and a real player."));
            return 0;
        }
        StatsPanel panel = StatsPanel.of(player);
        action.accept(panel);
        panel.update(player, false);
        return 1;
    }
}
