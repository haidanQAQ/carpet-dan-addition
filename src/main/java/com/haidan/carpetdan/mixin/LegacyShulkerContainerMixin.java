package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.LegacyShulkerBoxes;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.SimpleContainer;

@Mixin(SimpleContainer.class)
public abstract class LegacyShulkerContainerMixin {
    @ModifyExpressionValue(method = {"canAddItem", "moveItemToOccupiedSlotsWithSameType"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameComponents(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean dan$noMerge(boolean same, ItemStack stack) {
        return same && !LegacyShulkerBoxes.applies(stack);
    }
}
