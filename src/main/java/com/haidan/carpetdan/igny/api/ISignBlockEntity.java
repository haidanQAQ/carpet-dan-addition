// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny.api;

import org.spongepowered.asm.mixin.Unique;

public interface ISignBlockEntity {
    @Unique
    boolean igny$isPendingWaxed();

    @Unique
    void igny$setPendingWaxed(boolean pending);
}
