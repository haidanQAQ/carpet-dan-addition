package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Enchantment.class)
public abstract class EnchantmentMixin {
    // 仅放宽指定附魔之间的互斥。保留 canEnchant / isPrimaryItem，避免把弓附魔开放给其他物品。
    @ModifyReturnValue(method = "areCompatible", at = @At("RETURN"))
    private static boolean carpetdan$compatible(boolean original, Holder<Enchantment> first, Holder<Enchantment> second) {
        if (original || !CarpetDanSettings.enchantedEnchantmentEnabled()) return original;
        if (first.equals(second) || first.value() == second.value()) return false;
        return (carpetdan$damage(first) && carpetdan$damage(second))
                || (carpetdan$protection(first) && carpetdan$protection(second))
                || (first.is(Enchantments.INFINITY) && second.is(Enchantments.MENDING))
                || (first.is(Enchantments.MENDING) && second.is(Enchantments.INFINITY));
    }

    @Unique
    private static boolean carpetdan$damage(Holder<Enchantment> enchantment) {
        return enchantment.is(Enchantments.SHARPNESS) || enchantment.is(Enchantments.SMITE)
                || enchantment.is(Enchantments.BANE_OF_ARTHROPODS);
    }

    @Unique
    private static boolean carpetdan$protection(Holder<Enchantment> enchantment) {
        return enchantment.is(Enchantments.PROTECTION) || enchantment.is(Enchantments.FIRE_PROTECTION)
                || enchantment.is(Enchantments.PROJECTILE_PROTECTION) || enchantment.is(Enchantments.BLAST_PROTECTION);
    }
}
