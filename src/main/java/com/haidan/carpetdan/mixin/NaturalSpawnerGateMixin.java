package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.SpawnRateControl;
import com.haidan.carpetdan.CarpetDanSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gates the natural-spawn category callback without altering Carpet's spawn attempt multiplier
 * or any global spawn-rate table. Carpet's {@code spawnMultipleTimes} calls this method inside its
 * loop, so the multiplier/statistics stay intact, while the debug matching overload bypasses it.
 */
@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerGateMixin {
    @Inject(method = "spawnCategoryForChunk", at = @At("HEAD"), cancellable = true)
    private static void carpetdan$blockNaturalSpawns(MobCategory category, ServerLevel level,
            LevelChunk chunk, NaturalSpawner.SpawnPredicate extraTest,
            NaturalSpawner.AfterSpawnCallback spawnCallback, CallbackInfo ci) {
        if (SpawnRateControl.blocksNaturalSpawning(category)) {
            ci.cancel();
        } else if (CarpetDanSettings.optimizedSpawning) {
            // 本刻已生成的生物会累加到同一 SpawnState，沿用原版及 Carpet 调整后的上限。
            var state = level.getChunkSource().getLastSpawnState();
            if (state != null && !((SpawnStateAccessor) state).carpetdan$canSpawn(category)) {
                ci.cancel();
            }
        }
    }
}
