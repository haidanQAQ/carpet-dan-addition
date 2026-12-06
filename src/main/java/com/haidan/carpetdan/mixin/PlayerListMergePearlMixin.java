package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.MergedPearlTracker;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

/**
 * {@code mergePearl} owner lifecycle: before a player is removed from the server, hand a merged
 * pearl whose representative is that player over to another owner that is still online. Without
 * this, the merged pearl would lose its ticket-refreshing representative.
 *
 * <p>The redirect hides merged pearls from vanilla's removal loop: vanilla would otherwise remove
 * the entity from the world (reason {@code UNLOADED_WITH_PLAYER}) while it is also stored in the
 * leaving player's data, which is exactly the duplicate that showed up after a restart.</p>
 */
@Mixin(PlayerList.class)
public abstract class PlayerListMergePearlMixin {
    @Inject(method = "remove", at = @At("HEAD"))
    private void carpetdan$keepMergedPearlsOnLogout(ServerPlayer player, CallbackInfo ci) {
        MergedPearlTracker.onOwnerLogout(player);
    }

    @Redirect(
            method = "remove",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;getEnderPearls()Ljava/util/Set;"
            )
    )
    private Set<ThrownEnderpearl> carpetdan$skipMergedPearlsOnLogout(ServerPlayer player) {
        return MergedPearlTracker.withoutMerged(player.getEnderPearls());
    }
}
