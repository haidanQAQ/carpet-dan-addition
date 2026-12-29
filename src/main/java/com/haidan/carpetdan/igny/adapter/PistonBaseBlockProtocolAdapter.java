// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny.adapter;

import com.haidan.carpetdan.igny.api.BlockProtocolStateAdapter;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class PistonBaseBlockProtocolAdapter implements BlockProtocolStateAdapter {

    private static final Direction[] DIRECTIONS = Direction.values();

    @Override
    public int igny$toProtocolValue(int protocolValue, BlockState fromState) {
        int bits = protocolValue;
        bits |= ((fromState.getValue(PistonBaseBlock.FACING).ordinal() + 1) & 0b0000_0111) << 5;
        return bits;
    }

    @Override
    public @Nullable BlockState igny$fromProtocolValue(int extraProtocolValue, BlockState fromState, BlockPlaceContext context) {
        int facingIndex = ((extraProtocolValue >>> 5) & 0b0000_0111) - 1;
        if (facingIndex < 0) {
            facingIndex = 0;
        }
        Direction facing = DIRECTIONS[facingIndex % 6];

        // 客户端只发送朝向；不接受伪造伸出状态或额外活塞头。
        return fromState
                .setValue(PistonBaseBlock.EXTENDED, false)
                .setValue(PistonBaseBlock.FACING, facing);
    }
}
