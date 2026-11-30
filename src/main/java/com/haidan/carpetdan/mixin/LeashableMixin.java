package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import net.minecraft.world.entity.Leashable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Replaces the vanilla 12-block leash snap distance with {@code leashbreakLength}.
 *
 * <p>Both the per-tick snap check ({@code tickLeash}) and the "can I attach a lead at this
 * distance" check ({@code canHaveALeashAttachedTo}) read the rule, so a value of 0 really means
 * "never breaks" instead of merely postponing the snap.</p>
 */
@Mixin(Leashable.class)
public interface LeashableMixin {
    @Redirect(
            method = "tickLeash",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Leashable;leashSnapDistance()D"))
    private static double carpetdan$leashBreakLength(Leashable entity) {
        return CarpetDanSettings.leashSnapDistance();
    }

    @Redirect(
            method = "canHaveALeashAttachedTo",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Leashable;leashSnapDistance()D"))
    default double carpetdan$attachLeashBreakLength(Leashable entity) {
        return CarpetDanSettings.leashSnapDistance();
    }
}
