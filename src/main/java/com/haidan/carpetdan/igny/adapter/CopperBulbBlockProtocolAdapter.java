// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny.adapter;

import com.haidan.carpetdan.igny.api.BlockProtocolStateAdapter;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class CopperBulbBlockProtocolAdapter implements BlockProtocolStateAdapter {

    @Override
    public int igny$toProtocolValue(int protocolValue, BlockState fromState) {
        int lit = fromState.getValue(CopperBulbBlock.LIT) ? 0b0001 : 0b0000;
        int powered = fromState.getValue(CopperBulbBlock.POWERED) ? 0b0010 : 0b0000;
        return lit | powered;
    }

    @Override
    public @Nullable BlockState igny$fromProtocolValue(int extraProtocolValue, BlockState fromState, BlockPlaceContext context) {

        boolean lit = (extraProtocolValue & 0b0001) == 0b0001;
        boolean powered = (extraProtocolValue & 0b0010) == 0b0010;
        return fromState.setValue(CopperBulbBlock.LIT, lit).setValue(CopperBulbBlock.POWERED, powered);
    }
}
