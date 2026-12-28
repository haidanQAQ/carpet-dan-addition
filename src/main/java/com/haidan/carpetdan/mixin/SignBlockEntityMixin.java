package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.BotSign;
import com.haidan.carpetdan.CarpetDanSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SignBlockEntity.class)
public abstract class SignBlockEntityMixin {
    @Unique private SignText carpetdan$front;
    @Unique private SignText carpetdan$back;
    @Unique private String carpetdan$command;

    @Inject(method = "tick", at = @At("TAIL"))
    private static void carpetdan$sample(Level level, BlockPos pos, BlockState state, SignBlockEntity sign, CallbackInfo ci) {
        if (CarpetDanSettings.botSign && level instanceof ServerLevel serverLevel) {
            ((SignBlockEntityMixin) (Object) sign).carpetdan$check(serverLevel, pos, sign);
        }
    }

    @Unique
    private void carpetdan$check(ServerLevel level, BlockPos pos, SignBlockEntity sign) {
        // SignText 不可变。普通告示牌只比较引用，不逐刻拼字符串或查红石。
        SignText front = sign.getText(SignTextSlot.FRONT);
        SignText back = sign.getText(SignTextSlot.BACK);
        if (front != carpetdan$front || back != carpetdan$back) {
            carpetdan$front = front;
            carpetdan$back = back;
            carpetdan$command = BotSign.read(front);
            if (carpetdan$command == null) carpetdan$command = BotSign.read(back);
            BotSign.changed(sign, carpetdan$command);
        }
        if (carpetdan$command != null && !BotSign.active(sign) && level.hasNeighborSignal(pos)) {
            BotSign.power(level, sign, carpetdan$command);
        }
    }
}
