package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.LegacyShulkerBoxes;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.entity.player.Inventory;

@Mixin(Inventory.class)
public abstract class LegacyShulkerInventoryMixin {
    // 26.3 插入空槽时先创建数量为 0 的临时栈。Carpet 在该栈上无法识别盒子，
    // 会按上限 1 逐个插入。只用原始来源栈计算容量，仍由原版负责扣减和剩余物。
    @ModifyArg(method = "addResource(ILnet/minecraft/world/item/ItemStack;)I",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;getMaxStackSize(Lnet/minecraft/world/item/ItemStack;)I"))
    private ItemStack dan$incomingCapacity(ItemStack target, @Local(argsOnly = true) ItemStack source) {
        return target.isEmpty() && LegacyShulkerBoxes.applies(source) ? source : target;
    }

    // 捡起掉落物、关闭菜单退回物品时，分开的盒子只进空格。
    @ModifyReturnValue(method = "hasRemainingSpaceForItem", at = @At("RETURN"))
    private boolean dan$noInventoryMerge(boolean fits, ItemStack existing) {
        return fits && !LegacyShulkerBoxes.applies(existing);
    }
}
