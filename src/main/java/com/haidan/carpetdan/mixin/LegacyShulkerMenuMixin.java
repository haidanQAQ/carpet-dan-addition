package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.LegacyShulkerBoxes;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(AbstractContainerMenu.class)
public abstract class LegacyShulkerMenuMixin {
    @Shadow public abstract void setCarried(ItemStack stack);

    // 空槽仍由原版处理：左键整组，右键一个。相同空盒占用的槽走交换而非累加。
    @ModifyReturnValue(method = "tryItemClickBehaviourOverride", at = @At("RETURN"))
    private boolean dan$swapBoxes(boolean handled, Player player, ClickAction action, Slot slot,
                                  ItemStack clicked, ItemStack carried) {
        if (handled || clicked.isEmpty() || carried.isEmpty() || !LegacyShulkerBoxes.applies(carried)
                || !ItemStack.isSameItemSameComponents(clicked, carried)) return handled;
        if (action == ClickAction.PRIMARY && slot.mayPickup(player) && slot.mayPlace(carried)
                && carried.getCount() <= slot.getMaxStackSize(carried)) {
            setCarried(clicked);
            slot.setByPlayer(carried);
        }
        return true;
    }

    // Shift 移动只跳过寻找已有同类堆的阶段，保留原版空槽搜索和槽位限制。
    @ModifyExpressionValue(method = "moveItemStackTo", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isStackable()Z"))
    private boolean dan$moveIntact(boolean stackable, ItemStack stack) {
        return stackable && !LegacyShulkerBoxes.applies(stack);
    }

    // 拖拽分配和双击收集也不能将分开的盒子重新合并。
    @ModifyReturnValue(method = "canItemQuickReplace", at = @At("RETURN"))
    private static boolean dan$onlyEmptySlots(boolean allowed, Slot slot, ItemStack stack) {
        return allowed && (!LegacyShulkerBoxes.applies(stack) || slot == null || !slot.hasItem());
    }
}
