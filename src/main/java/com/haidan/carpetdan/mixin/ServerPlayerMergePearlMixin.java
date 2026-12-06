package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.MergedPearlTracker;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.level.gamerules.GameRules;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

/**
 * {@code mergePearl} owner lifecycle: when a player dies, their logical pearls vanish according to
 * vanilla's {@code ender_pearls_vanish_on_death} rule, but the other owners of a merged pearl keep
 * their pearl. The representative is re-picked if needed; the entity itself is never removed just
 * because one member died.
 *
 * <p>The field redirect keeps merged pearls out of playerdata: the entity itself is saved with the
 * chunk and carries its owner list in NBT, so writing a second copy into playerdata would spawn a
 * duplicate pearl on the next login. {@code saveEnderPearls} iterates {@code this.enderPearls}
 * directly, so the redirect is on the field read, not on {@code getEnderPearls()}.</p>
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMergePearlMixin {
    @Inject(method = "die", at = @At("HEAD"))
    private void carpetdan$removePearlMembership(DamageSource source, CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        boolean vanish = !self.wonGame
                && self.level().getGameRules().get(GameRules.ENDER_PEARLS_VANISH_ON_DEATH);
        MergedPearlTracker.onOwnerDeath(self, vanish);
    }

    @Redirect(
            method = "saveEnderPearls",
            at = @At(
                    value = "FIELD",
                    opcode = Opcodes.GETFIELD,
                    target = "Lnet/minecraft/server/level/ServerPlayer;enderPearls:Ljava/util/Set;"
            )
    )
    private Set<ThrownEnderpearl> carpetdan$skipMergedPearlsInPlayerdata(ServerPlayer player) {
        return MergedPearlTracker.withoutMerged(player.getEnderPearls());
    }
}
