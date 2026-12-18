package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import com.haidan.carpetdan.FishingLootContext;
import net.minecraft.advancements.predicates.entity.FishingHookPredicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Pre-1.16 fishing: during the actual fishing loot roll only, an explicit
 * {@code in_open_water=true} condition is satisfied by a fishing hook regardless of its water
 * state. Outside that scoped roll, and for conditions without an explicit requirement,
 * conditions explicitly requiring {@code false}, non-fishing entities, and all other
 * entity-predicate conditions, vanilla behavior is preserved. The root table and luck still
 * decide treasure weight normally.
 */
@Mixin(FishingHookPredicate.class)
public abstract class FishingHookPredicateMixin {
    @Accessor("inOpenWater")
    abstract Optional<Boolean> carpetdan$inOpenWater();

    @Inject(method = "matches", at = @At("HEAD"), cancellable = true)
    private void dan$ignoreOpenWater(Entity entity, ServerLevel level, Vec3 pos,
                                     CallbackInfoReturnable<Boolean> cir) {
        if (!CarpetDanSettings.ignoreOpenWater() || !FishingLootContext.isActive()) {
            return;
        }
        if (this.carpetdan$inOpenWater().orElse(Boolean.FALSE)
                && entity instanceof FishingHook hook && !hook.isOpenWaterFishing()) {
            cir.setReturnValue(true);
        }
    }
}
