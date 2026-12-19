package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CameraModeCommand;
import com.haidan.carpetdan.CameraModeCommand.ReturnPoint;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class CameraModePlayerMixin implements CameraModeCommand.Session {
    @Unique private static final String CARPETDAN_CAMERA = "carpet-dan-addition:camera_return";
    @Unique private ReturnPoint carpetdan$camera;

    @Override
    public ReturnPoint carpetdan$getCameraReturn() {
        return carpetdan$camera;
    }

    @Override
    public void carpetdan$setCameraReturn(ReturnPoint point) {
        carpetdan$camera = point;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void carpetdan$saveCamera(ValueOutput output, CallbackInfo ci) {
        if (carpetdan$camera != null && ((ServerPlayer) (Object) this).isSpectator()) {
            output.store(CARPETDAN_CAMERA, ReturnPoint.CODEC, carpetdan$camera);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("HEAD"))
    private void carpetdan$loadCamera(ValueInput input, CallbackInfo ci) {
        carpetdan$camera = input.read(CARPETDAN_CAMERA, ReturnPoint.CODEC).filter(ReturnPoint::valid).orElse(null);
    }

    @ModifyReturnValue(method = "calculateGameModeForNewPlayer", at = @At("RETURN"))
    private GameType carpetdan$resumeCamera(GameType result, GameType saved) {
        if (saved != GameType.SPECTATOR) {
            carpetdan$camera = null;
        } else if (carpetdan$camera != null && result != GameType.SPECTATOR) {
            // With force-gamemode, do not turn the camera's remote location into a free teleport.
            // Apply the forced mode at the original position when the player exits instead.
            ReturnPoint point = carpetdan$camera;
            carpetdan$camera = new ReturnPoint(point.dimension(), point.pos(), point.yaw(), point.pitch(), result);
            return GameType.SPECTATOR;
        }
        return result;
    }

    @Inject(method = "setGameMode", at = @At("RETURN"))
    private void carpetdan$clearCamera(GameType mode, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && mode != GameType.SPECTATOR) {
            carpetdan$camera = null;
        }
    }
}
