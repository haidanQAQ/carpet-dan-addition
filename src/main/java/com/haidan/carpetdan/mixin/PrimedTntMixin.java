package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import com.haidan.carpetdan.MergedTntTracker;
import com.haidan.carpetdan.ticket.TntChunkLoadingTicket;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Implements {@code TNTdrag}, {@code TNTchunkloading} and the standalone {@code /mergeTNT}
 * explosion count.
 *
 * <p>{@code TNTdrag}: 26.2 changed {@code PrimedTnt.tick()} to scale its velocity by
 * {@code Entity#getAirDrag()}, which returns a {@code float} (0.98F). The float is widened back to a
 * {@code double} before {@link Vec3#scale(double)} runs, so the factor is no longer exactly 0.98.
 * The {@link ModifyArg} below injects only the argument of that single {@code scale(double)} call
 * and, when the rule is {@code doublefloat}, passes the exact double literal 0.98D instead.</p>
 *
 * <p>{@code TNTchunkloading}: when enabled, a primed TNT that moves horizontally faster than the
 * configured threshold places an 80 gt loading ticket on the chunk it currently occupies.</p>
 */
@Mixin(PrimedTnt.class)
public abstract class PrimedTntMixin {

    @ModifyArg(
            method = "tick",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/phys/Vec3;scale(D)Lnet/minecraft/world/phys/Vec3;"),
            index = 0)
    private double carpetdan$tntAirDrag(double drag) {
        // Only replace the exact widened 0.98F value; preserve drag set by other mods.
        return CarpetDanSettings.tntDoubleDrag() && drag == (double) 0.98F ? 0.98D : drag;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void carpetdan$tntChunkLoading(CallbackInfo ci) {
        double threshold = CarpetDanSettings.tntChunkLoadingThreshold();
        if (threshold < 0.0D) {
            return;
        }
        PrimedTnt self = (PrimedTnt) (Object) this;
        if (self.isRemoved() || !(self.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Vec3 motion = self.getDeltaMovement();
        double dx = motion.x;
        double dz = motion.z;
        double speedSquared = dx * dx + dz * dz;
        boolean exceeds;
        if (Double.isFinite(speedSquared)) {
            double thresholdSquared = threshold * threshold;
            exceeds = Double.isFinite(thresholdSquared)
                    ? speedSquared > thresholdSquared
                    : Math.hypot(dx, dz) > threshold;
        } else {
            // Infinite horizontal speed compares greater than any valid finite threshold; NaN does not.
            exceeds = !Double.isNaN(speedSquared);
        }
        if (exceeds) {
            // Same radius (2) that ServerPlayer.placeEnderPearlTicket uses for ENDER_PEARL.
            serverLevel.getChunkSource().addTicketWithRadius(
                    TntChunkLoadingTicket.TNT_CHUNK_LOADING,
                    self.chunkPosition(),
                    2);
        }
    }

    /**
     * Clears an unused count when the TNT will not run the vanilla explosion path (world rule off
     * or a non-server level). On the normal path the redirect below owns cleanup.
     */
    @Inject(method = "explode", at = @At("HEAD"))
    private void carpetdan$mergedTntExplodeHead(CallbackInfo ci) {
        PrimedTnt self = (PrimedTnt) (Object) this;
        if (!(self.level() instanceof ServerLevel level)
                || !level.getGameRules().get(GameRules.TNT_EXPLODES)) {
            MergedTntTracker.remove(self);
        }
    }

    /**
     * Runs the remembered TNT-equivalent count using exactly the vanilla explosion arguments
     * (source, damage source, portal-aware calculator, position, power, fire and interaction),
     * then performs the single vanilla explosion itself. The tracker entry is released even if an
     * extra explosion throws.
     */
    @WrapOperation(
            method = "explode",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;)V"))
    private void carpetdan$mergedTntExplode(Level level, Entity source, DamageSource damageSource,
            ExplosionDamageCalculator damageCalculator, double x, double y, double z, float radius,
            boolean fire, Level.ExplosionInteraction interaction, Operation<Void> original) {
        PrimedTnt self = (PrimedTnt) (Object) this;
        int count = Math.max(1, MergedTntTracker.get(self));
        try {
            for (int i = 1; i < count; i++) {
                original.call(level, source, damageSource, damageCalculator, x, y, z, radius, fire, interaction);
            }
        } finally {
            MergedTntTracker.remove(self);
        }
        // The final vanilla explosion is kept exactly once.
        original.call(level, source, damageSource, damageCalculator, x, y, z, radius, fire, interaction);
    }
}
