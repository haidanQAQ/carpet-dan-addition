package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import com.haidan.carpetdan.HeightRaycast;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// 26.3 Lithium 以 1000 合并 clip，注入器优先级须高于该覆写。
@Mixin(value = BlockGetter.class, priority = 1100)
public interface BlockGetterMixin {
    // 只包装 clip 内的调用。Lithium 覆写后仍传入自己的单格回调；其他实现移除调用点时不强行接管。
    @WrapOperation(method = "clip", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/BlockGetter;traverseBlocks(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Ljava/lang/Object;Ljava/util/function/BiFunction;Ljava/util/function/Function;)Ljava/lang/Object;"))
    private Object carpetdan$clipHeight(Vec3 from, Vec3 to, Object context,
            BiFunction<Object, BlockPos, Object> visit, Function<Object, Object> miss, Operation<Object> original) {
        if (CarpetDanSettings.optimizedOutOfBoundsBlockRaycast && (Object) this instanceof ServerLevel level
                && level.getClass() == ServerLevel.class && context instanceof ClipContext clip
                && clip.getClass() == ClipContext.class && from == clip.getFrom() && to == clip.getTo()) {
            Object hit = HeightRaycast.tryClip(level, clip, visit, miss);
            if (hit != null) return hit;
        }
        return original.call(from, to, context, visit, miss);
    }
}
