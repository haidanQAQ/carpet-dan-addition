package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {
    // 26.3 的第一次判断允许创造玩家绕过物品限制，第二次才是 40 级拒绝出件。
    // 只放行第二处，纯改名优惠、mayPickup 的等级检查和 onTake 的扣费保持原样。
    @ModifyExpressionValue(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;hasInfiniteMaterials()Z", ordinal = 1))
    private boolean carpetdan$allowExpensiveWork(boolean original) {
        return original || CarpetDanSettings.enchantedEnchantmentEnabled();
    }
}
