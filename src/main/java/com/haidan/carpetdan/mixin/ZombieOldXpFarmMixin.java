package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.monster.zombie.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Disables the random zombie-family leader bonus in
 * {@code Zombie#handleAttributes(float, EntitySpawnReason)}. The leader roll is the only
 * {@code RandomSource#nextFloat()} in that method; forcing it to fail skips the huge-health,
 * reinforcement-chance and door-breaking bonus while keeping the normal random attributes.
 */
@Mixin(Zombie.class)
public abstract class ZombieOldXpFarmMixin {
    @Redirect(
            method = "handleAttributes",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/util/RandomSource;nextFloat()F"
            )
    )
    private float carpetdan$oldXpFarmNoLeader(RandomSource random) {
        float value = random.nextFloat();
        return CarpetDanSettings.oldXpFarmEnabled() ? 1.0F : value;
    }
}
