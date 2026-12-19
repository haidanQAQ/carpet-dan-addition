package com.haidan.carpetdan.mixin;

import carpet.patches.EntityPlayerMPFake;
import com.haidan.carpetdan.CarpetDanSettings;
import com.haidan.carpetdan.StatsPanel;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.advancements.triggers.ItemUsedOnLocationTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemUsedOnLocationTrigger.class)
public abstract class StatsPlacementMixin {
    @Inject(method = "trigger", at = @At("HEAD"))
    private void carpetdan$onPlaced(ServerPlayer player, BlockPos pos, ItemInstance tool, CallbackInfo ci) {
        if (CarpetDanSettings.commandStats && (Object) this == CriteriaTriggers.PLACED_BLOCK
                && !(player instanceof EntityPlayerMPFake)) {
            StatsPanel.of(player).placed(player, player.level().getBlockState(pos).getBlock());
        }
    }
}
