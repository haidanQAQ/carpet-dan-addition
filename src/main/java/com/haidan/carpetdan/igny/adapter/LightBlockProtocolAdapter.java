// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny.adapter;

import com.haidan.carpetdan.igny.api.BlockProtocolStateAdapter;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class LightBlockProtocolAdapter implements BlockProtocolStateAdapter {

    @Override
    public int igny$toProtocolValue(int protocolValue, BlockState fromState) {
        int level = fromState.getValue(LightBlock.LEVEL);
        return level & 0b0000_1111;
    }

    @Override
    public @Nullable BlockState igny$fromProtocolValue(int extraProtocolValue, BlockState fromState, BlockPlaceContext context) {
        int level = extraProtocolValue & 0b0000_1111;
        return fromState.setValue(LightBlock.LEVEL, level);
    }
}
