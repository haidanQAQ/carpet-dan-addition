package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.LegacyShulkerBoxes;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.entity.item.ItemEntity;

@Mixin(ItemEntity.class)
public abstract class LegacyShulkerItemEntityMixin {
    // 原版目标玩家与可合并性检查仍在外层。超出上限时按旧版补满一组，其余留在地上。
    @WrapOperation(method = "tryToMerge", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/item/ItemEntity;areMergable(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean dan$partialMerge(ItemStack a, ItemStack b, Operation<Boolean> original) {
        if (original.call(a, b)) return true;
        return LegacyShulkerBoxes.applies(a) && ItemStack.isSameItemSameComponents(a, b)
                && a.getCount() < a.getMaxStackSize() && b.getCount() < b.getMaxStackSize()
                && a.getCount() + b.getCount() > a.getMaxStackSize();
    }

    // 原版默认源堆会清空。部分合并时改用副本扣减，让源实体也同步剩余数量。
    @WrapOperation(method = "tryToMerge", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/item/ItemEntity;merge(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/item/ItemStack;)V"))
    private void dan$syncRemainder(ItemEntity to, ItemStack target, ItemEntity from, ItemStack source, Operation<Void> original) {
        if (LegacyShulkerBoxes.applies(target) && target.getCount() + source.getCount() > target.getMaxStackSize()) {
            ItemStack remainder = source.copy();
            original.call(to, target, from, remainder);
            if (!from.isRemoved()) from.setItem(remainder);
        } else {
            original.call(to, target, from, source);
        }
    }
}
