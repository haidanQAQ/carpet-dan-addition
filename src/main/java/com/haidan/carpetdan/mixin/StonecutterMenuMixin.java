package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(StonecutterMenu.class)
public abstract class StonecutterMenuMixin {
    @Shadow private ItemStack input;
    @Shadow @Final private Level level;
    @Shadow @Final public Container container;

    @Inject(method = "slotsChanged", at = @At("HEAD"))
    private void carpetdan$refreshComponents(Container changed, CallbackInfo ci) {
        if (!CarpetDanSettings.enhancedStonecutter || level.isClientSide() || input.isEmpty()) return;
        // 原版只比较物品类型。交换同类但内容不同的铜箱时必须清除旧输出，避免复制旧内容。
        ItemStack current = container.getItem(0);
        if (current.is(input.getItem()) && !ItemStack.isSameItemSameComponents(input, current)) {
            input = ItemStack.EMPTY;
        }
    }
}
