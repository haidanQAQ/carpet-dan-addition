// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.mixin.igny;

import com.haidan.carpetdan.igny.PlacementScope;
import net.minecraft.world.level.redstone.NeighborUpdater;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NeighborUpdater.class)
public interface SilentNeighborUpdaterMixin {
    @Inject(method = "executeShapeUpdate", at = @At(value = "HEAD"), cancellable = true)
    private static void dan$executeShapeUpdate(CallbackInfo ci) {
        if (PlacementScope.strict()) {
            ci.cancel();
        }
    }

    @SuppressWarnings("all")
    @Inject(method = "executeUpdate", at = @At(value = "HEAD"), cancellable = true)
    private static void dan$executeUpdate(CallbackInfo ci) {
        if (PlacementScope.strict()) {
            ci.cancel();
        }
    }
}
