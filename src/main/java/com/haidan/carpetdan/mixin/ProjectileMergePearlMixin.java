package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.MergedPearlTracker;
import com.haidan.carpetdan.PearlOwnerAccess;
import com.mojang.serialization.Codec;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.UUID;

/**
 * {@code mergePearl} hooks that belong to {@link Projectile}:
 * <ul>
 *   <li>direct access to the stored {@code owner} UUID, so an offline owner is still known;</li>
 *   <li>persistence of the merged owner list, written next to vanilla's {@code Owner} tag.</li>
 * </ul>
 *
 * <p>The field and setter live on {@code Projectile}, so the shadow declarations must be in this
 * mixin (a mixin cannot shadow a superclass field through {@code ThrownEnderpearl}).</p>
 */
@Mixin(Projectile.class)
public abstract class ProjectileMergePearlMixin implements PearlOwnerAccess {
    @Shadow
    protected @Nullable EntityReference<Entity> owner;

    @Shadow
    protected abstract void setOwner(@Nullable EntityReference<Entity> owner);

    @Override
    public @Nullable UUID carpetdan$pearlOwnerUuid() {
        return this.owner == null ? null : this.owner.getUUID();
    }

    @Override
    public void carpetdan$setPearlOwnerUuid(@Nullable UUID uuid) {
        // Virtual call: ThrownEnderpearl overrides setOwner and (de)registers with its player.
        this.setOwner(uuid == null ? null : EntityReference.of(uuid));
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void carpetdan$saveMergedOwners(ValueOutput output, CallbackInfo ci) {
        if (!((Object) this instanceof ThrownEnderpearl pearl)) {
            return;
        }
        List<UUID> owners = MergedPearlTracker.owners(pearl);
        if (owners != null && owners.size() > 1) {
            output.store(MergedPearlTracker.OWNERS_TAG, Codec.list(UUIDUtil.CODEC), owners);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void carpetdan$readMergedOwners(ValueInput input, CallbackInfo ci) {
        if (!((Object) this instanceof ThrownEnderpearl pearl)) {
            return;
        }
        input.read(MergedPearlTracker.OWNERS_TAG, Codec.list(UUIDUtil.CODEC))
                .filter(owners -> owners.size() > 1)
                .ifPresent(owners -> MergedPearlTracker.restore(pearl, owners));
    }
}
