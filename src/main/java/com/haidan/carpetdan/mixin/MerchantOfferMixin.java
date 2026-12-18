package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Implements {@code villagerneverstoptrading}.
 *
 * <p>While the rule is on, the offer's real uses and demand are frozen. The stock and
 * demand mutators are cancelled so a restock, a day rollover or an already exhausted
 * offer cannot change the saved values. Prices, experience, villager leveling and
 * reputation/hero pricing remain vanilla.</p>
 *
 * <p>The vanilla client reconstructs an offer from the network fields and increments
 * {@code uses} locally when a trade is performed. Sending the real uses/maxUses would
 * therefore make the client show a sold-out trade even when the server still accepts it.
 * The network-only values are sent as an unexhausted offer while the rule is on; the
 * server's saved data and the values restored when the rule is off are untouched.</p>
 */
@Mixin(MerchantOffer.class)
public abstract class MerchantOfferMixin {

    @Inject(method = "increaseUses", at = @At("HEAD"), cancellable = true)
    private void dan$freezeUses(CallbackInfo ci) {
        if (CarpetDanSettings.villagerNeverStopTrading()) {
            ci.cancel();
        }
    }

    @Inject(method = "updateDemand", at = @At("HEAD"), cancellable = true)
    private void dan$freezeDemand(CallbackInfo ci) {
        if (CarpetDanSettings.villagerNeverStopTrading()) {
            ci.cancel();
        }
    }

    @Inject(method = "resetUses", at = @At("HEAD"), cancellable = true)
    private void dan$keepUsesAcrossRestocks(CallbackInfo ci) {
        if (CarpetDanSettings.villagerNeverStopTrading()) {
            ci.cancel();
        }
    }

    @Inject(method = "setToOutOfStock", at = @At("HEAD"), cancellable = true)
    private void dan$keepStock(CallbackInfo ci) {
        if (CarpetDanSettings.villagerNeverStopTrading()) {
            ci.cancel();
        }
    }

    @Inject(method = "isOutOfStock", at = @At("HEAD"), cancellable = true)
    private void dan$neverOutOfStock(CallbackInfoReturnable<Boolean> cir) {
        if (CarpetDanSettings.villagerNeverStopTrading()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "needsRestock", at = @At("HEAD"), cancellable = true)
    private void dan$neverNeedsRestock(CallbackInfoReturnable<Boolean> cir) {
        if (CarpetDanSettings.villagerNeverStopTrading()) {
            cir.setReturnValue(false);
        }
    }

    @ModifyExpressionValue(
            method = "writeToStream",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/trading/MerchantOffer;getUses()I"
            )
    )
    private static int dan$networkUses(int original) {
        return CarpetDanSettings.villagerNeverStopTrading() ? 0 : original;
    }

    @ModifyExpressionValue(
            method = "writeToStream",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/trading/MerchantOffer;getMaxUses()I"
            )
    )
    private static int dan$networkMaxUses(int original) {
        return CarpetDanSettings.villagerNeverStopTrading() ? Integer.MAX_VALUE : original;
    }
}
