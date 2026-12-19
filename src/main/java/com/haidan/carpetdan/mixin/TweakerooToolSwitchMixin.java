package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Optional client integration. Tweakeroo still owns tool selection and inventory changes. */
@Pseudo
@Mixin(targets = "fi.dy.masa.tweakeroo.util.InventoryUtils", remap = false)
public abstract class TweakerooToolSwitchMixin {
    @ModifyExpressionValue(
            method = "trySwitchToEffectiveTool(Lnet/minecraft/core/BlockPos;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"),
            require = 0)
    private static BlockState carpetdan$hoeForBedrock(BlockState state) {
        // Match BlockMixin's speed reference only inside the tool comparison.
        return CarpetDanSettings.hoeBedrockBreaking() && state.is(Blocks.BEDROCK)
                ? Blocks.HAY_BLOCK.defaultBlockState() : state;
    }
}
