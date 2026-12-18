package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.BotToolSwapHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Defers a bot's melee durability swap until {@code itemAttackInteraction} has
 * completed its vanilla post-hit cleanup, including the main/off-hand clearing
 * branch. Swapping inside {@code postHurtEnemy} would make the old ItemStack
 * reference differ from the new main-hand stack and could clear the off-hand.
 */
@Mixin(Player.class)
public abstract class PlayerBotToolSwapMixin {
    @WrapOperation(
            method = "attack",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;itemAttackInteraction("
                            + "Lnet/minecraft/world/entity/Entity;"
                            + "Lnet/minecraft/world/item/ItemStack;"
                            + "Lnet/minecraft/world/damagesource/DamageSource;Z)V"))
    private void dan$attackWithBotToolSwap(Player player, Entity entity, ItemStack attackingItemStack,
                                           DamageSource damageSource, boolean applyToTarget,
                                           Operation<Void> original) {
        this.dan$runAttackInteraction(player, entity, attackingItemStack, damageSource, applyToTarget, original);
    }

    @WrapOperation(
            method = "stabAttack",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;itemAttackInteraction("
                            + "Lnet/minecraft/world/entity/Entity;"
                            + "Lnet/minecraft/world/item/ItemStack;"
                            + "Lnet/minecraft/world/damagesource/DamageSource;Z)V"))
    private void dan$stabAttackWithBotToolSwap(Player player, Entity entity, ItemStack attackingItemStack,
                                               DamageSource damageSource, boolean applyToTarget,
                                               Operation<Void> original) {
        this.dan$runAttackInteraction(player, entity, attackingItemStack, damageSource, applyToTarget, original);
    }

    private void dan$runAttackInteraction(Player player, Entity entity, ItemStack attackingItemStack,
                                          DamageSource damageSource, boolean applyToTarget,
                                          Operation<Void> original) {
        BotToolSwapHelper.UseScope scope = BotToolSwapHelper.beginAttackIfEligible(player, attackingItemStack);
        if (scope == null) {
            original.call(player, entity, attackingItemStack, damageSource, applyToTarget);
            return;
        }
        try {
            original.call(player, entity, attackingItemStack, damageSource, applyToTarget);
        } finally {
            BotToolSwapHelper.endUse(scope);
        }
        BotToolSwapHelper.completeAttackScope(scope);
    }
}
