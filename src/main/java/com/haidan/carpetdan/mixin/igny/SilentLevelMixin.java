// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.mixin.igny;

import com.haidan.carpetdan.igny.PlacementScope;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Level.class)
public class SilentLevelMixin {
    @ModifyVariable(
            method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At(value = "HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private int igny_stripNeighborUpdates(int flags) {
        if (PlacementScope.CURRENT.isBound() && PlacementScope.CURRENT.get().silent) {
            // 26.3 的跳过 onPlace 标志可避免重定向 LevelChunk。
            flags = (flags & ~Block.UPDATE_NEIGHBORS) | Block.UPDATE_KNOWN_SHAPE;
            return PlacementScope.strict() ? flags | Block.UPDATE_SKIP_ON_PLACE : flags;
        }
        return flags;
    }
}
