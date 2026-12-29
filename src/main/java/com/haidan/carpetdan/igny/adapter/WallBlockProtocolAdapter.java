// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny.adapter;

import com.haidan.carpetdan.igny.api.BlockProtocolStateAdapter;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WallSide;
import org.jetbrains.annotations.Nullable;

public class WallBlockProtocolAdapter implements BlockProtocolStateAdapter {

    @Override
    public int igny$toProtocolValue(int protocolValue, BlockState fromState) {
        WallSide north = fromState.getValue(WallBlock.NORTH);
        WallSide east = fromState.getValue(WallBlock.EAST);
        WallSide south = fromState.getValue(WallBlock.SOUTH);
        WallSide west = fromState.getValue(WallBlock.WEST);
        boolean up = fromState.getValue(WallBlock.UP);

        int bits = 0;
        bits |= (north.ordinal() & 0b11);
        bits |= (east.ordinal() & 0b11) << 2;
        bits |= (south.ordinal() & 0b11) << 4;
        bits |= (west.ordinal() & 0b11) << 6;
        if (up) bits |= 1 << 8;

        return bits;
    }

    @Override
    public @Nullable BlockState igny$fromProtocolValue(int extraProtocolValue, BlockState fromState, BlockPlaceContext context) {
        WallSide north = WallSide.values()[((extraProtocolValue) & 0b11) % 3];
        WallSide east = WallSide.values()[((extraProtocolValue >> 2) & 0b11) % 3];
        WallSide south = WallSide.values()[((extraProtocolValue >> 4) & 0b11) % 3];
        WallSide west = WallSide.values()[((extraProtocolValue >> 6) & 0b11) % 3];
        boolean up = ((extraProtocolValue >> 8) & 0b1) == 0b1;

        return fromState
                .setValue(WallBlock.NORTH, north)
                .setValue(WallBlock.EAST, east)
                .setValue(WallBlock.SOUTH, south)
                .setValue(WallBlock.WEST, west)
                .setValue(WallBlock.UP, up);
    }
}
