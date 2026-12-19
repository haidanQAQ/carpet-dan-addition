package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarefulBreak;
import com.haidan.carpetdan.CarpetDanSettings;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(Block.class)
public abstract class CarefulBreakDropsMixin {
    @ModifyExpressionValue(
            method = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;"
                    + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;"
                    + "Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getDrops"))
    private static List<ItemStack> carpetdan$collect(List<ItemStack> drops, BlockState state, Level level,
                                                     BlockPos pos, BlockEntity blockEntity, Entity breaker,
                                                     ItemStack tool) {
        if (CarpetDanSettings.carefulBreak && !drops.isEmpty() && CarefulBreak.CURRENT.isBound()) {
            CarefulBreak mining = CarefulBreak.CURRENT.get();
            if (mining != null) mining.collect(drops, state, level, pos, breaker);
        }
        return drops;
    }
}
