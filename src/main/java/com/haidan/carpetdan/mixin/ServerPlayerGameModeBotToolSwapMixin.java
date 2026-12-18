package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.BotToolSwapHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps the bot tool-swap scope around the complete server item-use call, after
 * vanilla's {@code ItemStack.use/useOn} component side effects (use_remainder,
 * use_cooldown, conversions) and before the outer final hand write-back.
 */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeBotToolSwapMixin {
    @WrapOperation(
            method = "useItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;use(Lnet/minecraft/world/level/Level;"
                            + "Lnet/minecraft/world/entity/player/Player;"
                            + "Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult dan$useWithBotToolSwap(ItemStack stack, Level level, Player player,
                                                     InteractionHand hand,
                                                     Operation<InteractionResult> original) {
        BotToolSwapHelper.UseScope scope = BotToolSwapHelper.beginUseIfEligible(level, player, hand, stack);
        if (scope == null) {
            return original.call(stack, level, player, hand);
        }
        InteractionResult result;
        try {
            result = original.call(stack, level, player, hand);
        } finally {
            BotToolSwapHelper.endUse(scope);
        }
        return BotToolSwapHelper.completeUseResult(scope, result);
    }

    @WrapOperation(
            method = "useItemOn",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;useOn("
                            + "Lnet/minecraft/world/item/context/UseOnContext;)"
                            + "Lnet/minecraft/world/InteractionResult;",
                    ordinal = 0))
    private InteractionResult dan$useOnCreativeWithBotToolSwap(ItemStack stack, UseOnContext context,
                                                               Operation<InteractionResult> original) {
        return this.dan$useOnWithBotToolSwap(stack, context, original);
    }

    @WrapOperation(
            method = "useItemOn",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;useOn("
                            + "Lnet/minecraft/world/item/context/UseOnContext;)"
                            + "Lnet/minecraft/world/InteractionResult;",
                    ordinal = 1))
    private InteractionResult dan$useOnSurvivalWithBotToolSwap(ItemStack stack, UseOnContext context,
                                                               Operation<InteractionResult> original) {
        return this.dan$useOnWithBotToolSwap(stack, context, original);
    }

    private InteractionResult dan$useOnWithBotToolSwap(ItemStack stack, UseOnContext context,
                                                       Operation<InteractionResult> original) {
        if (context.getItemInHand() != stack) {
            return original.call(stack, context);
        }
        Player player = context.getPlayer();
        if (player == null) {
            return original.call(stack, context);
        }
        BotToolSwapHelper.UseScope scope = BotToolSwapHelper.beginUseIfEligible(
                context.getLevel(), player, context.getHand(), stack);
        if (scope == null) {
            return original.call(stack, context);
        }
        InteractionResult result;
        try {
            result = original.call(stack, context);
        } finally {
            BotToolSwapHelper.endUse(scope);
        }
        return BotToolSwapHelper.completeUseResult(scope, result);
    }
}
