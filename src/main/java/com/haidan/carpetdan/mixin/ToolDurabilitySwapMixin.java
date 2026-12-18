package com.haidan.carpetdan.mixin;

import carpet.patches.EntityPlayerMPFake;
import com.haidan.carpetdan.BotToolSwapHelper;
import com.haidan.carpetdan.CarpetDanSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

/**
 * Part of {@code botToolSwap}: react only when a bot's main-hand tool really loses
 * durability (or breaks). The check runs immediately before {@code setDamageValue}
 * inside {@code applyDamage}, so Unbreaking fully cancelling a loss never reaches it,
 * and a damaged non-broken old tool is put back into the source slot without carrying
 * a stale tool reference across the outer item-use call. Inside the outer
 * {@code use/useOn/finishUsingItem/releaseUsing/itemAttackInteraction} calls the
 * actual swap is deferred through the short-lived scope in {@link BotToolSwapHelper},
 * so vanilla component side effects and hand write-back complete first.
 */
@Mixin(ItemStack.class)
public abstract class ToolDurabilitySwapMixin {
    @Inject(method = "applyDamage(ILnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;setDamageValue(I)V"))
    private void carpetdan$swapOnRealDurabilityLoss(int newDamage, ServerPlayer player,
                                                    Consumer<ItemStack> onBreak, CallbackInfo ci) {
        if (!CarpetDanSettings.botToolSwapEnabled()) {
            return;
        }
        if (!(player instanceof EntityPlayerMPFake bot)) {
            return;
        }
        if (!(bot.level() instanceof ServerLevel level)) {
            return;
        }
        ItemStack self = (ItemStack) (Object) this;
        if (!BotToolSwapHelper.isTool(self)) {
            return;
        }
        Inventory inventory = bot.getInventory();
        if (inventory.getSelectedItem() != self) {
            return;
        }
        int oldDamage = self.getDamageValue();
        int maxDamage = self.getMaxDamage();
        if (maxDamage <= 0) {
            return;
        }
        int clampedNew = Math.max(0, Math.min(newDamage, maxDamage));
        if (clampedNew <= oldDamage) {
            return; // no real durability change (for example clamped hurtWithoutBreaking)
        }
        if (BotToolSwapHelper.markUseDamaged(level, bot, inventory, self)) {
            return; // finalize when the surrounding ItemStack.use/useOn/finishUsingItem returns
        }
        BotToolSwapHelper.tryImmediateDurabilitySwap(level, bot, inventory, self, clampedNew);
    }
}
