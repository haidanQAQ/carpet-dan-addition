package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import com.haidan.carpetdan.MergedPearlTracker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * {@code mergePearl} hooks on the thrown ender pearl:
 * <ul>
 *   <li>{@code tick} TAIL: index identical pearls and merge them (one real entity).</li>
 *   <li>{@code tick} HEAD: keep the representative owner valid when another member dies/leaves.</li>
 *   <li>{@code onHit} HEAD: a merged pearl replays the vanilla teleport once per stored owner.</li>
 * </ul>
 *
 * <p>The owner UUID itself is read/written through {@link com.haidan.carpetdan.PearlOwnerAccess},
 * implemented on {@code Projectile} where the field actually lives.</p>
 */
@Mixin(ThrownEnderpearl.class)
public abstract class ThrownEnderpearlMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void carpetdan$keepRepresentativeValid(CallbackInfo ci) {
        ThrownEnderpearl self = (ThrownEnderpearl) (Object) this;
        if (!(self.level() instanceof ServerLevel)) {
            return;
        }
        if (MergedPearlTracker.isMerged(self)) {
            MergedPearlTracker.ensureRepresentative(self);
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void carpetdan$mergeIdenticalPearls(CallbackInfo ci) {
        ThrownEnderpearl self = (ThrownEnderpearl) (Object) this;
        if (!(self.level() instanceof ServerLevel)) {
            return;
        }
        if (self.isRemoved()) {
            MergedPearlTracker.onRemoved(self);
            return;
        }
        if (CarpetDanSettings.mergePearlEnabled()) {
            MergedPearlTracker.index(self);
        }
    }

    @Inject(method = "onHit", at = @At("HEAD"), cancellable = true)
    private void carpetdan$teleportEveryOwner(HitResult hitResult, CallbackInfo ci) {
        ThrownEnderpearl self = (ThrownEnderpearl) (Object) this;
        if (!(self.level() instanceof ServerLevel level) || self.isRemoved()) {
            return;
        }

        List<UUID> owners = MergedPearlTracker.owners(self);
        if (owners == null || owners.size() <= 1) {
            return;
        }

        // Stable snapshot before any collision side effect: owner death callbacks may mutate the
        // live owner list (remove, reorder, discard) while the hit is being replayed. Keep order
        // and duplicates exactly as stored.
        List<UUID> memberSnapshot = new ArrayList<>(owners);

        MergedPearlTracker.ReplayContext previousReplay = MergedPearlTracker.beginReplay(self);
        try {
            // Same side effects as Projectile.onHit, exactly once for the shared collision.
            MergedPearlTracker.applyProjectileHit(self, level, hitResult);
            MergedPearlTracker.spawnParticles(self, level);
            if (self.isRemoved()) {
                // The real collision callback already invalidated this pearl: do not teleport anyone.
                ci.cancel();
                return;
            }
            MergedPearlTracker.teleportAllOwners(self, level, memberSnapshot);
            if (!self.isRemoved()) {
                // A synchronous death callback may already have discarded the pearl; discarding
                // again would re-enter setRemoved/onRemove/onRemoval.
                self.discard();
            }
        } finally {
            MergedPearlTracker.endReplay(previousReplay);
        }
        ci.cancel();
    }

    @Inject(method = "onRemoval", at = @At("HEAD"))
    private void carpetdan$forgetRemovedPearl(CallbackInfo ci) {
        ThrownEnderpearl self = (ThrownEnderpearl) (Object) this;
        if (self.level() instanceof ServerLevel) {
            MergedPearlTracker.onRemoved(self);
        }
    }
}
