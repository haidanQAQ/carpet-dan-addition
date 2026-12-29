// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny;

import com.haidan.carpetdan.CarpetDanSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;

public final class PlacementScope {
    // 作用域随 place 调用栈自动恢复，嵌套的普通放置不能继承外层协议。
    public static final ScopedValue<PlacementScope> CURRENT = ScopedValue.newInstance();
    final BlockPos pos;
    final Block block;
    final boolean better;
    public final boolean silent;
    private final boolean strict;
    long flags;

    public PlacementScope(BlockPlaceContext context, Block block) {
        this.block = block;
        pos = context.getClickedPos();
        var hit = context.getClickLocation();
        var player = context.getPlayer();
        boolean x = hit.x - pos.getX() >= 2;
        better = player != null && CarpetDanSettings.betterEasyPlaceProtocol && (x || hit.z - pos.getZ() >= 2);
        String mode = CarpetDanSettings.easyPlaceNoBlockUpdate;
        silent = player != null && x && !"false".equals(mode) && switch (CarpetDanSettings.easyPlaceNoBlockUpdateCondition) {
            case "sneaking" -> player.isShiftKeyDown();
            case "standing" -> !player.isShiftKeyDown();
            default -> true;
        };
        strict = silent && "true".equals(mode);
    }

    public static boolean strict() {
        return CURRENT.isBound() && CURRENT.get().strict;
    }
}
