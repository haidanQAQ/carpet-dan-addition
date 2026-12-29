// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny.adapter;

import com.haidan.carpetdan.igny.api.BlockProtocolStateAdapter;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class HugeMushroomBlockProtocolAdapter implements BlockProtocolStateAdapter {

    @Override
    public int igny$toProtocolValue(int protocolValue, BlockState fromState) {
        return (fromState.getValue(HugeMushroomBlock.NORTH) ? 0b0000_0001 : 0b0000_0000) |
        (fromState.getValue(HugeMushroomBlock.EAST) ? 0b0000_0010 : 0b0000_0000) |
        (fromState.getValue(HugeMushroomBlock.SOUTH) ? 0b0000_0100 : 0b0000_0000) |
        (fromState.getValue(HugeMushroomBlock.WEST) ? 0b0000_1000 : 0b0000_0000) |
        (fromState.getValue(HugeMushroomBlock.UP) ? 0b0001_0000 : 0b0000_0000) |
        (fromState.getValue(HugeMushroomBlock.DOWN) ? 0b0010_0000 : 0b0000_0000);
    }

    @Override
    public @Nullable BlockState igny$fromProtocolValue(int extraProtocolValue, BlockState fromState, BlockPlaceContext context) {
        return fromState
                .setValue(HugeMushroomBlock.NORTH, (extraProtocolValue & 0b0000_0001) == 0b0000_0001)
                .setValue(HugeMushroomBlock.EAST, (extraProtocolValue & 0b0000_0010) == 0b0000_0010)
                .setValue(HugeMushroomBlock.SOUTH, (extraProtocolValue & 0b0000_0100) == 0b0000_0100)
                .setValue(HugeMushroomBlock.WEST, (extraProtocolValue & 0b0000_1000) == 0b0000_1000)
                .setValue(HugeMushroomBlock.UP, (extraProtocolValue & 0b0001_0000) == 0b0001_0000)
                .setValue(HugeMushroomBlock.DOWN, (extraProtocolValue & 0b0010_0000) == 0b0010_0000);
    }
}
