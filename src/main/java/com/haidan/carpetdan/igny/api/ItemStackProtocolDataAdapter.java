// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny.api;

import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public interface ItemStackProtocolDataAdapter {
    int igny$toProtocolValueAddition(ItemStack fromStack);

    @NotNull
    ItemStack igny$fromProtocolValueAddition(int extraProtocolValue, ItemStack fromStack);
}
