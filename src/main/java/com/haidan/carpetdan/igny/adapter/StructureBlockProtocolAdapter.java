// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny.adapter;

import com.haidan.carpetdan.igny.api.BlockProtocolStateAdapter;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.StructureBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.StructureMode;
import org.jetbrains.annotations.Nullable;

public class StructureBlockProtocolAdapter implements BlockProtocolStateAdapter {

    @Override
    public int igny$toProtocolValue(int protocolValue, BlockState fromState) {
        int modeOrdinal = fromState.getValue(StructureBlock.MODE).ordinal();
        return modeOrdinal & 0b0011;
    }

    @Override
    public @Nullable BlockState igny$fromProtocolValue(int extraProtocolValue, BlockState fromState, BlockPlaceContext context) {
        int modeOrdinal = extraProtocolValue & 0b0011;
        return fromState.setValue(StructureBlock.MODE, StructureMode.values()[modeOrdinal]);
    }
}
