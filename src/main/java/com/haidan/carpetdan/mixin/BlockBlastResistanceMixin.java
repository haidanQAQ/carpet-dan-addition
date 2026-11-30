package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.EnhancedWorldEater;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Implements {@code enhancedWorldEater}: blocks that vanilla makes explosion-proof report the
 * configured resistance instead, so a normal TNT blast can destroy them.
 *
 * <p>The injection is on {@link Block#getExplosionResistance()}, which is the method the
 * explosion code calls for every block it touches. Returning early for everything below
 * {@link EnhancedWorldEater#THRESHOLD} keeps the rule from touching blocks that a normal blast
 * already breaks.</p>
 *
 * <p>Behaviour ported from Carpet AMS Addition ({@code enhancedWorldEater}); that rule no longer
 * exists on AMS master, so this is a fresh implementation for Minecraft 26.3.</p>
 */
@Mixin(Block.class)
public abstract class BlockBlastResistanceMixin {
    @Inject(method = "getExplosionResistance", at = @At("RETURN"), cancellable = true)
    private void carpetdan$enhancedWorldEater(CallbackInfoReturnable<Float> cir) {
        float vanilla = cir.getReturnValue();
        float adjusted = EnhancedWorldEater.adjust((Block) (Object) this, vanilla);
        if (adjusted != vanilla) {
            cir.setReturnValue(adjusted);
        }
    }
}
