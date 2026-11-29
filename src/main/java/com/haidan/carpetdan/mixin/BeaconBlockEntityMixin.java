package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * easyMaxLevelBeacon: as soon as the block below the beacon is a beacon base block, the beacon
 * reports level 4 instead of scanning the whole pyramid.
 *
 * <p>Behaviour ported from Carpet AMS Addition (easyMaxLevelBeacon); this is a fresh
 * implementation for Minecraft 26.3.</p>
 */
@Mixin(BeaconBlockEntity.class)
public class BeaconBlockEntityMixin {
    @Inject(method = "updateBase", at = @At("HEAD"), cancellable = true)
    private static void carpetdan$easyMaxLevel(Level level, int x, int y, int z, CallbackInfoReturnable<Integer> cir) {
        if (CarpetDanSettings.easyMaxLevelBeaconEnabled()
                && level.getBlockState(new BlockPos(x, y - 1, z)).is(BlockTags.BEACON_BASE_BLOCKS)) {
            cir.setReturnValue(4);
        }
    }
}
