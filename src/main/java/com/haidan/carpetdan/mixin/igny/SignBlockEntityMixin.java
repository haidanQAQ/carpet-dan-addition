// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.mixin.igny;

import com.haidan.carpetdan.igny.api.ISignBlockEntity;
import net.minecraft.server.network.FilteredText;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
 import net.minecraft.world.level.block.entity.SignTextSlot;

import java.util.List;

@Mixin(SignBlockEntity.class)
public abstract class SignBlockEntityMixin implements ISignBlockEntity {
    @Unique
    private boolean igny$pendingWaxed;

    @Override
    public boolean igny$isPendingWaxed() {
        return this.igny$pendingWaxed;
    }

    @Override
    public void igny$setPendingWaxed(boolean pending) {
        this.igny$pendingWaxed = pending;
    }

    @Inject(method = "updateSignText", at = @At(value = "RETURN"))
    private void igny_applyPendingWaxed(Player player, SignTextSlot slot, List<FilteredText> lines, CallbackInfo ci)
    {
        if (this.igny$pendingWaxed) {
            SignBlockEntity self = (SignBlockEntity) (Object) this;
            self.setWaxed(true);
            this.igny$pendingWaxed = false;
        }
    }
}
