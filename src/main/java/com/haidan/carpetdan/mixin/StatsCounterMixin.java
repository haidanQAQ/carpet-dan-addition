package com.haidan.carpetdan.mixin;

import carpet.patches.EntityPlayerMPFake;
import com.haidan.carpetdan.CarpetDanSettings;
import com.haidan.carpetdan.StatsPanel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.ServerStatsCounter;
import net.minecraft.stats.Stat;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerStatsCounter.class)
public abstract class StatsCounterMixin {
    @Inject(method = "setValue", at = @At("HEAD"))
    private void carpetdan$trackStats(Player player, Stat<?> stat, int count, CallbackInfo ci) {
        if (CarpetDanSettings.commandStats && player instanceof ServerPlayer serverPlayer
                && !(player instanceof EntityPlayerMPFake) && serverPlayer.getStats() == (Object) this) {
            StatsPanel.of(serverPlayer).changing(serverPlayer, stat, serverPlayer.getStats().getValue(stat), count);
        }
    }
}
