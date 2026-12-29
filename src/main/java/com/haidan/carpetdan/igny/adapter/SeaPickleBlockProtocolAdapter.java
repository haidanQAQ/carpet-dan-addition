// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny.adapter;

import com.haidan.carpetdan.igny.api.BlockProtocolStateAdapter;
import com.haidan.carpetdan.igny.api.MultiStageBlockProtocolStateAdapter;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class SeaPickleBlockProtocolAdapter implements MultiStageBlockProtocolStateAdapter, BlockProtocolStateAdapter {

    @Override
    public void igny$setLoopCount(LoopContext ctx) {
        boolean isSeaPickle = ctx.stateClient.getBlock() instanceof SeaPickleBlock;
        int curPickles = isSeaPickle ? ctx.stateClient.getValue(SeaPickleBlock.PICKLES) : 0;
        int targetPickles = ctx.stateSchematic.getValue(SeaPickleBlock.PICKLES);

        if (targetPickles > curPickles) {
            ctx.loopCount = targetPickles - curPickles;
        } else {
            ctx.loopCount = 0;
        }
    }

    @Override
    public int igny$toProtocolValueLoop(LoopContext ctx) {
        return (ctx.stateSchematic.getValue(SeaPickleBlock.PICKLES) - 1) & 0b0011;
    }

    @Override
    public @Nullable BlockState igny$fromProtocolValue(int extraProtocolValue, BlockState fromState, BlockPlaceContext context) {
        int maxPickles = (extraProtocolValue & 0b0011) + 1;
        if (fromState.getValue(SeaPickleBlock.PICKLES) > maxPickles) {
            return null;
        }
        return fromState;
    }

    @Override
    public int igny$toProtocolValue(int protocolValue, BlockState fromState) {
        return 0;
    }
}
