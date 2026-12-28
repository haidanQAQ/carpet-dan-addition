package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AnvilScreen.class)
public abstract class AnvilScreenMixin {
    // 只替换“过于昂贵”分支。原版继续显示实际费用，等级不足时仍标红。
    @ModifyExpressionValue(method = "extractLabels", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;hasInfiniteMaterials()Z"))
    private boolean carpetdan$showActualCost(boolean original) {
        return original || CarpetDanSettings.enchantedEnchantmentEnabled();
    }
}
