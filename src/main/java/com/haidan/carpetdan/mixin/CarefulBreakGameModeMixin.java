package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarefulBreak;
import com.haidan.carpetdan.CarpetDanSettings;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ServerPlayerGameMode.class)
public abstract class CarefulBreakGameModeMixin {
    @Shadow @Final protected ServerPlayer player;

    @WrapMethod(method = "destroyBlock")
    private boolean carpetdan$mine(BlockPos pos, Operation<Boolean> original) {
        if (!CarpetDanSettings.carefulBreak) {
            return original.call(pos);
        }
        boolean collect = player.isShiftKeyDown() && !player.preventsBlockDrops() && !player.isSpectator();
        if (!collect && !CarefulBreak.CURRENT.isBound()) {
            return original.call(pos);
        }
        // A nested non-sneaking break must not inherit the outer mining operation.
        return ScopedValue.where(CarefulBreak.CURRENT, collect ? CarefulBreak.start(player, pos) : null)
                .call(() -> original.call(pos));
    }
}
