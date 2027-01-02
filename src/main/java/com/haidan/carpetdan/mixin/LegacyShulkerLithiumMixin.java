package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.LegacyShulkerBoxes;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Pseudo;

// Lithium 有独立的单物品搬运路径，不经过原版 canMergeItems。
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.lithium.common.hopper.HopperHelper", remap = false)
public abstract class LegacyShulkerLithiumMixin {
    @ModifyExpressionValue(method = "tryMoveSingleItem(Lnet/minecraft/world/Container;Lnet/minecraft/world/WorldlyContainer;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;ILnet/minecraft/core/Direction;)Z", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameComponents(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
    private static boolean dan$noMerge(boolean same, Container destination, WorldlyContainer sided, ItemStack stack) {
        return same && !LegacyShulkerBoxes.applies(stack);
    }
}
