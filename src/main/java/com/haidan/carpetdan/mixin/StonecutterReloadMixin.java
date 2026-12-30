package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import com.haidan.carpetdan.EnhancedStonecutter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.server.players.PlayerList;

@Mixin(PlayerList.class)
public abstract class StonecutterReloadMixin {
    @Inject(method = "reloadResources", at = @At("HEAD"))
    private void carpetdan$closeStaleMenus(CallbackInfo ci) {
        if (CarpetDanSettings.enhancedStonecutter) EnhancedStonecutter.closeMenus((PlayerList) (Object) this);
    }
}
