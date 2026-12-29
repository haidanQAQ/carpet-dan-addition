// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.mixin.igny;

import com.haidan.carpetdan.igny.PlacementScope;
import net.minecraft.world.level.block.DiodeBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DiodeBlock.class)
public class SilentDiodeBlockMixin {
    @Inject(method = "checkTickOnNeighbor", at = @At("HEAD"), cancellable = true)
    private void dan$checkTickOnNeighbor(CallbackInfo ci) {
        if (PlacementScope.strict()) {
            ci.cancel();
        }
    }
}
