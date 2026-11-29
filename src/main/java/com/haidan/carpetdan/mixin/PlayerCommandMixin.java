package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Carpet parses the fake player name with {@link StringArgumentType#word()}, which only accepts
 * {@code [a-zA-Z0-9_]}. Swap it for {@link StringArgumentType#string()} so Unicode names such as
 * {@code 测试} can be used in {@code /player <name> spawn} and the other player subcommands.
 *
 * <p>The replacement is still a vanilla Brigadier argument type ({@code brigadier:string} with
 * {@code quotable_phrase}), so vanilla clients receive a command tree they already understand.</p>
 *
 * <p>Whether Unicode names are actually allowed is enforced by {@link PlayerChineseNameGateMixin}
 * at execution time, so the {@code botChineseName} rule can be toggled without a restart.</p>
 */
@Mixin(targets = "carpet.commands.PlayerCommand")
public class PlayerCommandMixin {
    private static final Logger LOGGER = LoggerFactory.getLogger("carpet-dan-addition/PlayerCommandMixin");

    @Redirect(
            method = "register",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/brigadier/arguments/StringArgumentType;word()Lcom/mojang/brigadier/arguments/StringArgumentType;"
            )
    )
    private static StringArgumentType dan$allowUnicodePlayerNames() {
        LOGGER.info("swapped /player name argument from word() to string() for Unicode names");
        return StringArgumentType.string();
    }

    /**
     * fancyFakePlayerName: append "_&lt;team&gt;" to the name used by /player &lt;name&gt; spawn.
     *
     * <p>Behaviour ported from Carpet AMS Addition (fancyFakePlayerName); this is a fresh
     * implementation using a plain redirect instead of MixinExtras.</p>
     */
    @Redirect(
            method = "spawn",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/brigadier/arguments/StringArgumentType;getString(Lcom/mojang/brigadier/context/CommandContext;Ljava/lang/String;)Ljava/lang/String;"
            )
    )
    private static String dan$fancySpawnName(CommandContext<?> context, String name) {
        return dan$fancyName(context, name);
    }

    @Redirect(
            method = "cantSpawn",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/brigadier/arguments/StringArgumentType;getString(Lcom/mojang/brigadier/context/CommandContext;Ljava/lang/String;)Ljava/lang/String;"
            )
    )
    private static String dan$fancyCantSpawnName(CommandContext<?> context, String name) {
        return dan$fancyName(context, name);
    }

    private static String dan$fancyName(CommandContext<?> context, String name) {
        String value = StringArgumentType.getString(context, name);
        if (!"player".equals(name) || !CarpetDanSettings.fancyFakePlayerNameEnabled()) {
            return value;
        }
        return value + "_" + CarpetDanSettings.fancyFakePlayerTeamName();
    }
}
