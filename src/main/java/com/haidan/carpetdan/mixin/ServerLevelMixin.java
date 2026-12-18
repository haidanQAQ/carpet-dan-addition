package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.MergedPearlTracker;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

/** Marks a new entity-processing round for each server level tick. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void carpetdan$pearlTickRound(BooleanSupplier haveTime, CallbackInfo ci) {
        MergedPearlTracker.onLevelTick((ServerLevel) (Object) this);
    }
}
