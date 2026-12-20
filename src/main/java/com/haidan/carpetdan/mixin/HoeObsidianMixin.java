package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockTransformer.class)
public abstract class HoeObsidianMixin {
    // Only the final PASS. Preserve the early shield return and successful vanilla transformations.
    @Inject(method = "transformBlock", at = @At("TAIL"), cancellable = true)
    private void carpetdan$convertObsidian(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (!CarpetDanSettings.hoeObsidianToBedrock || cir.getReturnValue() != InteractionResult.PASS) return;
        ItemStack hoe = context.getItemInHand();
        Player player = context.getPlayer();
        if (!hoe.is(ItemTags.HOES) || player == null || player.isSpectator() || !player.mayBuild()) return;

        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!level.getBlockState(pos).is(Blocks.OBSIDIAN) || !level.mayInteract(player, pos)) return;
        if (level.isClientSide()) {
            cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
            return;
        }

        BlockState bedrock = Blocks.BEDROCK.defaultBlockState();
        if (!level.setBlock(pos, bedrock, Block.UPDATE_ALL_IMMEDIATE)) return;
        hoe.hurtAndBreak(1, player, context.getHand());
        level.playSound(null, pos, SoundEvents.HOE_TILL.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, bedrock));
        cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
    }
}
