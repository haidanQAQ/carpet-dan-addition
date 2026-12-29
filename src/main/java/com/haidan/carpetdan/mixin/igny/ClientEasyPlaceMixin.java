// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.mixin.igny;

import com.haidan.carpetdan.CarpetDanSettings;
import com.haidan.carpetdan.igny.BetterEasyPlaceProtocolHandler;
import com.haidan.carpetdan.igny.EasyPlaceExtraProtocolHelper;
import com.haidan.carpetdan.igny.api.ItemStackProtocolDataAdapter;
import com.haidan.carpetdan.igny.api.MultiStageBlockProtocolStateAdapter;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseCoralWallFanBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = {"fi.dy.masa.litematica.util.EasyPlaceUtils", "fi.dy.masa.litematica.util.WorldUtils"}, remap = false)
public abstract class ClientEasyPlaceMixin {
    // 仅标记投影的两条轻松放置路径，不拦截玩家普通右键。
    @WrapOperation(method = {"handleEasyPlace", "doEasyPlaceAction"}, require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"))
    private static InteractionResult dan$encode(MultiPlayerGameMode mode, LocalPlayer player, InteractionHand hand,
            BlockHitResult hit, Operation<InteractionResult> original, @Local(name = "stateSchematic") BlockState state) {
        boolean mark = !"false".equals(CarpetDanSettings.easyPlaceNoBlockUpdate);
        boolean better = CarpetDanSettings.betterEasyPlaceProtocol;
        if (!mark && !better) return original.call(mode, player, hand, hit);
        var pos = hit.getBlockPos();
        Vec3 loc = hit.getLocation();
        if (mark && loc.x - pos.getX() < 2) loc = new Vec3(pos.getX() + 2, loc.y, loc.z);
        // X 留给 Litematica 自身的协议，Z 仅在尚未被占用时附加。
        if (better && loc.z - pos.getZ() < 2) {
            if (state.getBlock() instanceof BaseCoralWallFanBlock) {
                var face = state.getValue(BaseCoralWallFanBlock.FACING);
                var base = pos.relative(face.getOpposite());
                if (!player.level().getBlockState(base).isFaceSturdy(player.level(), base, face)) return InteractionResult.FAIL;
            }
            var adapter = BetterEasyPlaceProtocolHandler.getAdapter(state.getBlock());
            var stack = player.getItemInHand(hand);
            if (adapter instanceof MultiStageBlockProtocolStateAdapter multi) {
                var ctx = new MultiStageBlockProtocolStateAdapter.LoopContext();
                ctx.stateSchematic = state;
                ctx.stateClient = player.level().getBlockState(pos);
                multi.igny$setLoopCount(ctx);
                int count = player.getAbilities().instabuild ? ctx.loopCount : Math.min(ctx.loopCount, stack.getCount());
                InteractionResult result = InteractionResult.PASS;
                for (int n = 0; n < count; n++) {
                    ctx.loopIndex = n;
                    var encoded = EasyPlaceExtraProtocolHelper.encodeProtocolValueToHitVecZ(multi.igny$toProtocolValueLoop(ctx), loc);
                    result = original.call(mode, player, hand, new BlockHitResult(encoded, hit.getDirection(), pos, hit.isInside()));
                    if (!result.consumesAction()) break;
                    ctx.stateClient = player.level().getBlockState(pos);
                }
                return result;
            }
            if (adapter != null) {
                int bits = adapter.igny$toProtocolValue(0, state);
                if (adapter instanceof ItemStackProtocolDataAdapter item) {
                    int data = item.igny$toProtocolValueAddition(stack);
                    if (data == 0) {
                        // 仅在需要方块实体属性时访问可选的投影世界。
                        try {
                            var type = Class.forName("fi.dy.masa.litematica.world.SchematicWorldHandler");
                            var world = (Level) type.getMethod("getSchematicWorld").invoke(null);
                            var be = world == null ? null : world.getBlockEntity(pos);
                            if (be != null) {
                                data = BetterEasyPlaceProtocolHandler.encodeBlockEntityProtocolAddition(be);
                                if (data == 0) data = BetterEasyPlaceProtocolHandler.encodeBlockEntityNbtProtocolAddition(
                                        be.saveWithoutMetadata(world.registryAccess()));
                            }
                        } catch (ReflectiveOperationException ignored) {
                            // 其他版本缺少该接口时仍可同步方块状态。
                        }
                    }
                    bits |= data;
                }
                // 数值 0 也可表示有效朝向；方块实体没有附加数据时则保留原命中点。
                if (bits != 0 || !(adapter instanceof ItemStackProtocolDataAdapter)) {
                    loc = EasyPlaceExtraProtocolHelper.encodeProtocolValueToHitVecZ(bits, loc);
                }
            }
        }
        return original.call(mode, player, hand, new BlockHitResult(loc, hit.getDirection(), pos, hit.isInside()));
    }
}
