package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.FancyFakePlayerName;
import com.haidan.carpetdan.SuggestionText;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Scoped compatibility fixes for Carpet's {@code /player <name> ...} command.
 *
 * <p>The name argument is changed from {@code word()} to {@code string()} so quoted Unicode
 * names parse. {@code spawn} and {@code cantSpawn} read the same argument through
 * {@link ModifyExpressionValue}, and the single {@code .suggests(...)} call gets a provider
 * wrapper that quotes only player-name suggestions. No other command's argument type or
 * suggestion provider is touched.</p>
 */
@Mixin(targets = "carpet.commands.PlayerCommand")
public class PlayerCommandMixin {
    @ModifyExpressionValue(
            method = "register",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/brigadier/arguments/StringArgumentType;word()Lcom/mojang/brigadier/arguments/StringArgumentType;"
            )
    )
    private static StringArgumentType dan$allowUnicodePlayerNames(StringArgumentType original) {
        return StringArgumentType.string();
    }

    @ModifyArg(
            method = "register",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/brigadier/builder/RequiredArgumentBuilder;suggests(Lcom/mojang/brigadier/suggestion/SuggestionProvider;)Lcom/mojang/brigadier/builder/RequiredArgumentBuilder;"
            ),
            index = 0
    )
    private static SuggestionProvider<CommandSourceStack> dan$quotePlayerNameSuggestions(
            SuggestionProvider<CommandSourceStack> original) {
        return SuggestionText.quotingNameProvider(original);
    }

    /**
     * fancyFakePlayerName: the name used by /player &lt;name&gt; spawn is the same final name in
     * the validation path and the actual spawn path.
     */
    @ModifyExpressionValue(
            method = "spawn",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/brigadier/arguments/StringArgumentType;getString(Lcom/mojang/brigadier/context/CommandContext;Ljava/lang/String;)Ljava/lang/String;"
            )
    )
    private static String dan$fancySpawnName(String original) {
        return FancyFakePlayerName.spawnName(original);
    }

    @ModifyExpressionValue(
            method = "cantSpawn",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/brigadier/arguments/StringArgumentType;getString(Lcom/mojang/brigadier/context/CommandContext;Ljava/lang/String;)Ljava/lang/String;"
            )
    )
    private static String dan$fancyCantSpawnName(String original) {
        return FancyFakePlayerName.spawnName(original);
    }

    @Inject(method = "cantSpawn", at = @At("HEAD"), cancellable = true)
    private static void dan$validateSpawnName(CommandContext<CommandSourceStack> context,
                                               CallbackInfoReturnable<Boolean> cir) {
        String rawName;
        try {
            rawName = StringArgumentType.getString(context, "player");
        } catch (IllegalArgumentException ignored) {
            return;
        }
        String error = FancyFakePlayerName.spawnError(context.getSource().getServer(), rawName);
        if (error != null) {
            context.getSource().sendFailure(Component.literal(error));
            // cantSpawn returns true when spawning is not allowed; spawn calls it before doing
            // any work, so both paths agree on the final name and the validation result.
            cir.setReturnValue(true);
        }
    }
}
