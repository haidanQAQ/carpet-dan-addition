package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireworkRocketItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Keeps lead connections attached when a firework rocket is used while gliding.
 *
 * <p>Vanilla {@code FireworkRocketItem#use} calls
 * {@code player.dropAllLeashConnections(null)} once the player is fall-flying, and plays
 * {@code LEAD_BREAK} if that returned {@code true}. {@code Entity#dropAllLeashConnections}
 * drops both the leads the player holds and the lead the player itself is tied to, which is
 * why a rocket fired mid-glide snaps every lead in range.</p>
 *
 * <p>With {@code leashableFirework} on, the call is replaced with a {@code false} return: the
 * redirect answers "nothing was dropped", so the leads (and the break sound) stay untouched,
 * while the rocket itself is still spawned as usual.</p>
 */
@Mixin(FireworkRocketItem.class)
public abstract class FireworkRocketUseMixin {
    @Redirect(
            method = "use",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;dropAllLeashConnections(Lnet/minecraft/world/entity/player/Player;)Z"))
    private static boolean carpetdan$keepFireworkLeash(Player player, Player leashHolder) {
        if (CarpetDanSettings.leashableFireworkEnabled()) {
            return false;
        }
        return player.dropAllLeashConnections(leashHolder);
    }
}
