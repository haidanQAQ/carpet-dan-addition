package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.OldXpFarmAccess;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Exposes {@code LivingEntity#lastHurtByPlayerMemoryTime} to the angry-piglin mixin. A mixin
 * cannot shadow a superclass field through {@code ZombifiedPiglin}, so the field lives here.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityOldXpFarmMixin implements OldXpFarmAccess {
    @Shadow
    protected int lastHurtByPlayerMemoryTime;

    @Override
    public void carpetdan$setLastHurtByPlayerMemoryTime(int value) {
        this.lastHurtByPlayerMemoryTime = value;
    }
}
