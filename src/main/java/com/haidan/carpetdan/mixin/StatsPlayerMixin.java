package com.haidan.carpetdan.mixin;

import carpet.patches.EntityPlayerMPFake;
import com.haidan.carpetdan.StatsPanel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class StatsPlayerMixin implements StatsPanel.Access {
    @Unique private static final String DAN_STATS_KEY = "carpet-dan-addition:stats";
    @Unique private StatsPanel carpetdan$panel;

    @Override
    public StatsPanel carpetdan$stats() {
        if (carpetdan$panel == null) carpetdan$panel = new StatsPanel();
        return carpetdan$panel;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void carpetdan$updatePanel(CallbackInfo ci) {
        if (carpetdan$panel == null) return;
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (player.connection != null && !(player instanceof EntityPlayerMPFake)) {
            carpetdan$panel.update(player, true);
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void carpetdan$writePanel(ValueOutput output, CallbackInfo ci) {
        if (carpetdan$panel != null) carpetdan$panel.save(output.child(DAN_STATS_KEY));
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void carpetdan$readPanel(ValueInput input, CallbackInfo ci) {
        carpetdan$panel = input.child(DAN_STATS_KEY).map(StatsPanel::load).orElse(null);
    }

    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void carpetdan$respawnPanel(ServerPlayer old, boolean keepAll, CallbackInfo ci) {
        // Vanilla keeps the same network connection and client scoreboard on respawn.
        carpetdan$panel = ((StatsPlayerMixin) (Object) old).carpetdan$panel;
    }
}
