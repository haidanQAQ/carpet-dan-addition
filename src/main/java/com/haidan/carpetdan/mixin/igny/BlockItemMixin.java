// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.mixin.igny;

import com.haidan.carpetdan.CarpetDanSettings;
import com.haidan.carpetdan.igny.PlacementScope;
import com.haidan.carpetdan.igny.BetterEasyPlaceProtocolHandler;
import com.haidan.carpetdan.igny.api.ISignBlockEntity;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import static com.haidan.carpetdan.igny.EasyPlaceExtraProtocolHelper.decodeProtocolValueFromHitDim;
import static com.haidan.carpetdan.igny.EasyPlaceExtraProtocolHelper.getRelativeHitX;
import static com.haidan.carpetdan.igny.EasyPlaceExtraProtocolHelper.getRelativeHitZ;
import static com.haidan.carpetdan.igny.EasyPlaceExtraProtocolHelper.isProtocol;

@Mixin(value = BlockItem.class, priority = 950)
public abstract class BlockItemMixin {
    @Shadow
    public abstract Block getBlock();

    @Shadow
    protected abstract boolean canPlace(BlockPlaceContext context, BlockState state);

    @WrapMethod(method = "getPlacementState")
    private BlockState dan$decode(BlockPlaceContext context, Operation<BlockState> original) {
        BlockState base = original.call(context);
        if (base == null || !BetterEasyPlaceProtocolHandler.isEasyPlaceState()
                || !isProtocol(getRelativeHitZ(context.getClickLocation(), context.getClickedPos()))) return base;
        BlockState state = BetterEasyPlaceProtocolHandler.decodePlacementState(base.getBlock(), context, base);
        return state != null && canPlace(context, state) ? state : null;
    }

    @WrapMethod(method = "place")
    private InteractionResult dan$scope(BlockPlaceContext context, Operation<InteractionResult> original) {
        if (!PlacementScope.CURRENT.isBound() && ((!CarpetDanSettings.betterEasyPlaceProtocol
                && "false".equals(CarpetDanSettings.easyPlaceNoBlockUpdate))
                || (getRelativeHitX(context.getClickLocation(), context.getClickedPos()) < 2
                && getRelativeHitZ(context.getClickLocation(), context.getClickedPos()) < 2))) {
            return original.call(context);
        }
        return ScopedValue.where(PlacementScope.CURRENT, new PlacementScope(context, getBlock()))
                .call(() -> original.call(context));
    }

    @WrapOperation(
             method = "place",
             at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/BlockItem;updateCustomBlockEntityTag(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)Z")
     )
    private boolean igny_betterEasyPlaceProtocolItemStack(Level level, Player player, BlockPos pos, ItemStack stack, Operation<Boolean> original, @Local(argsOnly = true) BlockPlaceContext context)
    {
        if (!BetterEasyPlaceProtocolHandler.isEasyPlaceState()) return original.call(level, player, pos, stack);
        ItemStack newStack = BetterEasyPlaceProtocolHandler.applyItemStackProtocolData(stack, context);
        if (newStack == null) {
            return original.call(level, player, pos, stack);
        }
        boolean result = original.call(level, player, pos, newStack);
        double relativeHitZ = getRelativeHitZ(context.getClickLocation(), context.getClickedPos());
        int protocolValue = decodeProtocolValueFromHitDim(relativeHitZ);
        if ((protocolValue & 0b100_0000_0000) != 0) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof SignBlockEntity sbe) {
                ((ISignBlockEntity) sbe).igny$setPendingWaxed(true);
            }
        }
        return result;
    }
}
