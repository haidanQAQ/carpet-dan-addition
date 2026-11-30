package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Runtime-only behaviour for {@code usefulgoldencarrot}. Nothing is written into the
 * {@link Items#GOLDEN_CARROT} component prototype: both hooks read the Carpet rule on every call,
 * so switching the rule in game takes effect immediately.
 */
@Mixin(Consumable.class)
public abstract class ConsumableMixin {
    /**
     * Vanilla reaches this method through {@code Item#use -> Consumable#startConsuming}; it is the
     * single place that checks {@code Player#canEat}. Returning true for a golden carrot lets the
     * player start eating it at full hunger, exactly like a golden apple, without touching any
     * other food.
     */
    @Inject(method = "canConsume", at = @At("HEAD"), cancellable = true)
    private void carpetdan$allowFullHungerGoldenCarrot(LivingEntity user, ItemStack stack,
                                                       CallbackInfoReturnable<Boolean> cir) {
        if (!CarpetDanSettings.usefulGoldenCarrotEnabled() || !stack.is(Items.GOLDEN_CARROT)) {
            return;
        }
        if (user instanceof Player player && !player.isSpectator()) {
            cir.setReturnValue(true);
        }
    }

    /**
     * Reuses the vanilla consumable definitions: the effects are the exact
     * {@link ConsumeEffect}s registered on the golden apple / enchanted golden apple, applied to
     * the golden carrot stack. Runs before vanilla consumes one item, and only on the logical
     * server (the effect list is already guarded there in vanilla).
     */
    @Inject(method = "onConsume", at = @At("HEAD"))
    private void carpetdan$applyGoldenAppleEffects(Level level, LivingEntity user, ItemStack stack,
                                                   CallbackInfoReturnable<ItemStack> cir) {
        if (level.isClientSide() || !(user instanceof Player)) {
            return;
        }
        if (!CarpetDanSettings.usefulGoldenCarrotEnabled() || !stack.is(Items.GOLDEN_CARROT)) {
            return;
        }
        Consumable source = CarpetDanSettings.usefulGoldenCarrotUltra()
                ? Consumables.ENCHANTED_GOLDEN_APPLE
                : Consumables.GOLDEN_APPLE;
        for (ConsumeEffect effect : source.onConsumeEffects()) {
            effect.apply(level, stack, user);
        }
    }
}
