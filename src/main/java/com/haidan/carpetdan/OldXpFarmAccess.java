package com.haidan.carpetdan;

/**
 * Implemented on {@code LivingEntity} by {@code LivingEntityOldXpFarmMixin}. It exposes the
 * vanilla memory field to the ZombifiedPiglin mixin without duplicating the field.
 */
public interface OldXpFarmAccess {
    void carpetdan$setLastHurtByPlayerMemoryTime(int value);
}
