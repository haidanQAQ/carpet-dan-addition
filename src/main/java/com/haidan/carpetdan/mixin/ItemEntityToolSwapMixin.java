package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.BotToolSwapHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * /carpet botToolSwap: when a Carpet fake player actually picks up a better tool,
 * equip it from its verified real inventory slot.
 *
 * <p>The wrapper replaces only the {@link Inventory#add(ItemStack)} call inside
 * {@code ItemEntity.playerTouch}. Off/not-fake/not-tool paths call the original
 * operation unaffected; a swap only happens after vanilla reports a real transfer
 * into the normal inventory or hotbar, and the old main-hand tool is placed back
 * into the verified source slot.</p>
 */
@Mixin(ItemEntity.class)
public abstract class ItemEntityToolSwapMixin {
    @WrapOperation(method = "playerTouch",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Inventory;add(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean dan$pickupWithToolSwap(Inventory inventory, ItemStack itemStack,
                                            Operation<Boolean> original) {
        return BotToolSwapHelper.handlePickup(inventory, itemStack,
                () -> original.call(inventory, itemStack));
    }
}
