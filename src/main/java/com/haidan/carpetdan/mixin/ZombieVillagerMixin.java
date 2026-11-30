package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import java.util.UUID;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets a golden carrot start the vanilla zombie-villager cure when {@code usefulgoldencarrot} is
 * on. The weakness check, one-item consumption and the conversion call mirror the golden-apple
 * branch in {@code ZombieVillager#mobInteract}; {@link #startConverting(UUID, int)} is the vanilla
 * method, not a reimplementation.
 */
@Mixin(ZombieVillager.class)
public abstract class ZombieVillagerMixin {
    @Shadow
    protected abstract void startConverting(UUID player, int time);

    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void carpetdan$goldenCarrotCure(Player player, InteractionHand hand,
                                            CallbackInfoReturnable<InteractionResult> cir) {
        if (!CarpetDanSettings.usefulGoldenCarrotEnabled()) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.GOLDEN_CARROT)) {
            return;
        }
        ZombieVillager self = (ZombieVillager) (Object) this;
        if (!self.hasEffect(MobEffects.WEAKNESS)) {
            cir.setReturnValue(InteractionResult.CONSUME);
            return;
        }
        stack.consume(1, player);
        if (!self.level().isClientSide()) {
            this.startConverting(player.getUUID(), self.getRandom().nextInt(2401) + 3600);
        }
        cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
    }
}
