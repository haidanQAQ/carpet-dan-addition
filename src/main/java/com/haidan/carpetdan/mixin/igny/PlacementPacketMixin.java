// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.mixin.igny;

import com.haidan.carpetdan.CarpetDanSettings;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class PlacementPacketMixin {
    @Shadow public ServerPlayer player;

    // 仅还原方块内部坐标校验所见的分量。实际命中点仍交给协议解码；
    // 原版距离、Y、保护区、物品及建造权限检查不变。
    @ModifyExpressionValue(method = "handleUseItemOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/phys/Vec3;subtract(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"), require = 0)
    private Vec3 dan$checkProtocol(Vec3 delta, ServerboundUseItemOnPacket packet) {
        boolean better = CarpetDanSettings.betterEasyPlaceProtocol;
        if ((!better && "false".equals(CarpetDanSettings.easyPlaceNoBlockUpdate))
                || !(player.getItemInHand(packet.hand()).getItem() instanceof BlockItem)) return delta;
        double x = delta.x, z = delta.z;
        if (x >= 1.5 && x <= 16777215.5) x -= Math.floor(x + 0.5);
        if (better && z >= 1.5 && z <= 131072.5) z -= Math.floor((z + 0.5) / 2) * 2;
        return new Vec3(x, delta.y, z);
    }
}
