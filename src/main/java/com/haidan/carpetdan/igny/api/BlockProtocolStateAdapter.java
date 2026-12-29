// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny.api;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public interface BlockProtocolStateAdapter {
    int igny$toProtocolValue(int protocolValue, BlockState fromState);

    @Nullable
    BlockState igny$fromProtocolValue(int extraProtocolValue, BlockState fromState, BlockPlaceContext context);
}
