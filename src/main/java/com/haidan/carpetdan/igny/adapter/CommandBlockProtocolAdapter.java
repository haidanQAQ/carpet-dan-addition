// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny.adapter;

import com.haidan.carpetdan.igny.api.BlockProtocolStateAdapter;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.CommandBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class CommandBlockProtocolAdapter implements BlockProtocolStateAdapter {

    private static final int BIT_FACING_MASK = 0b111;
    private static final int BIT_CONDITIONAL = 0b0001_0000;

    @Override
    public int igny$toProtocolValue(int protocolValue, BlockState fromState) {
        // Command block FACING is the full 6-direction property; encode it as (3D data value + 1)
        // so that DOWN (value 0) still produces a non-zero addition and is never skipped.
        int facingBits = ((fromState.getValue(CommandBlock.FACING).get3DDataValue() + 1) & BIT_FACING_MASK);
        boolean isConditional = fromState.getValue(CommandBlock.CONDITIONAL);
        int conditionalBits = (isConditional ? BIT_CONDITIONAL : 0);
        return protocolValue | facingBits | conditionalBits;
    }

    @Override
    public @Nullable BlockState igny$fromProtocolValue(int extraProtocolValue, BlockState fromState, BlockPlaceContext context) {
        boolean isConditional = (extraProtocolValue & BIT_CONDITIONAL) == BIT_CONDITIONAL;
        BlockState state = fromState.setValue(CommandBlock.CONDITIONAL, isConditional);

        int facing3d = (extraProtocolValue & BIT_FACING_MASK) - 1;
        if (facing3d >= 0 && facing3d <= 5) {
            Direction facing = Direction.from3DDataValue(facing3d);
            if (CommandBlock.FACING.getPossibleValues().contains(facing)) {
                state = state.setValue(CommandBlock.FACING, facing);
            }
        }
        return state;
    }
}
