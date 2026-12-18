package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.EnhancedWorldEater;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Implements {@code enhancedWorldEater} in the context-aware explosion resistance calculation.
 *
 * <p>Only the base calculator is touched, and only when the explosion's direct source is a
 * {@link PrimedTnt}. Custom calculators keep their overrides; the vanilla fluid resistance is
 * preserved through {@link EnhancedWorldEater#adjustExplosionResistance}.</p>
 */
@Mixin(ExplosionDamageCalculator.class)
public abstract class BlockBlastResistanceMixin {
    @Inject(method = "getBlockExplosionResistance", at = @At("RETURN"), cancellable = true)
    private void carpetdan$enhancedWorldEater(Explosion explosion, BlockGetter level, BlockPos pos,
            BlockState block, FluidState fluid, CallbackInfoReturnable<Optional<Float>> cir) {
        if (!(explosion.getDirectSourceEntity() instanceof PrimedTnt)) {
            return;
        }
        Optional<Float> vanilla = cir.getReturnValue();
        Optional<Float> adjusted = EnhancedWorldEater.adjustExplosionResistance(block, fluid, vanilla);
        if (adjusted != vanilla) {
            cir.setReturnValue(adjusted);
        }
    }
}
