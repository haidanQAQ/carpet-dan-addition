package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.BotToolSwapHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Wraps vanilla {@code finishUsingItem}/{@code releaseUsing} for bots. The swap is
 * decided only after those methods have applied their use_remainder/use_cooldown
 * component side effects and any inner hand write-back.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityBotToolSwapMixin {
    @WrapOperation(
            method = "completeUsingItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;finishUsingItem("
                            + "Lnet/minecraft/world/level/Level;"
                            + "Lnet/minecraft/world/entity/LivingEntity;)"
                            + "Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack dan$finishUsingWithBotToolSwap(ItemStack stack, Level level, LivingEntity entity,
                                                      Operation<ItemStack> original) {
        BotToolSwapHelper.UseScope scope = BotToolSwapHelper.beginFinishUseIfEligible(level, entity, stack);
        if (scope == null) {
            return original.call(stack, level, entity);
        }
        ItemStack result;
        try {
            result = original.call(stack, level, entity);
        } finally {
            BotToolSwapHelper.endUse(scope);
        }
        return BotToolSwapHelper.completeFinishUse(scope, result);
    }

    @WrapOperation(
            method = "releaseUsingItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;releaseUsing("
                            + "Lnet/minecraft/world/level/Level;"
                            + "Lnet/minecraft/world/entity/LivingEntity;I)V"))
    private void dan$releaseUsingWithBotToolSwap(ItemStack stack, Level level, LivingEntity entity,
                                                 int remainingTime, Operation<Void> original) {
        BotToolSwapHelper.UseScope scope = BotToolSwapHelper.beginReleaseUsingIfEligible(level, entity, stack);
        if (scope == null) {
            original.call(stack, level, entity, remainingTime);
            return;
        }
        try {
            original.call(stack, level, entity, remainingTime);
        } finally {
            BotToolSwapHelper.endUse(scope);
        }
        BotToolSwapHelper.completeReleaseUsing(scope);
    }
}
