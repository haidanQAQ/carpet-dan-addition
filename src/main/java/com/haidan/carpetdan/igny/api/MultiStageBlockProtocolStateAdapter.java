// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny.api;

import net.minecraft.world.level.block.state.BlockState;

public interface MultiStageBlockProtocolStateAdapter {
    void igny$setLoopCount(LoopContext ctx);

    int igny$toProtocolValueLoop(LoopContext ctx);

    class LoopContext {
        public BlockState stateSchematic = null;
        public BlockState stateClient = null;
        public int loopCount = 0;
        public int loopIndex = 0;
        public Object data;
    }
}
