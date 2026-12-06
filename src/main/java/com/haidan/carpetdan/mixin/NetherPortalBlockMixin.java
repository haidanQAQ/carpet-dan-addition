package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.NetherPortalBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Lets nether portals roll their zombified piglin spawn without a nearby player.
 *
 * <p>Only the final condition of {@code randomTick} is touched:
 * {@code level.anyPlayerCloseEnoughForSpawning(pos)}. The four conditions before it, the walk
 * down to the portal bottom, {@code isValidSpawn} and the space check above are untouched, so
 * the rule cannot spawn piglins in an otherwise invalid spot.</p>
 *
 * <p>This intentionally does not touch {@code NaturalSpawner} or the chunk-map distance
 * machinery: skipping that check here changes nothing for ordinary mob spawning.</p>
 */
@Mixin(NetherPortalBlock.class)
public class NetherPortalBlockMixin {
    @Redirect(
            method = "randomTick(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;anyPlayerCloseEnoughForSpawning(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean carpetdan$portalSpawningNoPlayerCheck(ServerLevel level, BlockPos pos) {
        return CarpetDanSettings.portalSpawningNoPlayerCheckEnabled()
                || level.anyPlayerCloseEnoughForSpawning(pos);
    }
}
