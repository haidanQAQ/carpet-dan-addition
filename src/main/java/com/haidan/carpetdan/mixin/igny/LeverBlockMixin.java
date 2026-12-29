// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.mixin.igny;

import com.haidan.carpetdan.igny.BetterEasyPlaceProtocolHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(LeverBlock.class)
public abstract class LeverBlockMixin extends FaceAttachedHorizontalDirectionalBlock {
    protected LeverBlockMixin(net.minecraft.world.level.block.state.BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onPlace(BlockState blockState, Level level, BlockPos blockPos, BlockState blockState2, boolean bl) {
        if (!BetterEasyPlaceProtocolHandler.isEasyPlaceState()
                || !blockPos.equals(BetterEasyPlaceProtocolHandler.getPlaceTargetPos())
                || com.haidan.carpetdan.igny.PlacementScope.CURRENT.get().silent) {
            super.onPlace(blockState, level, blockPos, blockState2, bl);
            return;
        }
        if (!level.isClientSide() && blockState.getValue(LeverBlock.POWERED)) {
            updateNeighbours(blockState, level, blockPos);
        }
        super.onPlace(blockState, level, blockPos, blockState2, bl);
    }

    @Shadow
    private void updateNeighbours(BlockState state, Level level, BlockPos pos) {
        throw new AssertionError();
    }
}
