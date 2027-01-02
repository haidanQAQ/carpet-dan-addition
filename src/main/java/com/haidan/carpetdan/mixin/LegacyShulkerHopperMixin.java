package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.LegacyShulkerBoxes;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

@Mixin(HopperBlockEntity.class)
public abstract class LegacyShulkerHopperMixin {
    // 地面实体进空槽仍整组吸入；容器间每次搬一个，拒绝并入已占用槽。
    @ModifyReturnValue(method = "canMergeItems", at = @At("RETURN"))
    private static boolean dan$noHopperMerge(boolean allowed, ItemStack existing) {
        return allowed && !LegacyShulkerBoxes.applies(existing);
    }
}
