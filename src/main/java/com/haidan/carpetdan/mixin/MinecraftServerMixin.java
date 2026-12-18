package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanAdditionExtension;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Final lifecycle cleanup after stopServer has saved players/worlds and closed the levels. */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
    @Inject(method = "stopServer", at = @At("TAIL"))
    private void carpetdan$serverDoneClosing(CallbackInfo ci) {
        CarpetDanAdditionExtension.onServerDoneClosing((MinecraftServer) (Object) this);
    }
}
