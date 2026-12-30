package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import com.haidan.carpetdan.EnhancedStonecutter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SelectableRecipe.SingleInputSet;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import org.spongepowered.asm.mixin.Unique;

@Mixin(RecipeManager.class)
public abstract class StonecutterRecipesMixin {
    @Unique private FeatureFlagSet carpetdan$features;
    @Unique private SingleInputSet<StonecutterRecipe> carpetdan$original;
    @Unique private SingleInputSet<StonecutterRecipe> carpetdan$extended;

    @Inject(method = "finalizeRecipeLoading", at = @At("RETURN"))
    private void carpetdan$invalidate(FeatureFlagSet flags, CallbackInfo ci) {
        carpetdan$features = flags;
        carpetdan$original = null;
        carpetdan$extended = null;
    }

    // 登录、重载、规则切换和服务端菜单共用相同排序。缓存随 RecipeManager 生命周期释放。
    @ModifyReturnValue(method = {"stonecutterRecipes", "getSynchronizedStonecutterRecipes"}, at = @At("RETURN"))
    private SingleInputSet<StonecutterRecipe> carpetdan$recipes(SingleInputSet<StonecutterRecipe> original) {
        if (!CarpetDanSettings.enhancedStonecutter || carpetdan$features == null) return original;
        if (original != carpetdan$original) {
            carpetdan$extended = EnhancedStonecutter.extend(original, carpetdan$features);
            carpetdan$original = original;
        }
        return carpetdan$extended;
    }
}
