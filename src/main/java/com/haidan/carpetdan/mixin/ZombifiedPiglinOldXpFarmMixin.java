package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import com.haidan.carpetdan.OldXpFarmAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Restores the 1.21.1 angry zombified piglin XP behavior. In 1.21.1
 * {@code ZombifiedPiglin#customServerAiStep} did:
 *
 * <pre>{@code
 * if (this.isAngry()) {
 *     this.lastHurtByPlayerTime = this.tickCount;
 * }
 * }</pre>
 *
 * <p>26.3 renamed the field to {@code lastHurtByPlayerMemoryTime} and removed that assignment.
 * {@code Mob#customServerAiStep(ServerLevel)} is empty, so TAIL is the same point as the old
 * call site (after {@code updatePersistentAnger}, before the superclass no-op).</p>
 */
@Mixin(ZombifiedPiglin.class)
public abstract class ZombifiedPiglinOldXpFarmMixin {
    @Inject(method = "customServerAiStep", at = @At("TAIL"))
    private void carpetdan$oldXpFarmAngryPiglin(ServerLevel level, CallbackInfo ci) {
        ZombifiedPiglin self = (ZombifiedPiglin) (Object) this;
        if (CarpetDanSettings.oldXpFarmEnabled() && self.isAngry()) {
            // Exact 1.21.1 assignment (field was lastHurtByPlayerTime there).
            // The old playerKilled loot-table side effect is intentionally preserved.
            ((OldXpFarmAccess) (Object) this)
                    .carpetdan$setLastHurtByPlayerMemoryTime(self.tickCount);
        }
    }
}
