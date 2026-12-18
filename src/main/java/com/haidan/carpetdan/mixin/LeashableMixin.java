package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.Leashable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Applies {@code leashbreakLength} without discarding the distance reported by the leashed entity.
 *
 * <p>Both the per-tick snap check ({@code tickLeash}) and the "can I attach a lead at this
 * distance" check ({@code canHaveALeashAttachedTo}) read the rule, so a value of 0 really means
 * "never breaks" instead of merely postponing the snap. The default value 12 returns the original
 * distance unchanged, preserving happy ghasts' 16-block reach and other mods' overrides.</p>
 */
@Mixin(Leashable.class)
public interface LeashableMixin {
    @ModifyExpressionValue(
            method = "tickLeash",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Leashable;leashSnapDistance()D"))
    private static double carpetdan$leashBreakLength(double original) {
        return CarpetDanSettings.leashSnapDistance(original);
    }

    @ModifyExpressionValue(
            method = "canHaveALeashAttachedTo",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Leashable;leashSnapDistance()D"))
    default double carpetdan$attachLeashBreakLength(double original) {
        return CarpetDanSettings.leashSnapDistance(original);
    }
}
