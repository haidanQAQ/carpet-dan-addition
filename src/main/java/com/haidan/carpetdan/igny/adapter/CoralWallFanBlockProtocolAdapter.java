// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny.adapter;

import com.haidan.carpetdan.igny.api.BlockProtocolStateAdapter;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.BaseCoralWallFanBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class CoralWallFanBlockProtocolAdapter implements BlockProtocolStateAdapter {

    private static final Direction[] DIRECTIONS = Direction.values();

    @Override
    public int igny$toProtocolValue(int protocolValue, BlockState fromState) {
        return (fromState.getValue(BaseCoralWallFanBlock.FACING).ordinal() - 2) & 0b0000_0011;
    }

    @Override
    public @Nullable BlockState igny$fromProtocolValue(int extraProtocolValue, BlockState fromState, BlockPlaceContext context) {

        int facingIndex = (extraProtocolValue & 0b0000_0011) + 2;
        Direction facing = DIRECTIONS[facingIndex];
        return fromState.setValue(BaseCoralWallFanBlock.FACING, facing);
    }
}
